package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.local.AppConfigEntity
import com.example.data.local.BatchEntity
import com.example.data.local.CatalogItemEntity
import com.example.data.local.FarmerProfileEntity
import com.example.data.local.HatchPulseDatabase
import com.example.data.local.KplcNoticeEntity
import com.example.data.local.MarketInquiryEntity
import com.example.data.local.MarketListingEntity
import com.example.data.local.MarketListingPrivateEntity
import com.example.data.local.MarketingStoryEntity
import com.example.data.local.PowerLogEntity
import com.example.data.local.RepairRequestEntity
import com.example.data.local.ServiceOrderEntity
import com.example.data.remote.AppConfigRemote
import com.example.data.remote.CatalogItemRemote
import com.example.data.remote.DjangoApiClient
import com.example.data.remote.DjangoAppConfigDto
import com.example.data.remote.DjangoAuthExchangeRequest
import com.example.data.remote.DjangoCatalogItemDto
import com.example.data.remote.DjangoCreateHatchOrderRequest
import com.example.data.remote.DjangoCreateInquiryRequest
import com.example.data.remote.DjangoCreateListingRequest
import com.example.data.remote.DjangoKplcInterruptionNoticeDto
import com.example.data.remote.DjangoKplcNoticeDto
import com.example.data.remote.DjangoKplcRegionItemDto
import com.example.data.remote.DjangoKplcUploadResponse
import com.example.data.remote.DjangoMarketListingDto
import com.example.data.remote.DjangoNewsItemDto
import com.example.data.remote.DjangoSyncPushRequest
import com.example.data.remote.DjangoTokenRefreshRequest
import com.example.data.remote.DjangoUpdateInquiryRequest
import com.example.data.remote.DjangoVerifyListingRequest
import com.example.data.remote.DjangoWhatsappOtpRequestDto
import com.example.data.remote.DjangoWhatsappOtpRequestResponseDto
import com.example.data.remote.DjangoWhatsappOtpVerifyRequestDto
import com.example.data.remote.FarmerProfileRemote
import com.example.data.remote.IncubationBatchRemote
import com.example.data.remote.KplcNoticeRemote
import com.example.data.remote.MarketInquiryRemote
import com.example.data.remote.MarketListingPrivateRemote
import com.example.data.remote.MarketListingRemote
import com.example.data.remote.MarketingStoryRemote
import com.example.data.remote.PowerLogRemote
import com.example.data.remote.RepairRequestRemote
import com.example.data.remote.ServiceOrderRemote
import com.example.util.CameraCaptureHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class WiringCheckResult(
    val endpoint: String,
    val label: String,
    val ok: Boolean,
    val httpCode: Int = 0,
    val latencyMs: Long = 0L,
    val detail: String = "",
)

