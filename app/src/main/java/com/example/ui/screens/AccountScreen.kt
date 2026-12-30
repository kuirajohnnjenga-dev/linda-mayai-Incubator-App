package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.OfflineFarmAuth
import com.example.data.WiringCheckResult
import com.example.data.remote.ApiDebugLog
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvNavy
import com.example.ui.theme.SvNavyLifted
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltOrange
import com.example.viewmodel.HatchPulseUiState

@Composable
fun AccountScreen(
    uiState: HatchPulseUiState,
    userEmail: String,
    fallbackName: String,
    isOfflineSession: Boolean = false,
    onToggleLanguage: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    onActivateOwner: (farmName: String, county: String, whatsapp: String, invoice: String) -> Unit,
    onSelectMonthlyPlan: (farmName: String, county: String, phone: String) -> Unit,
    onSaveWaterAlarm: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onUpdateFarmDetails: (displayName: String, farmName: String, county: String, phone: String) -> Unit,
    onOpenRepair: () -> Unit,
    onOpenAiAdvisor: () -> Unit,
    onWatchIntro: () -> Unit,
    onOpenAdminHub: () -> Unit,
    onNavigatePower: () -> Unit,
    onNavigateLearn: () -> Unit,
    onSyncNow: () -> Unit,
    onTestReminder: () -> Unit,
    onSignOut: () -> Unit,
    wiringChecks: List<WiringCheckResult> = emptyList(),
    isRunningWiringTest: Boolean = false,
    onSaveTempBaseUrl: (String) -> Unit = {},
    onResetBaseUrl: () -> Unit = {},
    onRunWiringTest: (String) -> Unit = {},
) {
    val s = LocalAppStrings.current
    val c = SvTheme.colors
    val isSw = s.lang == AppLanguage.SW
    val context = LocalContext.current
    val profile = uiState.profile

    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: fallbackName) }
    var farmName by remember(profile?.farmName) { mutableStateOf(profile?.farmName ?: "") }
    var county by remember(profile?.county) { mutableStateOf(profile?.county ?: "Nairobi") }
    var whatsappPhone by remember(profile?.smsPhone) { mutableStateOf(profile?.smsPhone ?: "") }
    var invoiceNumber by remember(profile?.machineSerial) { mutableStateOf(profile?.machineSerial ?: "") }

    var waterEnabled by remember(profile?.waterReminderEnabled) { mutableStateOf(profile?.waterReminderEnabled ?: true) }
    var waterHour by remember(profile?.waterReminderHour) { mutableIntStateOf(profile?.waterReminderHour ?: 8) }
    var waterMinute by remember(profile?.waterReminderMinute) { mutableIntStateOf(profile?.waterReminderMinute ?: 0) }

    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinSavedMessage by remember { mutableStateOf<String?>(null) }
    var showApiContracts by remember { mutableStateOf(false) }

    val isVerifiedOwner = profile?.machineVerified == true || profile?.planType == "FREE_OWNER"
    val formattedTime = "%02d:%02d".format(waterHour, waterMinute)
    val canActivateOwner = whatsappPhone.filter(Char::isDigit).length >= 9 && invoiceNumber.trim().length >= 5
    val canSavePin = newPin.length in 4..6 && newPin.all(Char::isDigit) && newPin == confirmPin
    val canSaveFarm = displayName.trim().length >= 2

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Profile Hero + Language Toggle (cohesive VoltGo Navy + Volt Orange)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (c.isDark) SvNavyLifted else SvNavy),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: fallbackName.ifBlank { "Farmer" },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = if (isOfflineSession) {
                                    "Offline Mode (Phone + PIN)"
                                } else {
                                    userEmail.ifBlank { "Signed in with Google" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                color = if (isVerifiedOwner) SvVoltOrange else Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(99.dp),
                            ) {
                                Text(
                                    text = HatchHelpers.planDisplayLabel(profile?.planType ?: "TRIAL", isVerifiedOwner) +
                                        " • ${profile?.planStatus ?: "ACTIVE"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isVerifiedOwner) SvNavy else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Surface(
                            color = SvVoltOrange,
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(99.dp))
                                .clickable(onClick = onToggleLanguage)
                                .testTag("account_language_toggle"),
                        ) {
                            Text(
                                text = s.switchLangLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = SvNavy,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            // 1b. Quick Access to Distributed Features (KPLC Power & Training/Stories)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onNavigatePower,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("account_open_power_button"),
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.navPower, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onNavigateLearn,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("account_open_learn_button"),
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.navLearn, maxLines = 1)
                    }
                }
            }

            if (uiState.isAdmin) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "VoltGo Admin Hub",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            val pendingVerify = uiState.marketListings.count { it.status == "PENDING_VERIFICATION" }
                            val newDeals = uiState.marketInquiries.count { it.status == "NEW" }
                            Text(
                                text = "$newDeals new buyer inquiry • $pendingVerify listing(s) pending review • Catalog & KPLC PDF uploader",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                            Button(
                                onClick = onOpenAdminHub,
                                colors = FarmButtons.primary(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("account_open_admin_hub_button"),
                            ) {
                                Text("Open Admin Hub", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 2. Daily Water / Humidity Check Reminder Time Picker
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    s.dailyWaterSettingTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    s.dailyWaterSettingDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = waterEnabled,
                                onCheckedChange = { waterEnabled = it },
                                modifier = Modifier.testTag("water_reminder_switch"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            waterHour = hour
                                            waterMinute = minute
                                        },
                                        waterHour,
                                        waterMinute,
                                        true,
                                    ).show()
                                },
                                enabled = waterEnabled,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("water_pick_time_button"),
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${s.chooseTimeBtn}: $formattedTime")
                            }
                            Button(
                                onClick = { onSaveWaterAlarm(waterEnabled, waterHour, waterMinute) },
                                colors = FarmButtons.primary(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("water_save_time_button"),
                            ) {
                                Text(s.saveWaterTimeBtn)
                            }
                        }
                    }
                }
            }

            // 3. Offline Farm PIN Card (for offline unlock + cautious batch delete)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.accentText)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSw) "PIN ya Usalama (Bila Mtandao)" else "Farm Safety PIN (Offline Unlock & Delete)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = if (isSw) {
                                "Inatumika kufungua app bila mtandao na kabla ya kufuta kundi."
                            } else {
                                "Used to unlock your saved batches offline with your phone number and prevent accidental deletion."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                                label = { Text(if (isSw) "PIN Mpya (4–6)" else "New PIN (4–6)") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = confirmPin,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                                label = { Text(if (isSw) "Rudia PIN" else "Confirm PIN") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pinSavedMessage != null) {
                            Text(pinSavedMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = c.positive)
                        }
                        Button(
                            onClick = {
                                if (OfflineFarmAuth.updatePin(context, newPin)) {
                                    pinSavedMessage = if (isSw) "PIN imehifadhiwa!" else "Safety PIN saved!"
                                    newPin = ""
                                    confirmPin = ""
                                }
                            },
                            enabled = canSavePin,
                            colors = FarmButtons.dark(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_save_pin_button"),
                        ) {
                            Text(if (isSw) "Hifadhi PIN" else "Save Safety PIN")
                        }
                    }
                }
            }

            // 4. WhatsApp Number + Invoice Number Free Owner Activation
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            s.accountPlanTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Surface(
                            color = when {
                                uiState.shopSession.isConnected -> c.positiveContainer
                                uiState.shopSession.isSessionExpired -> c.alertContainer
                                isVerifiedOwner -> c.positiveContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val verificationText = when {
                                uiState.shopSession.isConnected -> {
                                    if (isSw) {
                                        "Imethibitishwa kwenye Django • Siku ${uiState.shopSession.daysUntilExpiry} zimebaki kabla ya kuhuisha WhatsApp."
                                    } else {
                                        "Verified on Django • Expires in ${uiState.shopSession.daysUntilExpiry} day${if (uiState.shopSession.daysUntilExpiry == 1) "" else "s"} (renews monthly)."
                                    }
                                }
                                uiState.shopSession.isSessionExpired -> {
                                    if (isSw) {
                                        "Uthibitisho wa mwezi umekwisha. Tafadhali thibitisha tena kwa msimbo wa WhatsApp."
                                    } else {
                                        "Monthly WhatsApp verification expired. Re-verify via WhatsApp code."
                                    }
                                }
                                isVerifiedOwner -> {
                                    "${s.verifiedOwnerMsg}\nWhatsApp: ${profile?.smsPhone} • Invoice: ${profile?.machineSerial}"
                                }
                                else -> {
                                    if (isSw) {
                                        "${s.unverifiedMsg}\nUthibitisho wote hufanyika kwenye seva ya Django."
                                    } else {
                                        "${s.unverifiedMsg}\nAll account and invoice verifications happen on the Django server."
                                    }
                                }
                            }
                            Text(
                                text = verificationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    uiState.shopSession.isConnected -> c.positive
                                    uiState.shopSession.isSessionExpired -> c.alert
                                    isVerifiedOwner -> c.positive
                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.padding(12.dp),
                            )
                        }

                        OutlinedTextField(
                            value = whatsappPhone,
                            onValueChange = { whatsappPhone = it },
                            label = { Text(s.whatsappLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_whatsapp_input"),
                        )

                        OutlinedTextField(
                            value = invoiceNumber,
                            onValueChange = { invoiceNumber = it.uppercase() },
                            label = { Text(s.invoiceLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_invoice_input"),
                        )

                        Button(
                            onClick = { onActivateOwner(farmName, county, whatsappPhone, invoiceNumber) },
                            enabled = canActivateOwner,
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("account_activate_owner_button"),
                        ) {
                            Text(s.activateOwnerBtn)
                        }

                        OutlinedButton(
                            onClick = { onSelectMonthlyPlan(farmName, county, whatsappPhone) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_subscribe_300_button"),
                        ) {
                            Text(s.monthlyPlanBtn)
                        }
                    }
                }
            }

            // 5. Repair Request Entry Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            s.repairTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            s.repairSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenRepair,
                            colors = FarmButtons.dark(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("account_open_repair_button"),
                        ) {
                            Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.newRepairBtn)
                        }
                    }
                }
            }

            // 6. Farm Details, Re-run Setup & KPLC Region
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            s.farmProfileTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(s.yourNameLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = farmName,
                            onValueChange = { farmName = it },
                            label = { Text(s.farmNameLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = county,
                            onValueChange = { county = it },
                            label = { Text(s.countyLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = onNavigatePower,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("${s.kplcRegionLabel}: ${profile?.kplcRegion ?: "Nairobi"}")
                        }
                        Button(
                            onClick = { onUpdateFarmDetails(displayName, farmName, county, whatsappPhone) },
                            enabled = canSaveFarm,
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(s.saveFarmBtn)
                        }
                        OutlinedButton(
                            onClick = onOpenSetupWizard,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_open_setup_wizard"),
                        ) {
                            Text(if (isSw) "Fungua Mipangilio ya Mwanzo Tena" else "Run First-Time Setup Again")
                        }
                        val apiLogs by ApiDebugLog.entries.collectAsStateWithLifecycle()
                        val failingApiCount = apiLogs.count { it.isError }
                        OutlinedButton(
                            onClick = { showApiContracts = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_api_contracts_button"),
                        ) {
                            Text(
                                if (failingApiCount > 0) {
                                    "API Diagnostics & Temp URL ($failingApiCount failed)"
                                } else {
                                    "API Diagnostics & Temp Server URL"
                                }
                            )
                        }
                    }
                }
            }

            // 7. Offline Sync & Test Alarm
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            s.syncCardTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "Last synced: ${HatchHelpers.formatTimestamp(profile?.lastSyncedAtMs ?: 0L)} • ${uiState.unsyncedCount} ${s.offlinePending}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onSyncNow,
                                enabled = !uiState.isSyncing && !isOfflineSession,
                                colors = FarmButtons.positive(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("account_sync_now_button"),
                            ) {
                                if (uiState.isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text(s.syncNowBtn)
                                }
                            }
                            OutlinedButton(
                                onClick = onTestReminder,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("account_test_alarm_button"),
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.testAlertBtn)
                            }
                        }
                    }
                }
            }

            // 8. About Linda Mayai, Intro Video & AI Advisor
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Linda Mayai Incubator App",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isSw) {
                                "Imetengenezwa na Eng John Kuira, VoltGo Team"
                            } else {
                                "Developed by Eng John Kuira, VoltGo Team"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.accentText,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onWatchIntro,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("account_watch_intro_button"),
                            ) {
                                Text(if (isSw) "Video ya Utangulizi" else "Watch Intro")
                            }
                            Button(
                                onClick = onOpenAiAdvisor,
                                colors = FarmButtons.primary(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("account_open_ai_button"),
                            ) {
                                Text(if (isSw) "Uliza AI" else "AI Advisor")
                            }
                        }
                    }
                }
            }

            // 9. Sign Out / Lock
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = c.alert),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("account_sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isOfflineSession) {
                            if (isSw) "Funga Programu (PIN)" else "Lock App (Quick PIN)"
                        } else {
                            s.signOutBtn
                        }
                    )
                }
            }
        }
    }

    if (showApiContracts) {
        ApiDiagnosticsDialog(
            currentBaseUrl = uiState.djangoBaseUrl,
            wiringChecks = wiringChecks,
            isRunningWiringTest = isRunningWiringTest,
            onSaveTempBaseUrl = onSaveTempBaseUrl,
            onResetBaseUrl = onResetBaseUrl,
            onRunWiringTest = onRunWiringTest,
            onDismiss = { showApiContracts = false },
        )
    }
}
