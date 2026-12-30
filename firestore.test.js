const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_farmer_1";
const BOB_UID = "bob_farmer_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function sampleProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Grace Wanjiku",
    farmName: "Rift Hatchery",
    county: "Nakuru",
    kplcRegion: "Central Rift",
    planType: "FREE_OWNER",
    planStatus: "ACTIVE",
    monthlyFeeKsh: 0,
    machineSerial: "INV-2025-1042",
    machineVerified: true,
    smsPhone: "0712345678",
    focusedBatchId: "batch_1",
    waterReminderEnabled: true,
    waterReminderHour: 7,
    waterReminderMinute: 30,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleBatch(uid, ts) {
  return {
    userId: uid,
    batchName: "Kienyeji 1",
    speciesId: "chicken_kienyeji",
    speciesName: "Kienyeji Chicken",
    eggCount: 120,
    startEpochDay: 20440,
    totalDays: 21,
    lockdownDay: 18,
    targetTempC: 37.5,
    targetHumidityPct: 55,
    lockdownHumidityPct: 70,
    currentStatus: "LOCKDOWN",
    hatchedCount: 0,
    machineLabel: "HP-120 Solar",
    notes: "Ready for flat hatch tray.",
    completedMilestones: "1,7,14",
    remindersEnabled: true,
    lockdownConfirmed: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users denied all access including repairRequests", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("repairRequests").get());
});

test("Profile with KPLC region, daily water reminder time, and focusedBatchId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kplcRegion: "Nairobi",
      waterReminderHour: 8,
      waterReminderMinute: 0,
      focusedBatchId: "batch_2",
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      waterReminderHour: 29,
      updatedAt: updated,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Batches lockdownConfirmed toggle and KPLC_SCHEDULED power log", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const batches = aliceDb.collection("users").doc(ALICE_UID).collection("batches");
  await assertSucceeds(batches.doc("batch_1").set(sampleBatch(ALICE_UID, created)));
  await assertSucceeds(batches.doc("batch_1").update({ lockdownConfirmed: true, updatedAt: updated }));

  const powerLogs = aliceDb.collection("users").doc(ALICE_UID).collection("powerLogs");
  await assertSucceeds(
    powerLogs.doc("log_kplc").set({
      userId: ALICE_UID,
      area: "Central Rift • Nakuru Town",
      severity: "HIGH",
      source: "KPLC_SCHEDULED",
      durationMinutes: 480,
      backupUsed: "Solar Inverter",
      adviceNote: "Planned KPLC maintenance 9:00 AM - 5:00 PM.",
      resolved: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Repair requests CRUD, validation, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const repairs = aliceDb.collection("users").doc(ALICE_UID).collection("repairRequests");
  await assertSucceeds(
    repairs.doc("rep_1").set({
      userId: ALICE_UID,
      invoiceNumber: "INV-2025-1042",
      issueCategory: "Egg Turner Motor",
      startedDescription: "Started 2 days ago, tray stopped tilting.",
      mediaType: "VIDEO",
      localUri: "content://media/picker/99",
      requestStatus: "OPEN",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(repairs.get());
  await assertSucceeds(repairs.doc("rep_1").update({ requestStatus: "IN_PROGRESS", updatedAt: updated }));

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("repairRequests").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("repairRequests").doc("rep_1").get());

  // Invalid status denied
  await assertFails(
    repairs.doc("rep_1").update({ requestStatus: "UNKNOWN", updatedAt: updated })
  );
});

test("Market listings allow INCUBATOR category and reject missing/invalid category", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  const validIncubator = {
    sellerId: ALICE_UID,
    svDisplayLabel: "SynoVolt Verified Seller",
    title: "Used 96-Egg Solar Incubator",
    category: "INCUBATOR",
    priceKsh: 22000,
    unit: "unit",
    county: "Nakuru",
    description: "Working dual-power unit.",
    localPhotoUri: "",
    status: "PENDING_VERIFICATION",
    isVerifiedBySv: false,
    isFreeQuotaSlot: true,
    listingFeeRef: "",
    viewCount: 0,
    sellerHasPrivateContact: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(aliceDb.collection("marketListings").doc("m_inc_1").set(validIncubator));
  await assertFails(
    aliceDb.collection("marketListings").doc("m_bad_cat").set({
      ...validIncubator,
      category: "",
    })
  );
  await assertFails(
    aliceDb.collection("marketListings").doc("m_bad_cat2").set({
      ...validIncubator,
      category: "INVALID_TYPE",
    })
  );
});