class HatchPulseRepository(
    private val localDb: HatchPulseDatabase,
    private val firestore: FirebaseFirestore,
    val djangoClient: DjangoApiClient,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        localDb = HatchPulseDatabase.getInstance(context.applicationContext),
        firestore = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        djangoClient = DjangoApiClient(context.applicationContext),
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing cloud storage.")
    }

    fun isCurrentUserAdmin(): Boolean = AdminAccess.isAdminEmail(auth.currentUser?.email)

    fun observeProfile(userId: String): Flow<FarmerProfileEntity?> =
        localDb.farmerProfileDao().observeProfile(userId)

    fun observeBatches(userId: String): Flow<List<BatchEntity>> =
        localDb.batchDao().observeBatches(userId)

    fun observePowerLogs(userId: String): Flow<List<PowerLogEntity>> =
        localDb.powerLogDao().observePowerLogs(userId)

    fun observeStories(userId: String): Flow<List<MarketingStoryEntity>> =
        localDb.marketingStoryDao().observeStories(userId)

    fun observeRepairs(userId: String): Flow<List<RepairRequestEntity>> =
        localDb.repairRequestDao().observeRepairs(userId)

    fun observeServiceOrders(userId: String): Flow<List<ServiceOrderEntity>> =
        localDb.serviceOrderDao().observeOrders(userId)

    fun observeMarketListings(): Flow<List<MarketListingEntity>> =
        localDb.marketListingDao().observeAllListings()

    fun observeMarketListingPrivateAll(): Flow<List<MarketListingPrivateEntity>> =
        localDb.marketListingPrivateDao().observeAll()

    fun observeMarketInquiries(userId: String, isAdmin: Boolean): Flow<List<MarketInquiryEntity>> =
        if (isAdmin) localDb.marketInquiryDao().observeAll()
        else localDb.marketInquiryDao().observeByBuyer(userId)

    fun observeAppConfig(): Flow<AppConfigEntity?> =
        localDb.appConfigDao().observeConfig()

    fun observeCatalogItems(includeInactive: Boolean): Flow<List<CatalogItemEntity>> =
        if (includeInactive) localDb.catalogItemDao().observeAll()
        else localDb.catalogItemDao().observeActive()

    fun observeKplcNotices(): Flow<List<KplcNoticeEntity>> =
        localDb.kplcNoticeDao().observeAll()

    fun observeUnsyncedCount(userId: String): Flow<Int> = combine(
        combine(
            localDb.batchDao().observeUnsyncedCount(userId),
            localDb.powerLogDao().observeUnsyncedCount(userId),
            localDb.marketingStoryDao().observeUnsyncedCount(userId),
        ) { b, p, s -> b + p + s },
        combine(
            localDb.repairRequestDao().observeUnsyncedCount(userId),
            localDb.serviceOrderDao().observeUnsyncedCount(userId),
            localDb.marketListingDao().observeUnsyncedCount(userId),
            localDb.marketInquiryDao().observeUnsyncedCount(userId),
        ) { r, o, m, i -> r + o + m + i },
    ) { partA, partB -> partA + partB }

    // --- Remote Listeners that mirror into Offline Room DB ---

    fun observeRemoteAppConfigSync(): Flow<Unit> =
        firestore.collection("appConfig").document("global")
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObject(
                    AppConfigRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (remote != null && snapshot.exists()) {
                    localDb.appConfigDao().upsert(
                        AppConfigEntity(
                            configKey = "global",
                            commissionRatePct = remote.commissionRatePct.toInt().coerceIn(0, 50),
                            freeListingLimit = remote.freeListingLimit.toInt().coerceIn(0, 100),
                            paidListingFeeKsh = remote.paidListingFeeKsh.toInt().coerceAtLeast(0),
                            mpesaPaybill = remote.mpesaPaybill,
                            mpesaAccountPrefix = remote.mpesaAccountPrefix.ifBlank { "SV-" },
                            supportWhatsapp = remote.supportWhatsapp,
                            supportEmail = remote.supportEmail,
                            paymentInstructions = remote.paymentInstructions,
                            brokerTerms = remote.brokerTerms,
                            serverUpdatedAtMs = remote.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                        )
                    )
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, "appConfig/global")
            }

    fun observeRemoteCatalogSync(): Flow<Unit> =
        firestore.collection("serviceCatalog")
            .snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    CatalogItemRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (remoteList.isNotEmpty()) {
                    localDb.catalogItemDao().upsertAll(
                        remoteList.map { r ->
                            CatalogItemEntity(
                                id = r.id,
                                category = r.category,
                                name = r.name,
                                swName = r.swName,
                                description = r.description,
                                unitLabel = r.unitLabel.ifBlank { "unit" },
                                priceKsh = r.priceKsh.toInt().coerceAtLeast(0),
                                stockQty = r.stockQty.toInt().coerceAtLeast(0),
                                isActive = r.isActive,
                                imageUrl = r.imageUrl,
                                synced = true,
                                updatedAtMs = r.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            )
                        }
                    )
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "serviceCatalog")
            }

    fun observeRemoteKplcNoticesSync(): Flow<Unit> =
        firestore.collection("kplcNotices")
            .snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    KplcNoticeRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (remoteList.isNotEmpty()) {
                    localDb.kplcNoticeDao().upsertAll(
                        remoteList.map { r ->
                            KplcNoticeEntity(
                                id = r.id,
                                region = r.region,
                                county = r.county,
                                area = r.area,
                                disruptionDate = r.disruptionDate,
                                timeWindow = r.timeWindow,
                                durationMinutes = r.durationMinutes.toInt().coerceAtLeast(0),
                                affectedLocations = r.affectedLocations,
                                adviceNote = r.adviceNote,
                                sourcePdfName = r.sourcePdfName,
                                createdAtMs = r.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            )
                        }
                    )
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "kplcNotices")
            }

    fun observeRemoteProfileSync(userId: String): Flow<FarmerProfileEntity?> =
        firestore.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObject(
                    FarmerProfileRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (remote != null && snapshot.exists()) {
                    val entity = FarmerProfileEntity(
                        userId = userId,
                        displayName = remote.displayName,
                        farmName = remote.farmName,
                        county = remote.county,
                        kplcRegion = remote.kplcRegion.ifBlank { "Nairobi" },
                        planType = remote.planType,
                        planStatus = remote.planStatus,
                        monthlyFeeKsh = remote.monthlyFeeKsh.toInt(),
                        machineSerial = remote.machineSerial,
                        machineVerified = remote.machineVerified,
                        smsPhone = remote.smsPhone,
                        focusedBatchId = remote.focusedBatchId,
                        waterReminderEnabled = remote.waterReminderEnabled,
                        waterReminderHour = remote.waterReminderHour.toInt().coerceIn(0, 23),
                        waterReminderMinute = remote.waterReminderMinute.toInt().coerceIn(0, 59),
                        lastSyncedAtMs = System.currentTimeMillis(),
                    )
                    localDb.farmerProfileDao().upsert(entity)
                    entity
                } else {
                    null
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, "users/$userId")
                emit(localDb.farmerProfileDao().getProfile(userId))
            }

    fun observeRemoteBatchesSync(userId: String): Flow<Unit> =
        firestore.collection("users").document(userId).collection("batches")
            .snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    IncubationBatchRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                remoteList.forEach { remote ->
                    val existing = localDb.batchDao().getBatchById(remote.id)
                    if (existing == null || existing.synced) {
                        localDb.batchDao().upsert(
                            BatchEntity(
                                id = remote.id,
                                userId = userId,
                                batchName = remote.batchName,
                                speciesId = remote.speciesId,
                                speciesName = remote.speciesName,
                                eggCount = remote.eggCount.toInt(),
                                startEpochDay = remote.startEpochDay,
                                totalDays = remote.totalDays.toInt(),
                                lockdownDay = remote.lockdownDay.toInt(),
                                targetTempC = remote.targetTempC,
                                targetHumidityPct = remote.targetHumidityPct.toInt(),
                                lockdownHumidityPct = remote.lockdownHumidityPct.toInt(),
                                currentStatus = remote.currentStatus,
                                hatchedCount = remote.hatchedCount.toInt(),
                                machineLabel = remote.machineLabel,
                                notes = remote.notes,
                                completedMilestones = remote.completedMilestones,
                                remindersEnabled = remote.remindersEnabled,
                                lockdownConfirmed = remote.lockdownConfirmed,
                                synced = true,
                                updatedAtMs = (remote.updatedAt?.toDate()?.time) ?: System.currentTimeMillis(),
                            )
                        )
                    }
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "users/$userId/batches")
            }

    fun observeRemotePowerLogsSync(userId: String): Flow<Unit> =
        firestore.collection("users").document(userId).collection("powerLogs")
            .snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    PowerLogRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                val entities = remoteList.map { remote ->
                    PowerLogEntity(
                        id = remote.id,
                        userId = userId,
                        area = remote.area,
                        severity = remote.severity,
                        source = remote.source,
                        durationMinutes = remote.durationMinutes.toInt(),
                        backupUsed = remote.backupUsed,
                        adviceNote = remote.adviceNote,
                        resolved = remote.resolved,
                        synced = true,
                        createdAtMs = (remote.createdAt?.toDate()?.time) ?: System.currentTimeMillis(),
                    )
                }
                if (entities.isNotEmpty()) localDb.powerLogDao().upsertAll(entities)
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "users/$userId/powerLogs")
            }

    fun observeRemoteStoriesSync(userId: String): Flow<Unit> =
        firestore.collection("users").document(userId).collection("marketingStories")
            .snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    MarketingStoryRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                val entities = remoteList.map { remote ->
                    MarketingStoryEntity(
                        id = remote.id,
                        userId = userId,
                        title = remote.title,
                        caption = remote.caption,
                        mediaType = remote.mediaType,
                        speciesName = remote.speciesName,
                        hatchRatePct = remote.hatchRatePct.toInt(),
                        localUri = remote.localUri,
                        shareConsent = remote.shareConsent,
                        synced = true,
                        createdAtMs = (remote.createdAt?.toDate()?.time) ?: System.currentTimeMillis(),
                    )
                }
                if (entities.isNotEmpty()) localDb.marketingStoryDao().upsertAll(entities)
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "users/$userId/marketingStories")
            }

    fun observeRemoteRepairsSync(userId: String): Flow<Unit> =
        firestore.collection("users").document(userId).collection("repairRequests")
            .snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    RepairRequestRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                val entities = remoteList.map { remote ->
                    RepairRequestEntity(
                        id = remote.id,
                        userId = userId,
                        invoiceNumber = remote.invoiceNumber,
                        issueCategory = remote.issueCategory,
                        startedDescription = remote.startedDescription,
                        mediaType = remote.mediaType,
                        localUri = remote.localUri,
                        requestStatus = remote.requestStatus,
                        synced = true,
                        createdAtMs = (remote.createdAt?.toDate()?.time) ?: System.currentTimeMillis(),
                    )
                }
                if (entities.isNotEmpty()) localDb.repairRequestDao().upsertAll(entities)
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "users/$userId/repairRequests")
            }

    fun observeRemoteServiceOrdersSync(userId: String): Flow<Unit> =
        firestore.collection("users").document(userId).collection("serviceOrders")
            .snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    ServiceOrderRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                val entities = remoteList.map { remote ->
                    ServiceOrderEntity(
                        id = remote.id,
                        userId = userId,
                        orderType = remote.orderType,
                        itemName = remote.itemName,
                        quantity = remote.quantity.toInt().coerceAtLeast(1),
                        unitPriceKsh = remote.unitPriceKsh.toInt(),
                        totalKsh = remote.totalKsh.toInt(),
                        phone = remote.phone,
                        location = remote.location,
                        invoiceNumber = remote.invoiceNumber,
                        notes = remote.notes,
                        orderStatus = remote.orderStatus,
                        synced = true,
                        createdAtMs = (remote.createdAt?.toDate()?.time) ?: System.currentTimeMillis(),
                    )
                }
                if (entities.isNotEmpty()) localDb.serviceOrderDao().upsertAll(entities)
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "users/$userId/serviceOrders")
            }

    fun observeRemoteMarketListingsSync(): Flow<Unit> =
        firestore.collection("marketListings")
            .snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    MarketListingRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (remoteList.isNotEmpty()) {
                    localDb.marketListingDao().upsertAll(
                        remoteList.map { r ->
                            MarketListingEntity(
                                id = r.id,
                                sellerId = r.sellerId,
                                svDisplayLabel = r.svDisplayLabel.ifBlank { "VoltGo Verified Seller" },
                                title = r.title,
                                category = r.category,
                                priceKsh = r.priceKsh.toInt(),
                                unit = r.unit,
                                county = r.county,
                                description = r.description,
                                localPhotoUri = r.localPhotoUri,
                                status = r.status,
                                isVerifiedBySv = r.isVerifiedBySv,
                                isFreeQuotaSlot = r.isFreeQuotaSlot,
                                listingFeeRef = r.listingFeeRef,
                                viewCount = r.viewCount.toInt().coerceAtLeast(0),
                                sellerHasPrivateContact = r.sellerHasPrivateContact,
                                synced = true,
                                createdAtMs = (r.createdAt?.toDate()?.time) ?: System.currentTimeMillis(),
                            )
                        }
                    )
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "marketListings")
            }

    fun observeRemoteMarketPrivateForAdminSync(): Flow<Unit> =
        firestore.collection("marketListingPrivate")
            .snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    MarketListingPrivateRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (remoteList.isNotEmpty()) {
                    localDb.marketListingPrivateDao().upsertAll(
                        remoteList.map { r ->
                            MarketListingPrivateEntity(
                                listingId = r.listingId.ifBlank { r.id },
                                sellerId = r.sellerId,
                                sellerName = r.sellerName,
                                sellerPhone = r.sellerPhone,
                                sellerEmail = r.sellerEmail,
                                synced = true,
                                updatedAtMs = r.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            )
                        }
                    )
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "marketListingPrivate")
            }

    fun observeRemoteMarketInquiriesSync(userId: String, isAdmin: Boolean): Flow<Unit> {
        val query = if (isAdmin) {
            firestore.collection("marketInquiries")
        } else {
            firestore.collection("marketInquiries").whereEqualTo("buyerId", userId)
        }
        return query.snapshots()
            .map { snapshot ->
                val remoteList = snapshot.toObjects(
                    MarketInquiryRemote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (remoteList.isNotEmpty()) {
                    localDb.marketInquiryDao().upsertAll(
                        remoteList.map { r ->
                            MarketInquiryEntity(
                                id = r.id,
                                listingId = r.listingId,
                                listingTitle = r.listingTitle,
                                listingPriceKsh = r.listingPriceKsh.toInt(),
                                buyerId = r.buyerId,
                                buyerName = r.buyerName,
                                buyerPhone = r.buyerPhone,
                                buyerLocation = r.buyerLocation,
                                quantity = r.quantity.toInt().coerceAtLeast(1),
                                grossTotalKsh = r.grossTotalKsh.toInt(),
                                commissionRatePct = r.commissionRatePct.toInt(),
                                commissionKsh = r.commissionKsh.toInt(),
                                sellerPayoutKsh = r.sellerPayoutKsh.toInt(),
                                notes = r.notes,
                                status = r.status,
                                mpesaReceipt = r.mpesaReceipt,
                                synced = true,
                                createdAtMs = r.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            )
                        }
                    )
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "marketInquiries")
            }
    }

    private fun handleStreamError(error: Throwable, op: OperationType, path: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        if (auth.currentUser != null && fsError != null) {
            handleFirestoreError(fsError, op, path)
        }
    }

    // --- Profile & Subscription ---

    suspend fun ensureProfileInitialized(
        userId: String,
        displayName: String,
    ): Result<FarmerProfileEntity> {
        val local = localDb.farmerProfileDao().getProfile(userId)
        val safeName = displayName.trim().ifBlank { "Farmer" }.take(80)
        val profile = local ?: FarmerProfileEntity(
            userId = userId,
            displayName = safeName,
            farmName = "",
            county = "Nairobi",
            kplcRegion = "Nairobi",
            planType = "TRIAL",
            planStatus = "ACTIVE",
            monthlyFeeKsh = 300,
            machineSerial = "",
            machineVerified = false,
            smsPhone = "",
            focusedBatchId = "",
            waterReminderEnabled = true,
            waterReminderHour = 8,
            waterReminderMinute = 0,
            lastSyncedAtMs = 0L,
        )
        if (local == null) {
            localDb.farmerProfileDao().upsert(profile)
        }
        return pushProfile(profile, isCreateCheck = true)
    }

    suspend fun saveProfile(profile: FarmerProfileEntity): Result<Unit> {
        localDb.farmerProfileDao().upsert(profile)
        return pushProfile(profile, isCreateCheck = false).map { Unit }
    }

    private suspend fun pushProfile(
        profile: FarmerProfileEntity,
        isCreateCheck: Boolean,
    ): Result<FarmerProfileEntity> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "Signed-in user mismatch." }
            val docRef = firestore.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                if (!isCreateCheck) {
                    docRef.update(
                        mapOf(
                            "displayName" to profile.displayName.trim().ifBlank { "Farmer" }.take(80),
                            "farmName" to profile.farmName.trim().take(80),
                            "county" to profile.county.trim().take(60),
                            "kplcRegion" to profile.kplcRegion.trim().ifBlank { "Nairobi" }.take(40),
                            "planType" to profile.planType,
                            "planStatus" to profile.planStatus,
                            "monthlyFeeKsh" to profile.monthlyFeeKsh,
                            "machineSerial" to profile.machineSerial.trim().take(40),
                            "machineVerified" to profile.machineVerified,
                            "smsPhone" to profile.smsPhone.trim().take(24),
                            "focusedBatchId" to profile.focusedBatchId.trim().take(128),
                            "waterReminderEnabled" to profile.waterReminderEnabled,
                            "waterReminderHour" to profile.waterReminderHour.coerceIn(0, 23),
                            "waterReminderMinute" to profile.waterReminderMinute.coerceIn(0, 59),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to profile.displayName.trim().ifBlank { "Farmer" }.take(80),
                        "farmName" to profile.farmName.trim().take(80),
                        "county" to profile.county.trim().take(60),
                        "kplcRegion" to profile.kplcRegion.trim().ifBlank { "Nairobi" }.take(40),
                        "planType" to profile.planType,
                        "planStatus" to profile.planStatus,
                        "monthlyFeeKsh" to profile.monthlyFeeKsh,
                        "machineSerial" to profile.machineSerial.trim().take(40),
                        "machineVerified" to profile.machineVerified,
                        "smsPhone" to profile.smsPhone.trim().take(24),
                        "focusedBatchId" to profile.focusedBatchId.trim().take(128),
                        "waterReminderEnabled" to profile.waterReminderEnabled,
                        "waterReminderHour" to profile.waterReminderHour.coerceIn(0, 23),
                        "waterReminderMinute" to profile.waterReminderMinute.coerceIn(0, 59),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val synced = profile.copy(lastSyncedAtMs = System.currentTimeMillis())
            localDb.farmerProfileDao().upsert(synced)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Offline-First Batch CRUD + Cloud Sync ---

    suspend fun saveBatch(batch: BatchEntity, isNew: Boolean): Result<BatchEntity> {
        val localPending = batch.copy(synced = false, updatedAtMs = System.currentTimeMillis())
        localDb.batchDao().upsert(localPending)
        return pushBatch(localPending, forceCreate = isNew)
    }

    private suspend fun pushBatch(batch: BatchEntity, forceCreate: Boolean): Result<BatchEntity> {
        val path = "users/${batch.userId}/batches/${batch.id}"
        return try {
            val uid = requireUserId()
            check(uid == batch.userId) { "Signed-in user mismatch." }
            val docRef = firestore.collection("users").document(uid)
                .collection("batches").document(batch.id)
            val exists = if (forceCreate) false else docRef.get().await().exists()
            if (!exists) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "batchName" to batch.batchName.trim().take(80),
                        "speciesId" to batch.speciesId.take(40),
                        "speciesName" to batch.speciesName.take(60),
                        "eggCount" to batch.eggCount.coerceIn(1, 50000),
                        "startEpochDay" to batch.startEpochDay.toInt().coerceIn(1, 100000),
                        "totalDays" to batch.totalDays.coerceIn(10, 45),
                        "lockdownDay" to batch.lockdownDay.coerceIn(5, 44),
                        "targetTempC" to batch.targetTempC.coerceIn(34.0, 41.0),
                        "targetHumidityPct" to batch.targetHumidityPct.coerceIn(25, 95),
                        "lockdownHumidityPct" to batch.lockdownHumidityPct.coerceIn(40, 98),
                        "currentStatus" to batch.currentStatus,
                        "hatchedCount" to batch.hatchedCount.coerceIn(0, 50000),
                        "machineLabel" to batch.machineLabel.trim().take(60),
                        "notes" to batch.notes.trim().take(500),
                        "completedMilestones" to batch.completedMilestones.take(400),
                        "remindersEnabled" to batch.remindersEnabled,
                        "lockdownConfirmed" to batch.lockdownConfirmed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "batchName" to batch.batchName.trim().take(80),
                        "eggCount" to batch.eggCount.coerceIn(1, 50000),
                        "currentStatus" to batch.currentStatus,
                        "hatchedCount" to batch.hatchedCount.coerceIn(0, 50000),
                        "machineLabel" to batch.machineLabel.trim().take(60),
                        "notes" to batch.notes.trim().take(500),
                        "completedMilestones" to batch.completedMilestones.take(400),
                        "remindersEnabled" to batch.remindersEnabled,
                        "lockdownConfirmed" to batch.lockdownConfirmed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val synced = batch.copy(synced = true)
            localDb.batchDao().upsert(synced)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (forceCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBatch(userId: String, batchId: String): Result<Unit> {
        localDb.batchDao().deleteById(batchId)
        val path = "users/$userId/batches/$batchId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            firestore.collection("users").document(uid)
                .collection("batches").document(batchId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Power Logs ---

    suspend fun savePowerLog(log: PowerLogEntity, isNew: Boolean): Result<PowerLogEntity> {
        val localPending = log.copy(synced = false)
        localDb.powerLogDao().upsert(localPending)
        return pushPowerLog(localPending, forceCreate = isNew)
    }

    private suspend fun pushPowerLog(log: PowerLogEntity, forceCreate: Boolean): Result<PowerLogEntity> {
        val path = "users/${log.userId}/powerLogs/${log.id}"
        return try {
            val uid = requireUserId()
            check(uid == log.userId) { "Signed-in user mismatch." }
            val docRef = firestore.collection("users").document(uid)
                .collection("powerLogs").document(log.id)
            val exists = if (forceCreate) false else docRef.get().await().exists()
            if (!exists) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "area" to log.area.trim().ifBlank { "Main Hatchery" }.take(80),
                        "severity" to log.severity,
                        "source" to log.source,
                        "durationMinutes" to log.durationMinutes.coerceIn(0, 10080),
                        "backupUsed" to log.backupUsed.trim().take(80),
                        "adviceNote" to log.adviceNote.trim().take(300),
                        "resolved" to log.resolved,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "area" to log.area.trim().ifBlank { "Main Hatchery" }.take(80),
                        "severity" to log.severity,
                        "durationMinutes" to log.durationMinutes.coerceIn(0, 10080),
                        "backupUsed" to log.backupUsed.trim().take(80),
                        "adviceNote" to log.adviceNote.trim().take(300),
                        "resolved" to log.resolved,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val synced = log.copy(synced = true)
            localDb.powerLogDao().upsert(synced)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Marketing Stories ---

    suspend fun saveStory(story: MarketingStoryEntity): Result<MarketingStoryEntity> {
        val localPending = story.copy(synced = false)
        localDb.marketingStoryDao().upsert(localPending)
        return pushStory(localPending)
    }

    private suspend fun pushStory(story: MarketingStoryEntity): Result<MarketingStoryEntity> {
        val path = "users/${story.userId}/marketingStories/${story.id}"
        return try {
            val uid = requireUserId()
            check(uid == story.userId) { "Signed-in user mismatch." }
            firestore.collection("users").document(uid)
                .collection("marketingStories").document(story.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "title" to story.title.trim().ifBlank { "Farm Hatch Update" }.take(100),
                        "caption" to story.caption.trim().take(400),
                        "mediaType" to story.mediaType,
                        "speciesName" to story.speciesName.trim().take(60),
                        "hatchRatePct" to story.hatchRatePct.coerceIn(0, 100),
                        "localUri" to story.localUri.take(500),
                        "shareConsent" to story.shareConsent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            val synced = story.copy(synced = true)
            localDb.marketingStoryDao().upsert(synced)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStory(userId: String, storyId: String): Result<Unit> {
        localDb.marketingStoryDao().deleteById(storyId)
        val path = "users/$userId/marketingStories/$storyId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            firestore.collection("users").document(uid)
                .collection("marketingStories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Repair Requests ---

    suspend fun saveRepair(repair: RepairRequestEntity): Result<RepairRequestEntity> {
        val localPending = repair.copy(synced = false)
        localDb.repairRequestDao().upsert(localPending)
        return pushRepair(localPending)
    }

    private suspend fun pushRepair(repair: RepairRequestEntity): Result<RepairRequestEntity> {
        val path = "users/${repair.userId}/repairRequests/${repair.id}"
        return try {
            val uid = requireUserId()
            check(uid == repair.userId) { "Signed-in user mismatch." }
            firestore.collection("users").document(uid)
                .collection("repairRequests").document(repair.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "invoiceNumber" to repair.invoiceNumber.trim().take(40),
                        "issueCategory" to repair.issueCategory.trim().take(60),
                        "startedDescription" to repair.startedDescription.trim().take(500),
                        "mediaType" to repair.mediaType,
                        "localUri" to repair.localUri.take(500),
                        "requestStatus" to repair.requestStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            val synced = repair.copy(synced = true)
            localDb.repairRequestDao().upsert(synced)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRepair(userId: String, repairId: String): Result<Unit> {
        localDb.repairRequestDao().deleteById(repairId)
        val path = "users/$userId/repairRequests/$repairId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            firestore.collection("users").document(uid)
                .collection("repairRequests").document(repairId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Service Orders (Offline Room + Firestore Mirror + Django `hatch` Shop API) ---

    suspend fun saveServiceOrder(
        order: ServiceOrderEntity,
        context: Context? = null,
    ): Result<ServiceOrderEntity> {
        var currentOrder = order.copy(synced = false)
        localDb.serviceOrderDao().upsert(currentOrder)

        // 1. Orders MUST be sent directly to the Django `hatch` admin dashboard.
        //    Do not swallow Django errors or pretend success via Firestore alone.
        if (!djangoClient.hasShopSession()) {
            pushServiceOrder(currentOrder)
            return Result.failure(
                IllegalStateException("Verify your WhatsApp account to send orders directly to VoltGo Django.")
            )
        }

        val djangoRes = submitOrderToDjangoShop(currentOrder, context)
        return djangoRes.fold(
            onSuccess = { updated ->
                currentOrder = updated.copy(synced = true)
                localDb.serviceOrderDao().upsert(currentOrder)
                // Opportunistic Firestore mirror for multi-device backup.
                runCatching { pushServiceOrder(currentOrder) }
                Result.success(currentOrder)
            },
            onFailure = { err ->
                // Keep unsynced local order so the farmer can tap Retry Upload.
                localDb.serviceOrderDao().upsert(currentOrder.copy(synced = false))
                Result.failure(err)
            },
        )
    }

    suspend fun retryUploadServiceOrder(
        order: ServiceOrderEntity,
        context: Context? = null,
    ): Result<ServiceOrderEntity> = saveServiceOrder(order.copy(synced = false), context)

    private suspend fun pushServiceOrder(order: ServiceOrderEntity): Result<ServiceOrderEntity> {
        val path = "users/${order.userId}/serviceOrders/${order.id}"
        return try {
            val uid = requireUserId()
            check(uid == order.userId) { "Signed-in user mismatch." }
            val extraSummary = buildString {
                if (order.isCustomPart) append("[CUSTOM PART] ")
                if (order.isTradeIn) append("[TRADE-IN ${order.tradeInBrandModel} ${order.tradeInCapacityEggs} eggs] ")
                if (order.shopInvoiceNumber.isNotBlank()) append("Inv:${order.shopInvoiceNumber} ")
                if (order.machineModel.isNotBlank()) append("Model:${order.machineModel} ")
                if (order.customPartDescription.isNotBlank()) append(order.customPartDescription).append(" ")
                if (order.notes.isNotBlank()) append(order.notes)
            }.trim().take(400)
            val safeOrderType = order.orderType.takeIf {
                it in listOf("SPARE_PART", "INCUBATOR", "POULTRY_EQUIPMENT", "BACKUP_POWER", "EGGS", "TECHNICIAN")
            } ?: when (order.orderType) {
                "DRINKERS_FEEDERS", "FEEDS" -> "POULTRY_EQUIPMENT"
                else -> "SPARE_PART"
            }
            val safeStatus = order.orderStatus.takeIf {
                it in listOf("PENDING", "CONFIRMED", "DELIVERED", "CANCELLED")
            } ?: "PENDING"
            firestore.collection("users").document(uid)
                .collection("serviceOrders").document(order.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "orderType" to safeOrderType,
                        "itemName" to order.itemName.trim().take(100),
                        "quantity" to order.quantity.coerceIn(1, 5000),
                        "unitPriceKsh" to order.unitPriceKsh.coerceIn(0, 1000000),
                        "totalKsh" to order.totalKsh.coerceIn(0, 50000000),
                        "phone" to order.phone.trim().take(24),
                        "location" to order.location.trim().take(80),
                        "invoiceNumber" to order.shopInvoiceNumber.ifBlank { order.invoiceNumber }.trim().take(40),
                        "notes" to extraSummary,
                        "orderStatus" to safeStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            val synced = order.copy(synced = true)
            localDb.serviceOrderDao().upsert(synced)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteServiceOrder(userId: String, orderId: String): Result<Unit> {
        localDb.serviceOrderDao().deleteById(orderId)
        val path = "users/$userId/serviceOrders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            firestore.collection("users").document(uid)
                .collection("serviceOrders").document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Brokered Marketplace (Public PII-stripped + Private Contact + Inquiries) ---

    suspend fun saveBrokeredMarketListing(
        listing: MarketListingEntity,
        privateContact: MarketListingPrivateEntity?,
        isNew: Boolean,
        context: Context? = null,
    ): Result<MarketListingEntity> {
        val localPending = listing.copy(
            status = "PENDING_VERIFICATION",
            isVerifiedBySv = false,
            synced = false,
        )
        localDb.marketListingDao().upsert(localPending)
        if (privateContact != null) {
            localDb.marketListingPrivateDao().upsert(privateContact.copy(synced = false))
        }
        // Submit directly to Django `/api/v1/market/listings/` (reuses exact listing.id on retry).
        // App is a farmer node: Django `/admin/market/` performs all verification and approval.
        var djangoSynced = false
        var djangoError: Throwable? = null
        var serverPhotoUrl = localPending.localPhotoUri
        val baseApi = djangoClient.serviceOrNull()
        if (baseApi == null) {
            djangoError = IllegalStateException("Django server URL is not configured.")
        } else {
            val res = runCatching {
                val created = withShopAuthRetry { api ->
                    api.createMarketListing(
                        DjangoCreateListingRequest(
                            id = localPending.id,
                            title = localPending.title,
                            category = MarketCategoryCatalog.normalize(localPending.category) ?: localPending.category,
                            priceKsh = localPending.priceKsh,
                            unit = localPending.unit,
                            county = localPending.county,
                            description = localPending.description,
                            status = "PENDING_VERIFICATION",
                            isSvOfficial = false,
                            svDisplayLabel = localPending.svDisplayLabel.ifBlank { "Farmer Submission" },
                            isFreeQuotaSlot = localPending.isFreeQuotaSlot,
                            listingFeeRef = localPending.listingFeeRef,
                            privateSellerName = privateContact?.sellerName.orEmpty(),
                            privateSellerPhone = privateContact?.sellerPhone.orEmpty(),
                            privateSellerEmail = privateContact?.sellerEmail.orEmpty(),
                        )
                    )
                }
                val targetId = created.id?.takeIf { it.isNotBlank() } ?: listing.id
                created.effectivePhotoUrl().takeIf { it.isNotBlank() }?.let {
                    serverPhotoUrl = djangoClient.resolveMediaUrl(it)
                }
                if (context != null && listing.localPhotoUri.isNotBlank() &&
                    !listing.localPhotoUri.startsWith("http://") &&
                    !listing.localPhotoUri.startsWith("https://")
                ) {
                    val uri = Uri.parse(listing.localPhotoUri)
                    val bytes = CameraCaptureHelper.readBytesFromUri(context, uri)
                    if (bytes != null) {
                        val name = CameraCaptureHelper.readFileName(context, uri, "$targetId.jpg")
                        val part = MultipartBody.Part.createFormData(
                            "photo",
                            name,
                            bytes.toRequestBody("image/jpeg".toMediaType()),
                        )
                        val mediaRes = runCatching {
                            withShopAuthRetry { api ->
                                api.uploadMarketListingMedia(targetId, part)
                            }
                        }.getOrNull()
                        mediaRes?.effectivePhotoUrl()?.takeIf { it.isNotBlank() }?.let {
                            serverPhotoUrl = djangoClient.resolveMediaUrl(it)
                        }
                    }
                }
                val syncedLocal = localPending.copy(
                    id = targetId,
                    localPhotoUri = serverPhotoUrl,
                    status = created.status?.takeIf { it.isNotBlank() } ?: "PENDING_VERIFICATION",
                    isVerifiedBySv = created.isVerifiedBySv == true,
                    synced = true,
                )
                localDb.marketListingDao().upsert(syncedLocal)
                djangoSynced = true
                syncedLocal
            }
            res.exceptionOrNull()?.let { djangoError = it }
        }
        val finalPending = localPending.copy(localPhotoUri = serverPhotoUrl, synced = djangoSynced)
        if (!djangoSynced) {
            // Best-effort Firestore backup when online, but still surface the Django error so farmer knows.
            runCatching { pushMarketListing(localPending, privateContact, isNew = isNew) }
            return Result.failure(djangoError ?: IllegalStateException("Could not submit listing to Django server."))
        }
        // Best-effort Firestore mirror (never fail a Django-accepted submission).
        runCatching { pushMarketListing(finalPending, privateContact, isNew = isNew) }
        return Result.success(finalPending)
    }

    private suspend fun pushMarketListing(
        listing: MarketListingEntity,
        privateContact: MarketListingPrivateEntity?,
        isNew: Boolean,
    ): Result<MarketListingEntity> {
        val path = "marketListings/${listing.id}"
        return try {
            val uid = requireUserId()
            val isAdmin = isCurrentUserAdmin()
            if (!isAdmin) check(uid == listing.sellerId) { "Signed-in user mismatch." }
            val docRef = firestore.collection("marketListings").document(listing.id)
            val exists = if (isNew) false else docRef.get().await().exists()
            val resolvedLabel = listing.svDisplayLabel.ifBlank {
                if (isAdmin) "VoltGo Official" else "VoltGo Verified Seller"
            }.take(60)
            if (!exists) {
                docRef.set(
                    mapOf(
                        "sellerId" to uid,
                        "svDisplayLabel" to resolvedLabel,
                        "title" to listing.title.trim().take(100),
                        "category" to listing.category,
                        "priceKsh" to listing.priceKsh.coerceIn(1, 50000000),
                        "unit" to listing.unit.trim().ifBlank { "each" }.take(30),
                        "county" to listing.county.trim().ifBlank { "Kenya" }.take(60),
                        "description" to listing.description.trim().take(500),
                        "localPhotoUri" to listing.localPhotoUri.take(500),
                        "status" to "PENDING_VERIFICATION",
                        "isVerifiedBySv" to false,
                        "isFreeQuotaSlot" to listing.isFreeQuotaSlot,
                        "listingFeeRef" to listing.listingFeeRef.trim().take(60),
                        "viewCount" to 0,
                        "sellerHasPrivateContact" to listing.sellerHasPrivateContact,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else if (isAdmin) {
                docRef.update(
                    mapOf(
                        "svDisplayLabel" to resolvedLabel,
                        "title" to listing.title.trim().take(100),
                        "category" to listing.category,
                        "priceKsh" to listing.priceKsh.coerceIn(1, 50000000),
                        "unit" to listing.unit.trim().ifBlank { "each" }.take(30),
                        "county" to listing.county.trim().ifBlank { "Kenya" }.take(60),
                        "description" to listing.description.trim().take(500),
                        "localPhotoUri" to listing.localPhotoUri.take(500),
                        "status" to listing.status,
                        "isVerifiedBySv" to listing.isVerifiedBySv,
                        "listingFeeRef" to listing.listingFeeRef.trim().take(60),
                        "sellerHasPrivateContact" to listing.sellerHasPrivateContact,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to listing.title.trim().take(100),
                        "priceKsh" to listing.priceKsh.coerceIn(1, 50000000),
                        "unit" to listing.unit.trim().ifBlank { "each" }.take(30),
                        "county" to listing.county.trim().ifBlank { "Kenya" }.take(60),
                        "description" to listing.description.trim().take(500),
                        "localPhotoUri" to listing.localPhotoUri.take(500),
                        "status" to listing.status,
                        "listingFeeRef" to listing.listingFeeRef.trim().take(60),
                        "sellerHasPrivateContact" to listing.sellerHasPrivateContact,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            if (privateContact != null && listing.sellerHasPrivateContact) {
                firestore.collection("marketListingPrivate").document(listing.id)
                    .set(
                        mapOf(
                            "listingId" to listing.id,
                            "sellerId" to uid,
                            "sellerName" to privateContact.sellerName.trim().take(80),
                            "sellerPhone" to privateContact.sellerPhone.trim().take(24),
                            "sellerEmail" to privateContact.sellerEmail.trim().take(120),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                localDb.marketListingPrivateDao().upsert(privateContact.copy(synced = true))
            }

            val synced = listing.copy(synced = true)
            localDb.marketListingDao().upsert(synced)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementListingView(listing: MarketListingEntity): Result<Int> {
        var nextLocal = listing.viewCount + 1
        localDb.marketListingDao().upsert(listing.copy(viewCount = nextLocal))
        // Django server view increment (auto-refreshes Bearer token on 401)
        djangoClient.serviceOrNull()?.let {
            runCatching {
                val res = withShopAuthRetry { api -> api.incrementListingView(listing.id) }
                if (res.viewCount > nextLocal) {
                    nextLocal = res.viewCount
                    localDb.marketListingDao().upsert(listing.copy(viewCount = nextLocal))
                }
            }
        }
        return try {
            val docRef = firestore.collection("marketListings").document(listing.id)
            docRef.update("viewCount", FieldValue.increment(1L)).await()
            Result.success(nextLocal)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "marketListings/${listing.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteMarketListing(userId: String, listingId: String): Result<Unit> {
        localDb.marketListingDao().deleteById(listingId)
        localDb.marketListingPrivateDao().deleteByListingId(listingId)
        return try {
            val uid = requireUserId()
            if (!isCurrentUserAdmin()) check(uid == userId) { "Signed-in user mismatch." }
            firestore.collection("marketListings").document(listingId).delete().await()
            runCatching {
                firestore.collection("marketListingPrivate").document(listingId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "marketListings/$listingId")
            Result.failure(e)
        }
    }

    suspend fun submitMarketInquiry(inquiry: MarketInquiryEntity): Result<MarketInquiryEntity> {
        val localPending = inquiry.copy(synced = false)
        localDb.marketInquiryDao().upsert(localPending)
        djangoClient.serviceOrNull()?.let { api ->
            runCatching {
                api.createMarketInquiry(
                    DjangoCreateInquiryRequest(
                        id = inquiry.id,
                        listingId = inquiry.listingId,
                        buyerName = inquiry.buyerName,
                        buyerPhone = inquiry.buyerPhone,
                        buyerLocation = inquiry.buyerLocation,
                        quantity = inquiry.quantity,
                        notes = inquiry.notes,
                    )
                )
            }
        }
        return pushMarketInquiry(localPending)
    }

    private suspend fun pushMarketInquiry(inquiry: MarketInquiryEntity): Result<MarketInquiryEntity> {
        val path = "marketInquiries/${inquiry.id}"
        return try {
            val uid = requireUserId()
            check(uid == inquiry.buyerId || isCurrentUserAdmin()) { "Signed-in user mismatch." }
            firestore.collection("marketInquiries").document(inquiry.id)
                .set(
                    mapOf(
                        "listingId" to inquiry.listingId,
                        "listingTitle" to inquiry.listingTitle.trim().take(120),
                        "listingPriceKsh" to inquiry.listingPriceKsh.coerceAtLeast(1),
                        "buyerId" to inquiry.buyerId,
                        "buyerName" to inquiry.buyerName.trim().take(80),
                        "buyerPhone" to inquiry.buyerPhone.trim().take(24),
                        "buyerLocation" to inquiry.buyerLocation.trim().take(80),
                        "quantity" to inquiry.quantity.coerceIn(1, 100000),
                        "grossTotalKsh" to inquiry.grossTotalKsh.coerceAtLeast(1),
                        "commissionRatePct" to inquiry.commissionRatePct.coerceIn(0, 50),
                        "commissionKsh" to inquiry.commissionKsh.coerceAtLeast(0),
                        "sellerPayoutKsh" to inquiry.sellerPayoutKsh.coerceAtLeast(0),
                        "notes" to inquiry.notes.trim().take(500),
                        "status" to inquiry.status,
                        "mpesaReceipt" to inquiry.mpesaReceipt.trim().take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            val synced = inquiry.copy(synced = true)
            localDb.marketInquiryDao().upsert(synced)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Actions (Config, Catalog CRUD, Verify Listing, Update Inquiry, KPLC PDF) ---

    suspend fun adminVerifyListing(listing: MarketListingEntity, approve: Boolean): Result<MarketListingEntity> {
        if (!isCurrentUserAdmin()) return Result.failure(SecurityException("Admin access required."))
        val updated = listing.copy(
            status = if (approve) "ACTIVE" else "REJECTED",
            isVerifiedBySv = approve,
        )
        localDb.marketListingDao().upsert(updated)
        djangoClient.serviceOrNull()?.let { api ->
            runCatching {
                api.verifyMarketListing(
                    listing.id,
                    DjangoVerifyListingRequest(status = updated.status, isVerifiedBySv = approve),
                )
            }
        }
        return pushMarketListing(updated, privateContact = null, isNew = false)
    }

    suspend fun adminUpdateInquiryStatus(
        inquiry: MarketInquiryEntity,
        nextStatus: String,
        mpesaReceipt: String,
    ): Result<MarketInquiryEntity> {
        if (!isCurrentUserAdmin()) return Result.failure(SecurityException("Admin access required."))
        val updated = inquiry.copy(
            status = nextStatus,
            mpesaReceipt = mpesaReceipt.trim().take(60),
        )
        localDb.marketInquiryDao().upsert(updated)
        djangoClient.serviceOrNull()?.let { api ->
            runCatching {
                api.updateMarketInquiry(
                    inquiry.id,
                    DjangoUpdateInquiryRequest(status = nextStatus, mpesaReceipt = updated.mpesaReceipt),
                )
            }
        }
        return try {
            firestore.collection("marketInquiries").document(inquiry.id)
                .update(
                    mapOf(
                        "status" to nextStatus,
                        "mpesaReceipt" to updated.mpesaReceipt,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(updated.copy(synced = true))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "marketInquiries/${inquiry.id}")
            Result.failure(e)
        }
    }

    suspend fun adminSaveAppConfig(config: AppConfigEntity): Result<Unit> {
        if (!isCurrentUserAdmin()) return Result.failure(SecurityException("Admin access required."))
        localDb.appConfigDao().upsert(config)
        val djangoErr = djangoClient.serviceOrNull()?.let { api ->
            runCatching {
                api.updateAppConfig(
                    DjangoAppConfigDto(
                        commissionRatePct = config.commissionRatePct,
                        freeListingLimit = config.freeListingLimit,
                        paidListingFeeKsh = config.paidListingFeeKsh,
                        mpesaPaybill = config.mpesaPaybill,
                        mpesaAccountPrefix = config.mpesaAccountPrefix,
                        supportWhatsapp = config.supportWhatsapp,
                        supportEmail = config.supportEmail,
                        paymentInstructions = config.paymentInstructions,
                        brokerTerms = config.brokerTerms,
                    )
                )
            }.exceptionOrNull()
        }
        return try {
            firestore.collection("appConfig").document("global")
                .set(
                    mapOf(
                        "commissionRatePct" to config.commissionRatePct.coerceIn(0, 50),
                        "freeListingLimit" to config.freeListingLimit.coerceIn(0, 100),
                        "paidListingFeeKsh" to config.paidListingFeeKsh.coerceAtLeast(0),
                        "mpesaPaybill" to config.mpesaPaybill.trim().take(40),
                        "mpesaAccountPrefix" to config.mpesaAccountPrefix.trim().take(30),
                        "supportWhatsapp" to config.supportWhatsapp.trim().take(30),
                        "supportEmail" to config.supportEmail.trim().take(120),
                        "paymentInstructions" to config.paymentInstructions.trim().take(1200),
                        "brokerTerms" to config.brokerTerms.trim().take(1200),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            if (djangoErr != null) {
                Result.success(Unit) // Saved to Firestore & Room; Django reachable check logged cleanly
            } else {
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "appConfig/global")
            Result.failure(e)
        }
    }

    suspend fun adminSaveCatalogItem(item: CatalogItemEntity, isNew: Boolean): Result<Unit> {
        if (!isCurrentUserAdmin()) return Result.failure(SecurityException("Admin access required."))
        localDb.catalogItemDao().upsert(item.copy(synced = false))
        djangoClient.serviceOrNull()?.let { api ->
            runCatching {
                val dto = DjangoCatalogItemDto(
                    id = item.id,
                    category = item.category,
                    name = item.name,
                    swName = item.swName,
                    description = item.description,
                    unitLabel = item.unitLabel,
                    priceKsh = item.priceKsh,
                    stockQty = item.stockQty,
                    isActive = item.isActive,
                    imageUrl = item.imageUrl,
                )
                if (isNew) api.createCatalogItem(dto) else api.updateCatalogItem(item.id, dto)
            }
        }
        return try {
            firestore.collection("serviceCatalog").document(item.id)
                .set(
                    mapOf(
                        "category" to item.category,
                        "name" to item.name.trim().take(100),
                        "swName" to item.swName.trim().take(100),
                        "description" to item.description.trim().take(500),
                        "unitLabel" to item.unitLabel.trim().ifBlank { "unit" }.take(30),
                        "priceKsh" to item.priceKsh.coerceAtLeast(0),
                        "stockQty" to item.stockQty.coerceAtLeast(0),
                        "isActive" to item.isActive,
                        "imageUrl" to item.imageUrl.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            localDb.catalogItemDao().upsert(item.copy(synced = true))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "serviceCatalog/${item.id}")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteCatalogItem(itemId: String): Result<Unit> {
        if (!isCurrentUserAdmin()) return Result.failure(SecurityException("Admin access required."))
        localDb.catalogItemDao().deleteById(itemId)
        djangoClient.serviceOrNull()?.let { api ->
            runCatching { api.deleteCatalogItem(itemId) }
        }
        return try {
            firestore.collection("serviceCatalog").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "serviceCatalog/$itemId")
            Result.failure(e)
        }
    }

    suspend fun adminSaveKplcNotice(notice: KplcNoticeEntity): Result<Unit> {
        if (!isCurrentUserAdmin()) return Result.failure(SecurityException("Admin access required."))
        localDb.kplcNoticeDao().upsert(notice)
        djangoClient.serviceOrNull()?.let { api ->
            runCatching {
                api.createKplcNotice(
                    DjangoKplcNoticeDto(
                        id = notice.id,
                        region = notice.region,
                        county = notice.county,
                        area = notice.area,
                        disruptionDate = notice.disruptionDate,
                        timeWindow = notice.timeWindow,
                        durationMinutes = notice.durationMinutes,
                        affectedLocations = notice.affectedLocations,
                        adviceNote = notice.adviceNote,
                        sourcePdfName = notice.sourcePdfName,
                    )
                )
            }
        }
        return try {
            firestore.collection("kplcNotices").document(notice.id)
                .set(
                    mapOf(
                        "region" to notice.region.trim().take(60),
                        "county" to notice.county.trim().take(60),
                        "area" to notice.area.trim().take(120),
                        "disruptionDate" to notice.disruptionDate.trim().take(40),
                        "timeWindow" to notice.timeWindow.trim().take(60),
                        "durationMinutes" to notice.durationMinutes.coerceAtLeast(0),
                        "affectedLocations" to notice.affectedLocations.trim().take(1000),
                        "adviceNote" to notice.adviceNote.trim().take(500),
                        "sourcePdfName" to notice.sourcePdfName.trim().take(180),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "kplcNotices/${notice.id}")
            Result.failure(e)
        }
    }

    suspend fun adminUploadKplcPdfToDjango(
        context: Context,
        pdfUri: Uri,
        sourceNote: String,
    ): Result<DjangoKplcUploadResponse> = withContext(Dispatchers.IO) {
        if (!isCurrentUserAdmin()) return@withContext Result.failure(SecurityException("Admin access required."))
        val api = djangoClient.serviceOrNull()
            ?: return@withContext Result.failure(
                IllegalStateException("Set your Django server URL in Catalog & Config before uploading KPLC PDFs.")
            )
        val fileName = CameraCaptureHelper.readFileName(context, pdfUri, "kplc_notice.pdf")
        val bytes = CameraCaptureHelper.readBytesFromUri(context, pdfUri)
            ?: return@withContext Result.failure(IllegalArgumentException("Unable to read PDF (or file exceeds 20 MB)."))

        try {
            ensureDjangoJwt()
            val reqFile = bytes.toRequestBody("application/pdf".toMediaType())
            val part = MultipartBody.Part.createFormData("file", fileName, reqFile)
            val noteBody = sourceNote.trim().takeIf { it.isNotBlank() }
                ?.toRequestBody("text/plain".toMediaType())
            val response = api.uploadKplcPdf(part, noteBody)
            if (response.notices.isNotEmpty()) {
                val entities = response.notices.map { n ->
                    KplcNoticeEntity(
                        id = n.id,
                        region = n.region,
                        county = n.county,
                        area = n.area,
                        disruptionDate = n.disruptionDate,
                        timeWindow = n.timeWindow,
                        durationMinutes = n.durationMinutes,
                        affectedLocations = n.affectedLocations,
                        adviceNote = n.adviceNote,
                        sourcePdfName = n.sourcePdfName.ifBlank { fileName },
                        createdAtMs = System.currentTimeMillis(),
                    )
                }
                localDb.kplcNoticeDao().upsertAll(entities)
                entities.forEach { adminSaveKplcNotice(it) }
            }
            Result.success(response)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Bidirectional Django Thin-Node Sync ---

    private suspend fun ensureDjangoJwt() {
        val api = djangoClient.serviceOrNull() ?: return
        if (djangoClient.getAuthToken().isNotBlank()) return
        val firebaseToken = runCatching {
            auth.currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull() ?: return
        runCatching {
            val res = api.exchangeFirebaseToken(DjangoAuthExchangeRequest(firebaseToken))
            if (res.access.isNotBlank()) djangoClient.setAuthToken(res.access)
        }
    }

    // --- Django `hatch` Shop Integration (Phone+Invoice Bearer Auth, Products, Orders, Media, Receipts) ---

    private suspend fun <T> withShopAuthRetry(
        block: suspend (com.example.data.remote.DjangoApiService) -> T,
    ): T {
        val api = djangoClient.serviceOrNull()
            ?: throw IllegalStateException("Set your Django tunnel URL first.")
        return try {
            block(api)
        } catch (http: HttpException) {
            if (http.code() == 401 && refreshDjangoShopToken()) {
                val refreshedApi = djangoClient.serviceOrNull() ?: throw http
                block(refreshedApi)
            } else {
                throw http
            }
        }
    }

    private suspend fun refreshDjangoShopToken(): Boolean {
        if (djangoClient.isSessionExpired()) return false
        val refresh = djangoClient.getRefreshToken()
        val api = djangoClient.serviceOrNull() ?: return false
        if (refresh.isBlank()) return false
        return runCatching {
            val res = api.refreshShopToken(DjangoTokenRefreshRequest(refreshToken = refresh))
            val newAccess = res.effectiveAccessToken()
            if (newAccess.isNotBlank()) {
                djangoClient.setAuthToken(newAccess)
                res.effectiveRefreshToken().takeIf { it.isNotBlank() }?.let {
                    djangoClient.setRefreshToken(it)
                }
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    // --- Django `hatch` Auth (WhatsApp OTP + Bearer JWT Refresh) ---

    suspend fun requestWhatsappOtp(
        phone: String,
    ): Result<DjangoWhatsappOtpRequestResponseDto> = withContext(Dispatchers.IO) {
        val api = djangoClient.serviceOrNull()
            ?: return@withContext Result.failure(IllegalArgumentException("Build-time server URL is not configured."))
        try {
            val cleanPhone = phone.filter { it.isDigit() || it == '+' }.trim()
            val res = api.requestWhatsappOtp(
                DjangoWhatsappOtpRequestDto(
                    phone = cleanPhone,
                    deviceId = djangoClient.getNodeId(),
                )
            )
            Result.success(res)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyWhatsappOtp(
        phone: String,
        challengeId: String,
        code: String,
        userId: String,
        displayName: String = "",
        county: String = "",
        farmName: String = "",
        context: Context? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        val api = djangoClient.serviceOrNull()
            ?: return@withContext Result.failure(IllegalArgumentException("Build-time server URL is not configured."))
        try {
            val cleanPhone = phone.filter { it.isDigit() || it == '+' }.trim()
            val res = api.verifyWhatsappOtp(
                DjangoWhatsappOtpVerifyRequestDto(
                    challengeId = challengeId.trim(),
                    code = code.trim(),
                    phone = cleanPhone,
                    deviceId = djangoClient.getNodeId(),
                    displayName = displayName.trim().take(80),
                    county = county.trim().take(60),
                    farmName = farmName.trim().take(80),
                )
            )
            val access = res.effectiveAccessToken()
            if (access.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Server did not return an accessToken."))
            }
            djangoClient.saveShopSession(
                accessToken = access,
                refreshToken = res.effectiveRefreshToken(),
                customerName = res.effectiveDisplayName().ifBlank { displayName.trim() },
                customerPhone = res.phone.ifBlank { cleanPhone },
                verifiedInvoice = res.verifiedInvoice.orEmpty(),
                expiresAtMs = res.effectiveExpiresAtMs(),
                expiresInSeconds = res.expiresInSeconds,
            )
            val daysLeft = djangoClient.getDaysUntilExpiry()
            val prodCount = fetchDjangoShopProducts().getOrDefault(0)
            val ordCount = refreshDjangoShopOrders(userId).getOrDefault(0)
            val marketCount = syncMarketListingsWithDjango(userId, context = context).getOrDefault(0)
            Result.success("Verified on Django (valid $daysLeft days)! Loaded $prodCount poultry items, $ordCount orders & $marketCount market items.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun disconnectDjangoShop() {
        djangoClient.clearAuthToken()
    }

    suspend fun fetchDjangoShopProducts(): Result<Int> = withContext(Dispatchers.IO) {
        if (!djangoClient.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Django server URL is not set."))
        }
        try {
            val products = withShopAuthRetry { api ->
                api.getHatchProducts(includeBackups = true, isPoultry = true)
            }
            // Only display items marked as poultry on Django (plus backup power items).
            val poultryItems = products.filter { it.isPoultry != false || it.isBackupPower == true }
            val now = System.currentTimeMillis()
            val entities = poultryItems.mapNotNull { p ->
                val resolvedId = p.effectiveId()
                val resolvedName = p.name?.trim().orEmpty()
                if (resolvedId.isBlank() || resolvedName.isBlank()) return@mapNotNull null
                val resolvedCategory = if (p.isBackupPower == true) {
                    ServiceCategory.BACKUP_POWER.code
                } else {
                    ServiceCategory.fromCode(p.category?.takeIf { it.isNotBlank() } ?: resolvedName).code
                }
                val resolvedPhoto = djangoClient.resolveMediaUrl(p.effectiveImageUrl())
                CatalogItemEntity(
                    id = resolvedId,
                    category = resolvedCategory,
                    name = resolvedName,
                    swName = p.swName?.trim()?.takeIf { it.isNotBlank() } ?: resolvedName,
                    description = p.description?.trim().orEmpty(),
                    unitLabel = p.unitLabel?.trim()?.takeIf { it.isNotBlank() } ?: "unit",
                    priceKsh = p.effectivePriceKsh().coerceAtLeast(0),
                    stockQty = (p.stockQty ?: 0).coerceAtLeast(0),
                    isActive = p.isActive != false,
                    imageUrl = resolvedPhoto,
                    synced = true,
                    updatedAtMs = now,
                )
            }
            // Server is the single source of truth: atomically replace local cache.
            localDb.catalogItemDao().replaceAll(entities)
            Result.success(entities.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchKplcRegions(): Result<List<DjangoKplcRegionItemDto>> = withContext(Dispatchers.IO) {
        if (!djangoClient.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Django server URL is not set."))
        }
        try {
            val res = withShopAuthRetry { api -> api.getKplcRegions() }
            Result.success(res.regions)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchKplcInterruptions(
        regionId: String,
        dateIso: String? = null,
        town: String? = null,
    ): Result<List<KplcNoticeEntity>> = withContext(Dispatchers.IO) {
        if (!djangoClient.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Django server URL is not set."))
        }
        val queryDate = dateIso?.takeIf { it.isNotBlank() }
            ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        try {
            val res = withShopAuthRetry { api ->
                api.getKplcInterruptions(region = regionId, date = queryDate, town = town)
            }
            val now = System.currentTimeMillis()
            val entities = res.effectiveNotices().mapIndexed { idx, n ->
                val resolvedId = n.id.ifBlank { "kplc_${regionId}_${queryDate}_$idx" }
                KplcNoticeEntity(
                    id = resolvedId,
                    region = n.region.ifBlank { regionId },
                    county = n.county,
                    area = n.area.ifBlank { n.county.ifBlank { regionId } },
                    disruptionDate = n.effectiveDate().ifBlank { queryDate },
                    timeWindow = n.effectiveWindow(),
                    durationMinutes = n.durationMinutes,
                    affectedLocations = n.effectiveAffected(),
                    adviceNote = n.adviceNote,
                    sourcePdfName = n.sourcePdfName,
                    createdAtMs = now,
                )
            }
            if (entities.isNotEmpty()) {
                localDb.kplcNoticeDao().upsertAll(entities)
            }
            Result.success(entities)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchNews(): Result<List<DjangoNewsItemDto>> = withContext(Dispatchers.IO) {
        if (!djangoClient.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Django server URL is not set."))
        }
        try {
            val items = withShopAuthRetry { api -> api.getNews() }.map { n ->
                n.copy(
                    imageUrl = djangoClient.resolveMediaUrl(n.effectiveImageUrl()),
                    image = null,
                )
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun submitOrderToDjangoShop(
        order: ServiceOrderEntity,
        context: Context?,
    ): Result<ServiceOrderEntity> = withContext(Dispatchers.IO) {
        try {
            val created = withShopAuthRetry { api ->
                api.createHatchOrder(
                    DjangoCreateHatchOrderRequest(
                        clientOrderId = order.id,
                        productId = order.productId.takeIf { it.isNotBlank() },
                        orderType = order.orderType,
                        itemName = order.itemName,
                        quantity = order.quantity,
                        unitPriceKsh = order.unitPriceKsh,
                        phone = order.phone,
                        location = order.location,
                        machineInvoice = order.invoiceNumber,
                        machineModel = order.machineModel,
                        notes = order.notes,
                        isCustomPart = order.isCustomPart,
                        customPartName = if (order.isCustomPart) order.itemName else "",
                        customPartDescription = order.customPartDescription,
                        isTradeIn = order.isTradeIn,
                        tradeInBrandModel = order.tradeInBrandModel,
                        tradeInCapacityEggs = order.tradeInCapacityEggs,
                        tradeInCondition = order.tradeInCondition,
                        tradeInExpectedValueKsh = order.tradeInExpectedValueKsh,
                        hasMachinePhoto = order.machinePhotoUri.isNotBlank(),
                        hasOldPartPhoto = order.oldPartPhotoUri.isNotBlank(),
                    )
                )
            }
            val invoiceNo = created.invoiceNumber.orEmpty().ifBlank { order.shopInvoiceNumber }

            // Attach machine photo and/or old part photo if available
            if (context != null && invoiceNo.isNotBlank() &&
                (order.machinePhotoUri.isNotBlank() || order.oldPartPhotoUri.isNotBlank())
            ) {
                runCatching {
                    val machinePart = order.machinePhotoUri.takeIf { it.isNotBlank() }?.let { uriStr ->
                        val uri = Uri.parse(uriStr)
                        val bytes = CameraCaptureHelper.readBytesFromUri(context, uri)
                        bytes?.let {
                            val name = CameraCaptureHelper.readFileName(context, uri, "machine_photo.jpg")
                            MultipartBody.Part.createFormData(
                                "machine_photo",
                                name,
                                it.toRequestBody("image/jpeg".toMediaType()),
                            )
                        }
                    }
                    val oldPartPart = order.oldPartPhotoUri.takeIf { it.isNotBlank() }?.let { uriStr ->
                        val uri = Uri.parse(uriStr)
                        val bytes = CameraCaptureHelper.readBytesFromUri(context, uri)
                        bytes?.let {
                            val name = CameraCaptureHelper.readFileName(context, uri, "old_part_photo.jpg")
                            MultipartBody.Part.createFormData(
                                "old_part_photo",
                                name,
                                it.toRequestBody("image/jpeg".toMediaType()),
                            )
                        }
                    }
                    if (machinePart != null || oldPartPart != null) {
                        val captionBody = order.machineModel.takeIf { it.isNotBlank() }
                            ?.toRequestBody("text/plain".toMediaType())
                        withShopAuthRetry { api ->
                            api.uploadOrderMedia(invoiceNo, machinePart, oldPartPart, captionBody)
                        }
                    }
                }
            }

            Result.success(
                order.copy(
                    shopInvoiceNumber = invoiceNo,
                    orderStatus = created.status.orEmpty().ifBlank { order.orderStatus },
                    vatAmountKsh = created.vatAmountKsh ?: 0,
                    grandTotalKsh = created.grandTotalKsh?.takeIf { it > 0 } ?: order.totalKsh,
                    paymentRequestMsg = created.paymentRequestMsg.orEmpty(),
                    paymentRef = created.paymentRef.orEmpty(),
                    synced = true,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshDjangoShopOrders(userId: String): Result<Int> = withContext(Dispatchers.IO) {
        if (!djangoClient.hasShopSession()) {
            return@withContext Result.failure(IllegalStateException("Connect to the shop server first."))
        }
        try {
            val remoteOrders = withShopAuthRetry { api -> api.getHatchOrders() }
            val existing = localDb.serviceOrderDao().getOrdersSnapshot(userId)
            val byInvoice = existing.filter { it.shopInvoiceNumber.isNotBlank() }.associateBy { it.shopInvoiceNumber }
            val byId = existing.associateBy { it.id }
            val now = System.currentTimeMillis()
            val merged = remoteOrders.map { r ->
                val invoice = r.invoiceNumber.orEmpty()
                val clientId = r.clientOrderId.orEmpty()
                val remoteId = r.id.orEmpty()
                val localMatch = byInvoice[invoice] ?: byId[clientId] ?: byId[remoteId]
                val qty = (r.quantity ?: 1).coerceAtLeast(1)
                val unitPrice = r.unitPriceKsh ?: 0
                val subtotal = r.subtotalKsh?.takeIf { it > 0 } ?: localMatch?.totalKsh ?: (qty * unitPrice)
                val vat = r.vatAmountKsh ?: 0
                val remoteMachinePhoto = djangoClient.resolveMediaUrl(r.machinePhotoUrl)
                val remoteOldPartPhoto = djangoClient.resolveMediaUrl(r.oldPartPhotoUrl)
                ServiceOrderEntity(
                    id = localMatch?.id ?: clientId.ifBlank { remoteId.ifBlank { "o_$invoice" } },
                    userId = userId,
                    orderType = ServiceCategory.fromCode(r.orderType.orEmpty().ifBlank { "SPARE_PART" }).code,
                    itemName = r.itemName.orEmpty().ifBlank { localMatch?.itemName.orEmpty() },
                    quantity = qty,
                    unitPriceKsh = unitPrice,
                    totalKsh = subtotal,
                    phone = r.phone.orEmpty().ifBlank { localMatch?.phone.orEmpty() },
                    location = r.location.orEmpty().ifBlank { localMatch?.location.orEmpty() },
                    invoiceNumber = localMatch?.invoiceNumber ?: invoice,
                    notes = r.notes.orEmpty().ifBlank { localMatch?.notes.orEmpty() },
                    orderStatus = r.status.orEmpty().ifBlank { localMatch?.orderStatus ?: "PENDING" },
                    synced = true,
                    createdAtMs = localMatch?.createdAtMs ?: now,
                    productId = localMatch?.productId.orEmpty(),
                    isCustomPart = (r.isCustomPart == true) || (localMatch?.isCustomPart == true),
                    customPartDescription = r.customPartDescription.orEmpty().ifBlank { localMatch?.customPartDescription.orEmpty() },
                    machineModel = r.machineModel.orEmpty().ifBlank { localMatch?.machineModel.orEmpty() },
                    machinePhotoUri = localMatch?.machinePhotoUri.orEmpty().ifBlank { remoteMachinePhoto },
                    oldPartPhotoUri = localMatch?.oldPartPhotoUri.orEmpty().ifBlank { remoteOldPartPhoto },
                    isTradeIn = (r.isTradeIn == true) || (localMatch?.isTradeIn == true),
                    tradeInBrandModel = r.tradeInBrandModel.orEmpty().ifBlank { localMatch?.tradeInBrandModel.orEmpty() },
                    tradeInCapacityEggs = r.tradeInCapacityEggs?.takeIf { it > 0 } ?: localMatch?.tradeInCapacityEggs ?: 0,
                    tradeInCondition = r.tradeInCondition.orEmpty().ifBlank { localMatch?.tradeInCondition.orEmpty() },
                    tradeInExpectedValueKsh = r.tradeInExpectedValueKsh?.takeIf { it > 0 } ?: localMatch?.tradeInExpectedValueKsh ?: 0,
                    shopInvoiceNumber = invoice.ifBlank { localMatch?.shopInvoiceNumber.orEmpty() },
                    vatAmountKsh = vat,
                    grandTotalKsh = r.grandTotalKsh?.takeIf { it > 0 } ?: (subtotal + vat),
                    paymentRequestMsg = r.paymentRequestMsg.orEmpty(),
                    paymentRef = r.paymentRef.orEmpty().ifBlank { localMatch?.paymentRef.orEmpty() },
                    receiptSummary = localMatch?.receiptSummary.orEmpty(),
                    receiptFetchedAtMs = localMatch?.receiptFetchedAtMs ?: 0L,
                )
            }
            if (merged.isNotEmpty()) localDb.serviceOrderDao().upsertAll(merged)
            Result.success(merged.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchDjangoReceipt(order: ServiceOrderEntity): Result<String> = withContext(Dispatchers.IO) {
        val inv = order.shopInvoiceNumber.ifBlank { order.invoiceNumber }.trim()
        if (inv.isBlank()) return@withContext Result.failure(IllegalArgumentException("Order has no shop invoice number yet."))
        if (!djangoClient.hasShopSession()) {
            return@withContext Result.failure(IllegalStateException("Connect to the Django shop server first."))
        }
        try {
            val r = withShopAuthRetry { api -> api.getHatchReceipt(inv) }
            val summary = buildString {
                appendLine("Receipt: ${r.receiptNumber.ifBlank { r.paymentRef.ifBlank { inv } }}")
                appendLine("Invoice: ${r.invoiceNumber.ifBlank { inv }}")
                if (r.customerName.isNotBlank()) appendLine("Customer: ${r.customerName}")
                appendLine("Method: ${r.paymentMethod.ifBlank { "M-Pesa / Cash" }}")
                appendLine("Payment Ref: ${r.paymentRef}")
                if (r.items.isNotEmpty()) {
                    appendLine("Items:")
                    r.items.forEach { li ->
                        appendLine("• ${li.quantity}× ${li.name} — KSh ${li.lineTotalKsh}")
                    }
                }
                appendLine("Subtotal: KSh ${r.subtotalKsh}")
                appendLine("VAT: KSh ${r.vatAmountKsh}")
                appendLine("Grand Total: KSh ${r.grandTotalKsh}")
                if (r.paidAt.isNotBlank()) appendLine("Paid At: ${r.paidAt}")
                append("Status: ${r.status}")
            }
            val updated = order.copy(
                paymentRef = r.paymentRef.ifBlank { order.paymentRef },
                vatAmountKsh = r.vatAmountKsh,
                grandTotalKsh = r.grandTotalKsh.takeIf { it > 0 } ?: order.grandTotalKsh,
                orderStatus = if (r.status.isNotBlank()) r.status else "PAID",
                receiptSummary = summary,
                receiptFetchedAtMs = System.currentTimeMillis(),
            )
            localDb.serviceOrderDao().upsert(updated)
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun isRealShopPurchase(order: ServiceOrderEntity): Boolean {
        return !order.isTradeIn && !order.isCustomPart && order.orderType != "TECHNICIAN"
    }

    suspend fun syncMarketListingsWithDjango(
        userId: String,
        category: String? = null,
        sinceIso: String? = null,
        context: Context? = null,
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (!djangoClient.isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Django server URL is not configured yet."))
        }
        try {
            ensureDjangoJwt()
            // 1) Retry unsynced local listings reusing the exact same permanent listing id + upload photo.
            //    Always submit as PENDING_VERIFICATION so Django /admin/market/ verifies every item.
            val unsyncedMine = localDb.marketListingDao().getMyListingsSnapshot(userId).filter { !it.synced }
            unsyncedMine.forEach { listing ->
                val priv = localDb.marketListingPrivateDao().getByListingId(listing.id)
                runCatching {
                    val created = withShopAuthRetry { api ->
                        api.createMarketListing(
                            DjangoCreateListingRequest(
                                id = listing.id,
                                title = listing.title,
                                category = MarketCategoryCatalog.normalize(listing.category) ?: listing.category,
                                priceKsh = listing.priceKsh,
                                unit = listing.unit,
                                county = listing.county,
                                description = listing.description,
                                status = "PENDING_VERIFICATION",
                                isSvOfficial = false,
                                svDisplayLabel = listing.svDisplayLabel.ifBlank { "Farmer Submission" },
                                isFreeQuotaSlot = listing.isFreeQuotaSlot,
                                listingFeeRef = listing.listingFeeRef,
                                privateSellerName = priv?.sellerName.orEmpty(),
                                privateSellerPhone = priv?.sellerPhone.orEmpty(),
                                privateSellerEmail = priv?.sellerEmail.orEmpty(),
                            )
                        )
                    }
                    val targetId = created.id?.takeIf { it.isNotBlank() } ?: listing.id
                    var resolvedPhoto = djangoClient.resolveMediaUrl(created.effectivePhotoUrl())
                        .ifBlank { listing.localPhotoUri }
                    if (context != null && listing.localPhotoUri.isNotBlank() &&
                        !listing.localPhotoUri.startsWith("http://") &&
                        !listing.localPhotoUri.startsWith("https://")
                    ) {
                        val uri = Uri.parse(listing.localPhotoUri)
                        val bytes = CameraCaptureHelper.readBytesFromUri(context, uri)
                        if (bytes != null) {
                            val name = CameraCaptureHelper.readFileName(context, uri, "$targetId.jpg")
                            val part = MultipartBody.Part.createFormData(
                                "photo",
                                name,
                                bytes.toRequestBody("image/jpeg".toMediaType()),
                            )
                            val mediaRes = runCatching {
                                withShopAuthRetry { api -> api.uploadMarketListingMedia(targetId, part) }
                            }.getOrNull()
                            mediaRes?.effectivePhotoUrl()?.takeIf { it.isNotBlank() }?.let {
                                resolvedPhoto = djangoClient.resolveMediaUrl(it)
                            }
                        }
                    }
                    localDb.marketListingDao().upsert(
                        listing.copy(
                            id = targetId,
                            localPhotoUri = resolvedPhoto,
                            status = created.status?.takeIf { it.isNotBlank() } ?: "PENDING_VERIFICATION",
                            isVerifiedBySv = created.isVerifiedBySv == true,
                            synced = true,
                        )
                    )
                }
            }

            // 2) Pull public ACTIVE listings AND (when authenticated) the farmer's own listings
            //    so Tab 3 (My Postings) shows live PENDING_VERIFICATION/ACTIVE/REJECTED status.
            val publicRemote = withShopAuthRetry { api ->
                api.getMarketListings(category = category, sinceIso = sinceIso)
            }
            val mineRemote = if (djangoClient.hasShopSession()) {
                runCatching {
                    withShopAuthRetry { api -> api.getMarketListings(mineOnly = true) }
                }.getOrDefault(emptyList())
            } else emptyList()

            val now = System.currentTimeMillis()
            val combinedById = linkedMapOf<String, DjangoMarketListingDto>()
            publicRemote.forEach { m -> m.id?.takeIf { it.isNotBlank() }?.let { combinedById[it] = m } }
            mineRemote.forEach { m ->
                m.id?.takeIf { it.isNotBlank() }?.let { combinedById[it] = m.copy(isMine = true) }
            }

            val allRemote = combinedById.values.toList()
            val (keepRemote, removeRemote) = allRemote.partition { m ->
                val status = m.status.orEmpty().uppercase()
                status == "ACTIVE" || m.isMine == true
            }
            val localMineIds = localDb.marketListingDao().getMyListingsSnapshot(userId).map { it.id }.toSet()
            val idsToDelete = removeRemote.mapNotNull { it.id }.filter { it !in localMineIds }
            if (idsToDelete.isNotEmpty()) {
                localDb.marketListingDao().deleteSyncedByIds(idsToDelete)
            }

            val merged = keepRemote.mapNotNull { m ->
                val id = m.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val local = localDb.marketListingDao().getById(id)
                if (local != null && !local.synced) return@mapNotNull null
                val rawCat = m.category.orEmpty()
                val resolvedCategory = MarketCategoryCatalog.normalize(rawCat) ?: rawCat.uppercase().ifBlank { "PRODUCE" }
                val preservedSellerId = when {
                    local?.sellerId?.isNotBlank() == true -> local.sellerId
                    m.isMine == true -> userId
                    else -> ""
                }
                val resolvedStatus = m.status.orEmpty().uppercase().ifBlank { "PENDING_VERIFICATION" }
                val resolvedPhoto = djangoClient.resolveMediaUrl(m.effectivePhotoUrl())
                    .ifBlank { local?.localPhotoUri.orEmpty() }
                MarketListingEntity(
                    id = id,
                    sellerId = preservedSellerId,
                    svDisplayLabel = m.svDisplayLabel?.takeIf { it.isNotBlank() }
                        ?: if (m.isSvOfficial == true) "VoltGo Official" else "VoltGo Verified Seller",
                    title = m.title.orEmpty().ifBlank { local?.title.orEmpty() },
                    category = resolvedCategory,
                    priceKsh = m.effectivePriceKsh(),
                    unit = m.unit?.takeIf { it.isNotBlank() } ?: "each",
                    county = m.county.orEmpty(),
                    description = m.description.orEmpty(),
                    localPhotoUri = resolvedPhoto,
                    status = resolvedStatus,
                    isVerifiedBySv = m.isVerifiedBySv == true,
                    isFreeQuotaSlot = m.isFreeQuotaSlot != false,
                    listingFeeRef = m.listingFeeRef.orEmpty(),
                    viewCount = maxOf(m.viewCount ?: 0, local?.viewCount ?: 0),
                    sellerHasPrivateContact = (m.sellerHasPrivateContact == true) || (local?.sellerHasPrivateContact == true),
                    synced = true,
                    createdAtMs = local?.createdAtMs ?: now,
                )
            }
            if (merged.isNotEmpty()) localDb.marketListingDao().upsertAll(merged)

            // On full unfiltered pull, prune previously synced OTHER sellers' listings no longer active on server
            if (category == null && sinceIso == null) {
                val keepIds = (merged.map { it.id } + localMineIds).distinct()
                if (keepIds.isEmpty()) {
                    localDb.marketListingDao().deleteAllSynced()
                } else {
                    localDb.marketListingDao().deleteSyncedNotIn(keepIds)
                }
            }
            val activeCount = merged.count { it.status.equals("ACTIVE", ignoreCase = true) }
            Result.success(activeCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncWithDjangoServer(
        userId: String,
        context: Context? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        val api = djangoClient.serviceOrNull()
            ?: return@withContext Result.failure(
                IllegalStateException("Django server URL is not configured yet.")
            )
        try {
            // 1) Retry unsent real purchases through /orders (NEVER service_orders), reusing client_order_id = order.id
            var hatchProductsCount = 0
            var hatchOrdersCount = 0
            var marketCount = 0
            if (djangoClient.hasShopSession()) {
                val unsentOrders = localDb.serviceOrderDao().getOrdersSnapshot(userId)
                    .filter { !it.synced && it.shopInvoiceNumber.isBlank() && isRealShopPurchase(it) }
                unsentOrders.forEach { order ->
                    submitOrderToDjangoShop(order, context).onSuccess { updated ->
                        localDb.serviceOrderDao().upsert(updated)
                    }
                }
                hatchOrdersCount = refreshDjangoShopOrders(userId).getOrDefault(0)
            }

            // 2) Reload source-of-truth products (replacing local cache) & active market listings
            hatchProductsCount = fetchDjangoShopProducts().getOrDefault(0)
            marketCount = syncMarketListingsWithDjango(userId, context = context).getOrDefault(0)

            ensureDjangoJwt()
            val fullSyncResult = runCatching {
                // 3) Build strict sync/push/ payload: permanent "id", node_id, max 500 per list,
                //    NO market_listings, NO real purchases inside service_orders.
                val pendingBatches = localDb.batchDao().getBatchesSnapshot(userId)
                    .filter { !it.synced }
                    .take(MAX_SYNC_PUSH_ITEMS)
                val pendingLogs = localDb.powerLogDao().getPowerLogsSnapshot(userId)
                    .filter { !it.synced }
                    .take(MAX_SYNC_PUSH_ITEMS)
                val pendingRepairs = localDb.repairRequestDao().getRepairsSnapshot(userId)
                    .filter { !it.synced }
                    .take(MAX_SYNC_PUSH_ITEMS)
                val pendingServiceRequests = localDb.serviceOrderDao().getOrdersSnapshot(userId)
                    .filter { !it.synced && !isRealShopPurchase(it) }
                    .take(MAX_SYNC_PUSH_ITEMS)
                val pendingInquiries = localDb.marketInquiryDao().getUnsyncedByBuyer(userId)
                    .take(MAX_SYNC_PUSH_ITEMS)

                val pushReq = DjangoSyncPushRequest(
                    nodeId = djangoClient.getNodeId(),
                    batches = pendingBatches.map {
                        mapOf(
                            "id" to it.id,
                            "batch_name" to it.batchName,
                            "species_id" to it.speciesId,
                            "species_name" to it.speciesName,
                            "egg_count" to it.eggCount,
                            "machine_label" to it.machineLabel,
                            "start_epoch_day" to it.startEpochDay,
                            "total_days" to it.totalDays,
                            "lockdown_day" to it.lockdownDay,
                            "target_temp_c" to it.targetTempC,
                            "target_humidity_pct" to it.targetHumidityPct,
                            "lockdown_humidity_pct" to it.lockdownHumidityPct,
                            "status" to it.currentStatus,
                            "notes" to it.notes,
                            "updated_at_ms" to it.updatedAtMs,
                        )
                    },
                    powerLogs = pendingLogs.map {
                        mapOf(
                            "id" to it.id,
                            "area" to it.area,
                            "severity" to it.severity,
                            "duration_minutes" to it.durationMinutes,
                            "source" to it.source,
                            "backup_used" to it.backupUsed,
                            "resolved" to it.resolved,
                            "created_at_ms" to it.createdAtMs,
                        )
                    },
                    repairRequests = pendingRepairs.map {
                        mapOf(
                            "id" to it.id,
                            "invoice_number" to it.invoiceNumber,
                            "issue_category" to it.issueCategory,
                            "started_description" to it.startedDescription,
                            "request_status" to it.requestStatus,
                            "created_at_ms" to it.createdAtMs,
                        )
                    },
                    serviceOrders = pendingServiceRequests.map {
                        mapOf(
                            "id" to it.id,
                            "order_type" to it.orderType,
                            "item_name" to it.itemName,
                            "quantity" to it.quantity,
                            "phone" to it.phone,
                            "location" to it.location,
                            "machine_model" to it.machineModel,
                            "notes" to it.notes,
                            "is_custom_part" to it.isCustomPart,
                            "custom_part_description" to it.customPartDescription,
                            "is_trade_in" to it.isTradeIn,
                            "trade_in_brand_model" to it.tradeInBrandModel,
                            "trade_in_capacity_eggs" to it.tradeInCapacityEggs,
                            "trade_in_condition" to it.tradeInCondition,
                            "trade_in_expected_value_ksh" to it.tradeInExpectedValueKsh,
                            "created_at_ms" to it.createdAtMs,
                        )
                    },
                    marketInquiries = pendingInquiries.map {
                        mapOf(
                            "id" to it.id,
                            "listing_id" to it.listingId,
                            "buyer_name" to it.buyerName,
                            "buyer_phone" to it.buyerPhone,
                            "buyer_location" to it.buyerLocation,
                            "quantity" to it.quantity,
                            "notes" to it.notes,
                            "created_at_ms" to it.createdAtMs,
                        )
                    },
                )

                val hasAnythingToPush = pendingBatches.isNotEmpty() || pendingLogs.isNotEmpty() ||
                    pendingRepairs.isNotEmpty() || pendingServiceRequests.isNotEmpty() ||
                    pendingInquiries.isNotEmpty()

                if (hasAnythingToPush) {
                    val pushRes = withShopAuthRetry { s -> s.syncPush(pushReq) }
                    val rejectedBatches = pushRes.rejectedPositions["batches"].orEmpty().toSet()
                    pendingBatches.forEachIndexed { idx, batch ->
                        if (idx !in rejectedBatches) localDb.batchDao().upsert(batch.copy(synced = true))
                    }
                    val rejectedLogs = pushRes.rejectedPositions["power_logs"].orEmpty().toSet()
                    pendingLogs.forEachIndexed { idx, log ->
                        if (idx !in rejectedLogs) localDb.powerLogDao().upsert(log.copy(synced = true))
                    }
                    val rejectedRepairs = pushRes.rejectedPositions["repair_requests"].orEmpty().toSet()
                    pendingRepairs.forEachIndexed { idx, repair ->
                        if (idx !in rejectedRepairs) localDb.repairRequestDao().upsert(repair.copy(synced = true))
                    }
                    val rejectedServiceOrders = pushRes.rejectedPositions["service_orders"].orEmpty().toSet()
                    pendingServiceRequests.forEachIndexed { idx, order ->
                        if (idx !in rejectedServiceOrders) localDb.serviceOrderDao().upsert(order.copy(synced = true))
                    }
                    val rejectedInquiries = pushRes.rejectedPositions["market_inquiries"].orEmpty().toSet()
                    pendingInquiries.forEachIndexed { idx, inq ->
                        if (idx !in rejectedInquiries) localDb.marketInquiryDao().upsert(inq.copy(synced = true))
                    }
                    if (pushRes.serverTime.isNotBlank()) djangoClient.setLastPullIso(pushRes.serverTime)
                }

                // 4) Pull saved records and merge without overwriting local unsynced edits
                val pull = withShopAuthRetry { s -> s.syncPull(djangoClient.getLastPullIso()) }
                pull.config?.let { cfg ->
                    localDb.appConfigDao().upsert(
                        AppConfigEntity(
                            configKey = "global",
                            commissionRatePct = cfg.commissionRatePct,
                            freeListingLimit = cfg.freeListingLimit,
                            paidListingFeeKsh = cfg.paidListingFeeKsh,
                            mpesaPaybill = cfg.mpesaPaybill,
                            mpesaAccountPrefix = cfg.mpesaAccountPrefix,
                            supportWhatsapp = cfg.supportWhatsapp,
                            supportEmail = cfg.supportEmail,
                            paymentInstructions = cfg.paymentInstructions,
                            brokerTerms = cfg.brokerTerms,
                            serverUpdatedAtMs = System.currentTimeMillis(),
                        )
                    )
                }
                if (pull.kplcNotices.isNotEmpty()) {
                    localDb.kplcNoticeDao().upsertAll(
                        pull.kplcNotices.map { n ->
                            KplcNoticeEntity(
                                id = n.id,
                                region = n.region,
                                county = n.county,
                                area = n.area,
                                disruptionDate = n.disruptionDate,
                                timeWindow = n.timeWindow,
                                durationMinutes = n.durationMinutes,
                                affectedLocations = n.affectedLocations,
                                adviceNote = n.adviceNote,
                                sourcePdfName = n.sourcePdfName,
                                createdAtMs = System.currentTimeMillis(),
                            )
                        }
                    )
                }
                mergePulledSyncRecords(userId, pull)
                if (pull.serverTime.isNotBlank()) djangoClient.setLastPullIso(pull.serverTime)
                pull
            }

            fullSyncResult.fold(
                onSuccess = { pull ->
                    Result.success(
                        "Synced ($hatchProductsCount products, $marketCount market items, $hatchOrdersCount orders, ${pull.kplcNotices.size} notices)."
                    )
                },
                onFailure = { err ->
                    if (hatchProductsCount > 0 || hatchOrdersCount > 0 || marketCount > 0) {
                        Result.success("Synced ($hatchProductsCount products, $marketCount market items, $hatchOrdersCount orders).")
                    } else {
                        Result.failure(err)
                    }
                },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun mergePulledSyncRecords(
        userId: String,
        pull: com.example.data.remote.DjangoSyncPullResponse,
    ) {
        val now = System.currentTimeMillis()
        if (pull.batches.isNotEmpty()) {
            val existing = localDb.batchDao().getBatchesSnapshot(userId).associateBy { it.id }
            val merged = pull.batches.mapNotNull { row ->
                val id = row.str("id").ifBlank { return@mapNotNull null }
                val local = existing[id]
                if (local != null && !local.synced) return@mapNotNull null
                val speciesId = row.str("species_id", local?.speciesId ?: "chicken")
                val sched = BirdSchedules.byId(speciesId)
                BatchEntity(
                    id = id,
                    userId = userId,
                    batchName = row.str("batch_name", local?.batchName ?: "Batch"),
                    speciesId = speciesId,
                    speciesName = row.str("species_name", local?.speciesName ?: sched.name),
                    eggCount = row.int("egg_count", local?.eggCount ?: 0),
                    startEpochDay = row.long("start_epoch_day", local?.startEpochDay ?: (now / 86_400_000L)),
                    totalDays = row.int("total_days", local?.totalDays ?: sched.totalDays),
                    lockdownDay = row.int("lockdown_day", local?.lockdownDay ?: sched.lockdownDay),
                    targetTempC = (row["target_temp_c"] as? Number)?.toDouble() ?: local?.targetTempC ?: sched.targetTempC,
                    targetHumidityPct = row.int("target_humidity_pct", local?.targetHumidityPct ?: sched.targetHumidityPct),
                    lockdownHumidityPct = row.int("lockdown_humidity_pct", local?.lockdownHumidityPct ?: sched.lockdownHumidityPct),
                    currentStatus = row.str("status", local?.currentStatus ?: "INCUBATING"),
                    hatchedCount = row.int("hatched_count", local?.hatchedCount ?: 0),
                    machineLabel = row.str("machine_label", local?.machineLabel ?: "Incubator"),
                    notes = row.str("notes", local?.notes.orEmpty()),
                    completedMilestones = local?.completedMilestones.orEmpty(),
                    remindersEnabled = local?.remindersEnabled ?: true,
                    lockdownConfirmed = local?.lockdownConfirmed ?: false,
                    synced = true,
                    updatedAtMs = row.long("updated_at_ms", local?.updatedAtMs ?: now),
                )
            }
            if (merged.isNotEmpty()) localDb.batchDao().upsertAll(merged)
        }

        if (pull.powerLogs.isNotEmpty()) {
            val existing = localDb.powerLogDao().getPowerLogsSnapshot(userId).associateBy { it.id }
            val merged = pull.powerLogs.mapNotNull { row ->
                val id = row.str("id").ifBlank { return@mapNotNull null }
                val local = existing[id]
                if (local != null && !local.synced) return@mapNotNull null
                PowerLogEntity(
                    id = id,
                    userId = userId,
                    area = row.str("area", local?.area ?: "Farm"),
                    severity = row.str("severity", local?.severity ?: "MEDIUM"),
                    source = row.str("source", local?.source ?: "FARMER_REPORT"),
                    durationMinutes = row.int("duration_minutes", local?.durationMinutes ?: 0),
                    backupUsed = row.str("backup_used", local?.backupUsed.orEmpty()),
                    adviceNote = row.str("advice_note", local?.adviceNote.orEmpty()),
                    resolved = (row["resolved"] as? Boolean) ?: local?.resolved ?: false,
                    synced = true,
                    createdAtMs = row.long("created_at_ms", local?.createdAtMs ?: now),
                )
            }
            if (merged.isNotEmpty()) localDb.powerLogDao().upsertAll(merged)
        }

        if (pull.repairRequests.isNotEmpty()) {
            val existing = localDb.repairRequestDao().getRepairsSnapshot(userId).associateBy { it.id }
            val merged = pull.repairRequests.mapNotNull { row ->
                val id = row.str("id").ifBlank { return@mapNotNull null }
                val local = existing[id]
                if (local != null && !local.synced) return@mapNotNull null
                RepairRequestEntity(
                    id = id,
                    userId = userId,
                    invoiceNumber = row.str("invoice_number", local?.invoiceNumber.orEmpty()),
                    issueCategory = row.str("issue_category", local?.issueCategory ?: "Other"),
                    startedDescription = row.str("started_description", local?.startedDescription.orEmpty()),
                    mediaType = local?.mediaType ?: "NONE",
                    localUri = local?.localUri.orEmpty(),
                    requestStatus = row.str("request_status", local?.requestStatus ?: "OPEN"),
                    synced = true,
                    createdAtMs = row.long("created_at_ms", local?.createdAtMs ?: now),
                )
            }
            if (merged.isNotEmpty()) localDb.repairRequestDao().upsertAll(merged)
        }

        if (pull.serviceOrders.isNotEmpty()) {
            val existing = localDb.serviceOrderDao().getOrdersSnapshot(userId).associateBy { it.id }
            val merged = pull.serviceOrders.mapNotNull { row ->
                val id = row.str("id").ifBlank { return@mapNotNull null }
                val local = existing[id]
                if (local != null && !local.synced) return@mapNotNull null
                val qty = row.int("quantity", local?.quantity ?: 1).coerceAtLeast(1)
                val unit = row.int("unit_price_ksh", local?.unitPriceKsh ?: 0)
                ServiceOrderEntity(
                    id = id,
                    userId = userId,
                    orderType = ServiceCategory.fromCode(row.str("order_type", local?.orderType ?: "SPARE_PART")).code,
                    itemName = row.str("item_name", local?.itemName.orEmpty()),
                    quantity = qty,
                    unitPriceKsh = unit,
                    totalKsh = row.int("total_ksh", local?.totalKsh ?: (qty * unit)),
                    phone = row.str("phone", local?.phone.orEmpty()),
                    location = row.str("location", local?.location.orEmpty()),
                    invoiceNumber = row.str("invoice_number", local?.invoiceNumber.orEmpty()),
                    notes = row.str("notes", local?.notes.orEmpty()),
                    orderStatus = row.str("status", local?.orderStatus ?: "PENDING"),
                    synced = true,
                    createdAtMs = row.long("created_at_ms", local?.createdAtMs ?: now),
                    isCustomPart = (row["is_custom_part"] as? Boolean) ?: local?.isCustomPart ?: false,
                    customPartDescription = row.str("custom_part_description", local?.customPartDescription.orEmpty()),
                    machineModel = row.str("machine_model", local?.machineModel.orEmpty()),
                    isTradeIn = (row["is_trade_in"] as? Boolean) ?: local?.isTradeIn ?: false,
                    tradeInBrandModel = row.str("trade_in_brand_model", local?.tradeInBrandModel.orEmpty()),
                    tradeInCapacityEggs = row.int("trade_in_capacity_eggs", local?.tradeInCapacityEggs ?: 0),
                    tradeInCondition = row.str("trade_in_condition", local?.tradeInCondition.orEmpty()),
                    tradeInExpectedValueKsh = row.int("trade_in_expected_value_ksh", local?.tradeInExpectedValueKsh ?: 0),
                )
            }
            if (merged.isNotEmpty()) localDb.serviceOrderDao().upsertAll(merged)
        }
    }

    private fun Map<String, Any?>.str(key: String, fallback: String = ""): String =
        (this[key] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: fallback

    private fun Map<String, Any?>.int(key: String, fallback: Int = 0): Int = when (val v = this[key]) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull() ?: fallback
        else -> fallback
    }

    private fun Map<String, Any?>.long(key: String, fallback: Long = 0L): Long = when (val v = this[key]) {
        is Number -> v.toLong()
        is String -> v.toLongOrNull() ?: fallback
        else -> fallback
    }

    companion object {
        private const val MAX_SYNC_PUSH_ITEMS = 500
    }

    // --- Manual Sync All Pending Offline Records (Firestore + Django if configured) ---

    suspend fun syncAllPending(userId: String): Result<Int> {
        var pushed = 0
        var lastError: Throwable? = null

        localDb.farmerProfileDao().getProfile(userId)?.let { profile ->
            pushProfile(profile, isCreateCheck = false).onFailure { lastError = it }
        }
        localDb.batchDao().getBatchesSnapshot(userId).filter { !it.synced }.forEach { batch ->
            pushBatch(batch, forceCreate = false).onSuccess { pushed++ }.onFailure { lastError = it }
        }
        localDb.powerLogDao().getPowerLogsSnapshot(userId).filter { !it.synced }.forEach { log ->
            pushPowerLog(log, forceCreate = false).onSuccess { pushed++ }.onFailure { lastError = it }
        }
        localDb.marketingStoryDao().getStoriesSnapshot(userId).filter { !it.synced }.forEach { story ->
            pushStory(story).onSuccess { pushed++ }.onFailure { lastError = it }
        }
        localDb.repairRequestDao().getRepairsSnapshot(userId).filter { !it.synced }.forEach { repair ->
            pushRepair(repair).onSuccess { pushed++ }.onFailure { lastError = it }
        }
        localDb.serviceOrderDao().getOrdersSnapshot(userId).filter { !it.synced }.forEach { order ->
            pushServiceOrder(order).onSuccess { pushed++ }.onFailure { lastError = it }
        }
        localDb.marketListingDao().getMyListingsSnapshot(userId).filter { !it.synced }.forEach { listing ->
            val priv = localDb.marketListingPrivateDao().getByListingId(listing.id)
            pushMarketListing(listing, priv, isNew = false).onSuccess { pushed++ }.onFailure { lastError = it }
        }
        localDb.marketInquiryDao().getUnsyncedByBuyer(userId).forEach { inquiry ->
            pushMarketInquiry(inquiry).onSuccess { pushed++ }.onFailure { lastError = it }
        }

        if (djangoClient.isConfigured()) {
            syncWithDjangoServer(userId)
        }

        return if (lastError != null && pushed == 0) {
            Result.failure(lastError!!)
        } else {
            Result.success(pushed)
        }
    }

    // --- Live Django Wiring Diagnostics ---

    suspend fun runDjangoWiringDiagnostics(overrideBaseUrl: String? = null): List<WiringCheckResult> =
        withContext(Dispatchers.IO) {
            val rawTarget = overrideBaseUrl?.trim().orEmpty().ifBlank { djangoClient.getBaseUrl() }
            val base = if (rawTarget.endsWith("/")) rawTarget else "$rawTarget/"
            if (!base.startsWith("http://") && !base.startsWith("https://")) {
                return@withContext listOf(
                    WiringCheckResult(
                        endpoint = "Server URL",
                        label = "Django Tunnel Address",
                        ok = false,
                        detail = "Enter a valid https:// or http:// server URL first.",
                    )
                )
            }

            val token = djangoClient.getAuthToken()
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()

            val checks = listOf(
                Triple("api/v1/products?include_backups=true", "Products & Prices", false),
                Triple("api/v1/market/listings/", "Market Listings", false),
                Triple("api/v1/orders", "Shop Orders", true),
                Triple("api/v1/kplc/regions", "KPLC Regions", false),
                Triple("api/v1/news", "News Feed", false),
                Triple("api/v1/config/", "App Config", false),
            )

            checks.map { (path, label, needsAuth) ->
                val url = "$base$path"
                val reqBuilder = Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "application/json")
                    .header("X-Client-Platform", "android")
                if (token.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer $token")
                }

                val startNs = System.nanoTime()
                try {
                    client.newCall(reqBuilder.build()).execute().use { response ->
                        val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                        val body = response.body?.string().orEmpty()
                        val code = response.code
                        if (response.isSuccessful) {
                            val countHint = extractJsonCountHint(body)
                            val okDetail = if (countHint.isNotBlank()) "$code OK • $countHint" else "$code OK"
                            com.example.data.remote.ApiDebugLog.record(
                                method = "GET",
                                fullUrl = url,
                                statusCode = code,
                                latencyMs = latencyMs,
                                detail = okDetail,
                            )
                            WiringCheckResult(
                                endpoint = "/$path",
                                label = label,
                                ok = true,
                                httpCode = code,
                                latencyMs = latencyMs,
                                detail = okDetail,
                            )
                        } else {
                            val hint = when (code) {
                                401 -> if (needsAuth && token.isBlank()) {
                                    "401 — sign in with WhatsApp OTP first"
                                } else {
                                    "401 Unauthorized — token missing/expired"
                                }
                                403 -> "403 Forbidden — permission denied"
                                404 -> "404 Not Found — missing in hatch/urls.py"
                                in 500..599 -> "$code Server Error — check Django logs"
                                else -> "HTTP $code"
                            }
                            com.example.data.remote.ApiDebugLog.record(
                                method = "GET",
                                fullUrl = url,
                                statusCode = code,
                                latencyMs = latencyMs,
                                detail = body.take(180).ifBlank { hint },
                            )
                            WiringCheckResult(
                                endpoint = "/$path",
                                label = label,
                                ok = false,
                                httpCode = code,
                                latencyMs = latencyMs,
                                detail = hint,
                            )
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                    val msg = e.localizedMessage?.take(90) ?: "Unreachable / timeout"
                    com.example.data.remote.ApiDebugLog.record(
                        method = "GET",
                        fullUrl = url,
                        statusCode = null,
                        latencyMs = latencyMs,
                        detail = msg,
                    )
                    WiringCheckResult(
                        endpoint = "/$path",
                        label = label,
                        ok = false,
                        latencyMs = latencyMs,
                        detail = msg,
                    )
                }
            }
        }

    private fun extractJsonCountHint(body: String): String {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            when {
                trimmed.startsWith("[") -> {
                    val len = JSONArray(trimmed).length()
                    "$len item${if (len == 1) "" else "s"}"
                }
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    val listKey = listOf("results", "items", "products", "listings", "orders", "notices")
                        .firstOrNull { obj.has(it) && obj.optJSONArray(it) != null }
                    if (listKey != null) {
                        val len = obj.getJSONArray(listKey).length()
                        "$len $listKey"
                    } else {
                        "JSON object"
                    }
                }
                else -> ""
            }
        } catch (_: Exception) {
            "non-JSON response"
        }
    }
}
