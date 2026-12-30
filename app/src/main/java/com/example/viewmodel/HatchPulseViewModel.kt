package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAccess
import com.example.data.BirdSchedules
import com.example.data.HatchPulseRepository
import com.example.data.KplcRegions
import com.example.data.MarketCategoryCatalog
import com.example.data.ServiceCategory
import com.example.data.WiringCheckResult
import com.example.data.local.AppConfigEntity
import com.example.data.local.BatchEntity
import com.example.data.local.CatalogItemEntity
import com.example.data.local.FarmerProfileEntity
import com.example.data.local.KplcNoticeEntity
import com.example.data.local.MarketInquiryEntity
import com.example.data.local.MarketListingEntity
import com.example.data.local.MarketListingPrivateEntity
import com.example.data.local.MarketingStoryEntity
import com.example.data.local.PowerLogEntity
import com.example.data.local.RepairRequestEntity
import com.example.data.local.ServiceOrderEntity
import com.example.data.remote.DjangoKplcRegionItemDto
import com.example.data.remote.DjangoNewsItemDto
import com.example.notifications.HatchReminderReceiver
import com.example.notifications.ReminderScheduler
import com.example.power.DevicePowerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.TimeUnit

data class PdfUploadUiState(
    val isUploading: Boolean = false,
    val lastResultMessage: String? = null,
    val lastParsedCount: Int = 0,
    val lastPushCount: Int = 0,
    val lastEmailCount: Int = 0,
    val isError: Boolean = false,
)

data class ShopSessionUiState(
    val tunnelUrl: String = "",
    val isConnected: Boolean = false,
    val customerName: String = "",
    val customerPhone: String = "",
    val verifiedInvoice: String = "",
    val statusMsg: String = "",
    val otpChallengeId: String = "",
    val otpSentToPhone: String = "",
    val isOtpBusy: Boolean = false,
    val daysUntilExpiry: Int = 0,
    val isSessionExpired: Boolean = false,
)

data class HatchPulseUiState(
    val profile: FarmerProfileEntity? = null,
    val batches: List<BatchEntity> = emptyList(),
    val powerLogs: List<PowerLogEntity> = emptyList(),
    val stories: List<MarketingStoryEntity> = emptyList(),
    val repairs: List<RepairRequestEntity> = emptyList(),
    val serviceOrders: List<ServiceOrderEntity> = emptyList(),
    val marketListings: List<MarketListingEntity> = emptyList(),
    val privateSellerContacts: List<MarketListingPrivateEntity> = emptyList(),
    val marketInquiries: List<MarketInquiryEntity> = emptyList(),
    val appConfig: AppConfigEntity? = null,
    val catalogItems: List<CatalogItemEntity> = emptyList(),
    val kplcNotices: List<KplcNoticeEntity> = emptyList(),
    val isAdmin: Boolean = false,
    val djangoBaseUrl: String = "",
    val djangoSyncStatus: String = "",
    val shopSession: ShopSessionUiState = ShopSessionUiState(),
    val pdfUploadState: PdfUploadUiState = PdfUploadUiState(),
    val unsyncedCount: Int = 0,
    val isSyncing: Boolean = false,
    val statusBannerMessage: String? = null,
) {
    val effectiveCommissionPct: Int get() = appConfig?.commissionRatePct ?: 10
    val effectiveFreeListingLimit: Int get() = appConfig?.freeListingLimit ?: 2
    val effectivePaidListingFeeKsh: Int get() = appConfig?.paidListingFeeKsh ?: 0
}

class HatchPulseViewModel(
    private val repository: HatchPulseRepository,
    val currentUserId: String,
    private val currentDisplayName: String,
    private val currentUserEmail: String? = null,
    val isOfflineSession: Boolean = false,
) : ViewModel() {

    val isAdmin: Boolean = !isOfflineSession &&
        (AdminAccess.isAdminEmail(currentUserEmail) || repository.isCurrentUserAdmin())

    private val _isSyncing = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()
    private val _djangoBaseUrl = MutableStateFlow(repository.djangoClient.getBaseUrl())
    private val _djangoSyncStatus = MutableStateFlow(
        if (repository.djangoClient.isConfigured()) "Server URL configured" else "Not configured (using offline cache + cloud mirror)"
    )
    private val _pdfUploadState = MutableStateFlow(PdfUploadUiState())
    private val _shopSession = MutableStateFlow(buildShopSessionState())
    private val _activeReceiptText = MutableStateFlow<String?>(null)
    val activeReceiptText: StateFlow<String?> = _activeReceiptText.asStateFlow()
    private val _wiringChecks = MutableStateFlow<List<WiringCheckResult>>(emptyList())
    val wiringChecks: StateFlow<List<WiringCheckResult>> = _wiringChecks.asStateFlow()
    private val _isRunningWiringTest = MutableStateFlow(false)
    val isRunningWiringTest: StateFlow<Boolean> = _isRunningWiringTest.asStateFlow()

    private val _newsItems = MutableStateFlow<List<DjangoNewsItemDto>>(emptyList())
    val newsItems: StateFlow<List<DjangoNewsItemDto>> = _newsItems.asStateFlow()
    private val _remoteKplcRegions = MutableStateFlow<List<DjangoKplcRegionItemDto>>(emptyList())
    val remoteKplcRegions: StateFlow<List<DjangoKplcRegionItemDto>> = _remoteKplcRegions.asStateFlow()
    private val _isRefreshingProducts = MutableStateFlow(false)
    val isRefreshingProducts: StateFlow<Boolean> = _isRefreshingProducts.asStateFlow()
    private val _isRefreshingMarket = MutableStateFlow(false)
    val isRefreshingMarket: StateFlow<Boolean> = _isRefreshingMarket.asStateFlow()
    private val _isRefreshingOrders = MutableStateFlow(false)
    val isRefreshingOrders: StateFlow<Boolean> = _isRefreshingOrders.asStateFlow()
    private val _isRefreshingPower = MutableStateFlow(false)
    val isRefreshingPower: StateFlow<Boolean> = _isRefreshingPower.asStateFlow()
    private val _isRefreshingNews = MutableStateFlow(false)
    val isRefreshingNews: StateFlow<Boolean> = _isRefreshingNews.asStateFlow()

    private fun buildShopSessionState(
        statusOverride: String? = null,
        otpChallengeId: String = "",
        otpSentToPhone: String = "",
        isOtpBusy: Boolean = false,
    ): ShopSessionUiState {
        val c = repository.djangoClient
        val expired = c.isSessionExpired()
        val connected = c.hasShopSession()
        val daysLeft = if (connected) c.getDaysUntilExpiry() else 0
        val defaultStatus = when {
            connected -> "Verified on Django • expires in $daysLeft day${if (daysLeft == 1) "" else "s"}"
            expired -> "Monthly WhatsApp verification expired. Please re-verify."
            else -> "Verify with WhatsApp code (renews monthly)"
        }
        return ShopSessionUiState(
            tunnelUrl = c.getBaseUrl(),
            isConnected = connected,
            customerName = c.getCustomerName(),
            customerPhone = c.getCustomerPhone(),
            verifiedInvoice = c.getVerifiedInvoice(),
            statusMsg = statusOverride ?: defaultStatus,
            otpChallengeId = otpChallengeId,
            otpSentToPhone = otpSentToPhone,
            isOtpBusy = isOtpBusy,
            daysUntilExpiry = daysLeft,
            isSessionExpired = expired,
        )
    }

    private val coreFlow = combine(
        repository.observeProfile(currentUserId),
        repository.observeBatches(currentUserId),
        repository.observePowerLogs(currentUserId),
        repository.observeStories(currentUserId),
        repository.observeRepairs(currentUserId),
    ) { profile, batches, logs, stories, repairs ->
        HatchPulseUiState(
            profile = profile,
            batches = batches,
            powerLogs = logs,
            stories = stories,
            repairs = repairs,
            isAdmin = isAdmin,
        )
    }

    private val commerceFlow = combine(
        repository.observeServiceOrders(currentUserId),
        repository.observeMarketListings(),
        repository.observeMarketInquiries(currentUserId, isAdmin),
        repository.observeAppConfig(),
        repository.observeCatalogItems(includeInactive = isAdmin),
    ) { orders, listings, inquiries, config, catalog ->
        CommerceSlice(orders, listings, inquiries, config, catalog)
    }

    private val nodeMetaFlow = combine(
        repository.observeKplcNotices(),
        repository.observeMarketListingPrivateAll(),
        repository.observeUnsyncedCount(currentUserId),
        _isSyncing,
        _statusBanner,
    ) { notices, privContacts, unsynced, syncing, msg ->
        MetaSlice(notices, privContacts, unsynced, syncing, msg)
    }

    private val serverFlow = combine(
        _djangoBaseUrl,
        _djangoSyncStatus,
        _pdfUploadState,
        _shopSession,
    ) { url, status, pdf, shop ->
        ServerSlice(url, status, pdf, shop)
    }

    val uiState: StateFlow<HatchPulseUiState> = combine(
        coreFlow,
        commerceFlow,
        nodeMetaFlow,
        serverFlow,
    ) { core, commerce, meta, server ->
        core.copy(
            serviceOrders = commerce.orders,
            marketListings = commerce.listings,
            marketInquiries = commerce.inquiries,
            appConfig = commerce.config,
            catalogItems = commerce.catalog,
            kplcNotices = meta.notices,
            privateSellerContacts = if (isAdmin) meta.privateContacts else meta.privateContacts.filter { it.sellerId == currentUserId },
            unsyncedCount = meta.unsyncedCount,
            isSyncing = meta.isSyncing,
            statusBannerMessage = meta.banner,
            isAdmin = isAdmin,
            djangoBaseUrl = server.url,
            djangoSyncStatus = server.status,
            pdfUploadState = server.pdf,
            shopSession = server.shop,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HatchPulseUiState(
            isAdmin = isAdmin,
            djangoBaseUrl = _djangoBaseUrl.value,
            shopSession = _shopSession.value,
        ),
    )

    init {
        if (!isOfflineSession) {
            viewModelScope.launch { repository.ensureProfileInitialized(currentUserId, currentDisplayName) }
            viewModelScope.launch { repository.observeRemoteProfileSync(currentUserId).collect { } }
            viewModelScope.launch { repository.observeRemoteBatchesSync(currentUserId).collect { } }
            viewModelScope.launch { repository.observeRemotePowerLogsSync(currentUserId).collect { } }
            viewModelScope.launch { repository.observeRemoteStoriesSync(currentUserId).collect { } }
            viewModelScope.launch { repository.observeRemoteRepairsSync(currentUserId).collect { } }
            viewModelScope.launch { repository.observeRemoteServiceOrdersSync(currentUserId).collect { } }
            viewModelScope.launch { repository.observeRemoteAppConfigSync().collect { } }
            viewModelScope.launch { repository.observeRemoteCatalogSync().collect { } }
            viewModelScope.launch { repository.observeRemoteKplcNoticesSync().collect { } }
            viewModelScope.launch { repository.observeRemoteMarketListingsSync().collect { } }
            viewModelScope.launch { repository.observeRemoteMarketInquiriesSync(currentUserId, isAdmin).collect { } }
            if (isAdmin) {
                viewModelScope.launch { repository.observeRemoteMarketPrivateForAdminSync().collect { } }
            }
            if (repository.djangoClient.isConfigured()) {
                viewModelScope.launch { syncWithDjangoServer() }
                viewModelScope.launch { refreshOutages() }
                viewModelScope.launch { refreshNews() }
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    // --- Django Thin-Node Sync Controls ---

    fun saveDjangoBaseUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isNotBlank() &&
            !trimmed.startsWith("https://", ignoreCase = true) &&
            !trimmed.startsWith("http://", ignoreCase = true)
        ) {
            _statusBanner.value = "Base URL must start with https:// or http://"
            return
        }
        val activeUrl = repository.djangoClient.setTemporaryBaseUrl(trimmed)
        _djangoBaseUrl.value = activeUrl
        val isTemp = repository.djangoClient.hasTemporaryOverride()
        _djangoSyncStatus.value = if (isTemp) {
            "Temporary override active: $activeUrl"
        } else {
            "Build-time default: $activeUrl"
        }
        _shopSession.value = buildShopSessionState(_djangoSyncStatus.value)
        _statusBanner.value = if (isTemp) {
            "Temporary server URL saved. Next request will use it."
        } else {
            "Reverted to build-time server URL."
        }
    }

    fun resetDjangoBaseUrl() {
        val defaultUrl = repository.djangoClient.clearTemporaryBaseUrl()
        _djangoBaseUrl.value = defaultUrl
        _djangoSyncStatus.value = "Build-time default: $defaultUrl"
        _shopSession.value = buildShopSessionState(_djangoSyncStatus.value)
        _statusBanner.value = "Reverted to build-time server URL."
    }

    fun syncWithDjangoServer(context: Context? = null) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.syncWithDjangoServer(currentUserId, context = context)
            _isSyncing.value = false
            res.fold(
                onSuccess = { msg ->
                    _djangoSyncStatus.value = msg
                    _shopSession.value = buildShopSessionState(msg)
                    _statusBanner.value = msg
                },
                onFailure = { err ->
                    val msg = err.message ?: "Could not reach Django server."
                    _djangoSyncStatus.value = "Sync failed: $msg"
                    _shopSession.value = buildShopSessionState("Sync failed: $msg")
                    _statusBanner.value = msg
                },
            )
        }
    }

    fun requestWhatsappOtp(phone: String) {
        val cleanPhone = phone.filter { it.isDigit() || it == '+' }.trim()
        if (cleanPhone.filter(Char::isDigit).length < 9) {
            _statusBanner.value = "Enter a valid WhatsApp phone number."
            return
        }
        viewModelScope.launch {
            _shopSession.value = _shopSession.value.copy(
                tunnelUrl = repository.djangoClient.getBaseUrl(),
                isOtpBusy = true,
                statusMsg = "Sending WhatsApp code...",
            )
            val res = repository.requestWhatsappOtp(cleanPhone)
            res.fold(
                onSuccess = { dto ->
                    val chId = dto.effectiveChallengeId().ifBlank { cleanPhone }
                    val msg = dto.effectiveMessage().ifBlank { "WhatsApp verification code sent to $cleanPhone." }
                    _djangoBaseUrl.value = repository.djangoClient.getBaseUrl()
                    _shopSession.value = buildShopSessionState(
                        statusOverride = msg,
                        otpChallengeId = chId,
                        otpSentToPhone = cleanPhone,
                        isOtpBusy = false,
                    )
                    _statusBanner.value = msg
                },
                onFailure = { err ->
                    val msg = err.message ?: "Could not send WhatsApp code."
                    _shopSession.value = buildShopSessionState(statusOverride = msg, isOtpBusy = false)
                    _statusBanner.value = msg
                },
            )
        }
    }

    fun verifyWhatsappOtp(
        phone: String,
        code: String,
        displayName: String = "",
        county: String = "",
        farmName: String = "",
        context: Context? = null,
    ) {
        val cleanCode = code.trim()
        val challengeId = _shopSession.value.otpChallengeId
        if (cleanCode.length < 4) {
            _statusBanner.value = "Enter the WhatsApp code you received."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            _shopSession.value = _shopSession.value.copy(isOtpBusy = true, statusMsg = "Verifying code on Django...")
            val res = repository.verifyWhatsappOtp(
                phone = phone,
                challengeId = challengeId,
                code = cleanCode,
                userId = currentUserId,
                displayName = displayName,
                county = county,
                farmName = farmName,
                context = context,
            )
            _isSyncing.value = false
            res.fold(
                onSuccess = { msg ->
                    _djangoBaseUrl.value = repository.djangoClient.getBaseUrl()
                    _shopSession.value = buildShopSessionState(statusOverride = msg)
                    _djangoSyncStatus.value = msg
                    _statusBanner.value = msg
                    refreshOutages()
                    refreshNews()
                },
                onFailure = { err ->
                    val msg = err.message ?: "Invalid or expired WhatsApp code."
                    _shopSession.value = _shopSession.value.copy(isOtpBusy = false, statusMsg = msg)
                    _statusBanner.value = msg
                },
            )
        }
    }

    fun resetWhatsappOtpStep() {
        _shopSession.value = buildShopSessionState()
    }

    fun disconnectDjangoShop() {
        repository.disconnectDjangoShop()
        _shopSession.value = buildShopSessionState("Disconnected")
        _statusBanner.value = "Disconnected from Django shop."
    }

    fun refreshDjangoShopProducts() {
        if (_isRefreshingProducts.value) return
        viewModelScope.launch {
            _isRefreshingProducts.value = true
            val res = repository.fetchDjangoShopProducts()
            _isRefreshingProducts.value = false
            res.fold(
                onSuccess = { count ->
                    val msg = "Loaded $count live products from server."
                    _shopSession.value = buildShopSessionState(msg)
                    _statusBanner.value = msg
                },
                onFailure = { err ->
                    _statusBanner.value = err.message ?: "Could not load shop products."
                },
            )
        }
    }

    fun refreshMarketListings(context: Context? = null) {
        if (_isRefreshingMarket.value) return
        viewModelScope.launch {
            _isRefreshingMarket.value = true
            val res = repository.syncMarketListingsWithDjango(currentUserId, context = context)
            _isRefreshingMarket.value = false
            res.fold(
                onSuccess = { count ->
                    _statusBanner.value = "Market synced ($count active listings)."
                },
                onFailure = { err ->
                    _statusBanner.value = err.message ?: "Could not sync market listings."
                },
            )
        }
    }

    fun refreshOutages(regionOverride: String? = null) {
        if (_isRefreshingPower.value) return
        viewModelScope.launch {
            _isRefreshingPower.value = true
            val regionsRes = repository.fetchKplcRegions()
            regionsRes.onSuccess { list ->
                if (list.isNotEmpty()) _remoteKplcRegions.value = list
            }
            val profileRegion = uiState.value.profile?.kplcRegion.orEmpty()
            val selectedName = regionOverride?.takeIf { it.isNotBlank() } ?: profileRegion
            val matchedRemote = _remoteKplcRegions.value.firstOrNull {
                it.id.equals(selectedName, ignoreCase = true) ||
                    it.name.equals(selectedName, ignoreCase = true)
            }
            val regionId = matchedRemote?.id
                ?: _remoteKplcRegions.value.firstOrNull()?.id
                ?: selectedName.lowercase().replace(' ', '_').ifBlank { "nairobi" }
            repository.fetchKplcInterruptions(regionId = regionId)
            _isRefreshingPower.value = false
        }
    }

    fun refreshNews() {
        if (_isRefreshingNews.value) return
        viewModelScope.launch {
            _isRefreshingNews.value = true
            val res = repository.fetchNews()
            _isRefreshingNews.value = false
            res.onSuccess { items ->
                _newsItems.value = items
            }
        }
    }

    fun runWiringDiagnostics(overrideUrl: String? = null) {
        if (_isRunningWiringTest.value) return
        viewModelScope.launch {
            _isRunningWiringTest.value = true
            try {
                val results = repository.runDjangoWiringDiagnostics(overrideUrl)
                _wiringChecks.value = results
                val okCount = results.count { it.ok }
                _statusBanner.value = "Django wiring check: $okCount/${results.size} endpoints ready."
            } finally {
                _isRunningWiringTest.value = false
            }
        }
    }

    fun refreshDjangoShopOrders() {
        if (_isRefreshingOrders.value) return
        viewModelScope.launch {
            _isRefreshingOrders.value = true
            val res = repository.refreshDjangoShopOrders(currentUserId)
            _isRefreshingOrders.value = false
            res.fold(
                onSuccess = { count ->
                    val msg = "Checked $count shop orders."
                    _shopSession.value = buildShopSessionState(msg)
                    _statusBanner.value = msg
                },
                onFailure = { err ->
                    _statusBanner.value = err.message ?: "Could not check orders."
                },
            )
        }
    }

    fun fetchOrderReceipt(order: ServiceOrderEntity) {
        if (order.receiptSummary.isNotBlank() && !repository.djangoClient.hasShopSession()) {
            _activeReceiptText.value = order.receiptSummary
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.fetchDjangoReceipt(order)
            _isSyncing.value = false
            res.fold(
                onSuccess = { summary -> _activeReceiptText.value = summary },
                onFailure = { err ->
                    if (order.receiptSummary.isNotBlank()) {
                        _activeReceiptText.value = order.receiptSummary
                    } else {
                        _statusBanner.value = err.message ?: "Receipt not ready yet."
                    }
                },
            )
        }
    }

    fun dismissReceiptDialog() {
        _activeReceiptText.value = null
    }

    // --- Incubation Batch CRUD ---

    fun createBatch(
        context: Context,
        batchName: String,
        speciesId: String,
        eggCount: Int,
        machineLabel: String,
        startDaysAgo: Int,
        notes: String,
        remindersEnabled: Boolean,
    ) {
        val schedule = BirdSchedules.byId(speciesId)
        val todayEpochDay = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        val startEpochDay = todayEpochDay - startDaysAgo.coerceIn(0, schedule.totalDays - 1)
        val currentDay = startDaysAgo + 1
        val initialStatus = if (currentDay >= schedule.lockdownDay) "LOCKDOWN" else "INCUBATING"
        val batchId = "b_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val batch = BatchEntity(
            id = batchId,
            userId = currentUserId,
            batchName = batchName.trim().ifBlank { "${schedule.shortName} Batch" }.take(80),
            speciesId = schedule.id,
            speciesName = schedule.name,
            eggCount = eggCount.coerceIn(1, 50000),
            startEpochDay = startEpochDay,
            totalDays = schedule.totalDays,
            lockdownDay = schedule.lockdownDay,
            targetTempC = schedule.targetTempC,
            targetHumidityPct = schedule.targetHumidityPct,
            lockdownHumidityPct = schedule.lockdownHumidityPct,
            currentStatus = initialStatus,
            hatchedCount = 0,
            machineLabel = machineLabel.trim().ifBlank { "SV Digital Incubator" }.take(60),
            notes = notes.trim().take(500),
            completedMilestones = if (startDaysAgo >= 1) "1" else "",
            remindersEnabled = remindersEnabled,
            lockdownConfirmed = false,
            synced = false,
            updatedAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val result = repository.saveBatch(batch, isNew = true)
            val profile = uiState.value.profile
            if (profile != null && profile.focusedBatchId.isBlank()) {
                repository.saveProfile(profile.copy(focusedBatchId = batch.id))
            }
            if (remindersEnabled) {
                ReminderScheduler.scheduleBatchReminders(context.applicationContext, batch)
            }
            _statusBanner.value = if (result.isSuccess) {
                "Batch saved & alarms started."
            } else {
                "Batch saved offline. Alarms are active."
            }
        }
    }

    fun confirmLockdownFlat(context: Context, batch: BatchEntity) {
        val current = batch.completedMilestones.split(",").mapNotNull { it.trim().toIntOrNull() }.toMutableSet()
        current.add(batch.lockdownDay)
        val updated = batch.copy(
            lockdownConfirmed = true,
            currentStatus = if (batch.currentStatus == "INCUBATING") "LOCKDOWN" else batch.currentStatus,
            completedMilestones = current.sorted().joinToString(","),
            updatedAtMs = System.currentTimeMillis(),
        )
        ReminderScheduler.cancelHourlyLockdownAlert(context.applicationContext, batch.id)
        ReminderScheduler.cancelImportantMilestoneAlarm(context.applicationContext, batch.id, batch.lockdownDay)
        viewModelScope.launch {
            val res = repository.saveBatch(updated, isNew = false)
            _statusBanner.value = if (res.isSuccess) {
                "Confirmed! Hourly stop-turning alarms silenced."
            } else {
                "Confirmed offline. Hourly alarms silenced."
            }
        }
    }

    fun confirmImportantMilestone(context: Context, batch: BatchEntity, dayNumber: Int, title: String) {
        val current = batch.completedMilestones.split(",").mapNotNull { it.trim().toIntOrNull() }.toMutableSet()
        current.add(dayNumber)
        val isLockdown = dayNumber == batch.lockdownDay
        val updated = batch.copy(
            lockdownConfirmed = if (isLockdown) true else batch.lockdownConfirmed,
            currentStatus = if (dayNumber >= batch.lockdownDay && batch.currentStatus == "INCUBATING") "LOCKDOWN" else batch.currentStatus,
            completedMilestones = current.sorted().joinToString(","),
            updatedAtMs = System.currentTimeMillis(),
        )
        ReminderScheduler.cancelImportantMilestoneAlarm(context.applicationContext, batch.id, dayNumber)
        if (isLockdown) {
            ReminderScheduler.cancelHourlyLockdownAlert(context.applicationContext, batch.id)
        }
        viewModelScope.launch {
            val res = repository.saveBatch(updated, isNew = false)
            _statusBanner.value = if (res.isSuccess) {
                "Confirmed: Day $dayNumber ($title). Alarm silenced!"
            } else {
                "Confirmed offline: Day $dayNumber ($title). Alarm silenced!"
            }
        }
    }

    fun setFocusedBatch(batchId: String) {
        val profile = uiState.value.profile ?: return
        viewModelScope.launch {
            repository.saveProfile(profile.copy(focusedBatchId = batchId))
            _statusBanner.value = "Home screen now focuses on this batch."
        }
    }

    fun toggleMilestoneDone(batch: BatchEntity, dayNumber: Int) {
        val current = batch.completedMilestones.split(",").mapNotNull { it.trim().toIntOrNull() }.toMutableSet()
        if (!current.add(dayNumber)) current.remove(dayNumber)
        val updated = batch.copy(
            completedMilestones = current.sorted().joinToString(","),
            currentStatus = if (dayNumber >= batch.lockdownDay && batch.currentStatus == "INCUBATING") {
                "LOCKDOWN"
            } else batch.currentStatus,
            updatedAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch { repository.saveBatch(updated, isNew = false) }
    }

    fun updateBatchHatchStatus(batch: BatchEntity, status: String, hatchedCount: Int, notes: String) {
        val updated = batch.copy(
            currentStatus = status,
            hatchedCount = hatchedCount.coerceIn(0, batch.eggCount),
            notes = notes.trim().take(500),
            updatedAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val res = repository.saveBatch(updated, isNew = false)
            _statusBanner.value = if (res.isSuccess) "Batch status updated & synced." else "Updated offline."
        }
    }

    fun updateBatchParameters(
        context: Context,
        batch: BatchEntity,
        batchName: String,
        eggCount: Int,
        machineLabel: String,
        notes: String,
        remindersEnabled: Boolean,
    ) {
        val updated = batch.copy(
            batchName = batchName.trim().ifBlank { batch.batchName }.take(80),
            eggCount = eggCount.coerceIn(1, 50000),
            machineLabel = machineLabel.trim().ifBlank { batch.machineLabel }.take(60),
            notes = notes.trim().take(500),
            remindersEnabled = remindersEnabled,
            updatedAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val res = repository.saveBatch(updated, isNew = false)
            ReminderScheduler.scheduleBatchReminders(context.applicationContext, updated)
            _statusBanner.value = if (res.isSuccess) {
                "Batch updated & synced."
            } else {
                "Batch updated offline."
            }
        }
    }

    fun updateBatchNotes(batch: BatchEntity, notes: String) {
        val updated = batch.copy(
            notes = notes.trim().take(500),
            updatedAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val res = repository.saveBatch(updated, isNew = false)
            _statusBanner.value = if (res.isSuccess) "Notes saved & synced." else "Notes saved offline."
        }
    }

    fun applyOnboardingProfile(
        displayName: String,
        farmName: String,
        town: String,
        kplcRegion: String,
        phone: String,
        invoiceNumber: String,
        waterHour: Int,
        waterMinute: Int,
    ) {
        val cleanInvoice = invoiceNumber.trim().uppercase()
        val hasInvoice = cleanInvoice.length >= 5
        val existing = uiState.value.profile ?: FarmerProfileEntity(
            userId = currentUserId,
            displayName = displayName.ifBlank { currentDisplayName }.take(80),
            farmName = farmName.take(80),
            county = town.ifBlank { "Nairobi" }.take(60),
            kplcRegion = kplcRegion.ifBlank { "Nairobi" }.take(40),
            planType = if (hasInvoice) "FREE_OWNER" else "TRIAL",
            planStatus = "ACTIVE",
            monthlyFeeKsh = if (hasInvoice) 0 else 300,
            machineSerial = cleanInvoice.take(40),
            machineVerified = hasInvoice,
            smsPhone = phone.take(24),
            focusedBatchId = "",
            waterReminderEnabled = true,
            waterReminderHour = waterHour.coerceIn(0, 23),
            waterReminderMinute = waterMinute.coerceIn(0, 59),
            lastSyncedAtMs = 0L,
        )
        val updated = existing.copy(
            displayName = displayName.ifBlank { existing.displayName }.take(80),
            farmName = farmName.ifBlank { existing.farmName }.take(80),
            county = town.ifBlank { existing.county }.take(60),
            kplcRegion = kplcRegion.ifBlank { existing.kplcRegion }.take(40),
            smsPhone = phone.ifBlank { existing.smsPhone }.take(24),
            machineSerial = if (hasInvoice) cleanInvoice.take(40) else existing.machineSerial,
            machineVerified = hasInvoice || existing.machineVerified,
            planType = if (hasInvoice) "FREE_OWNER" else existing.planType,
            monthlyFeeKsh = if (hasInvoice) 0 else existing.monthlyFeeKsh,
            waterReminderEnabled = true,
            waterReminderHour = waterHour.coerceIn(0, 23),
            waterReminderMinute = waterMinute.coerceIn(0, 59),
        )
        viewModelScope.launch { repository.saveProfile(updated) }
    }

    fun deleteBatch(batchId: String) {
        viewModelScope.launch {
            repository.deleteBatch(currentUserId, batchId)
            _statusBanner.value = "Batch deleted."
        }
    }

    // --- Power Logs ---

    fun logPowerDisruption(
        context: Context,
        area: String,
        severity: String,
        source: String,
        durationMinutes: Int,
        backupUsed: String,
        adviceNote: String,
    ) {
        val logId = "p_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val log = PowerLogEntity(
            id = logId,
            userId = currentUserId,
            area = area.trim().ifBlank { uiState.value.profile?.county?.ifBlank { "Hatchery Room" } ?: "Hatchery Room" }.take(80),
            severity = severity,
            source = source,
            durationMinutes = durationMinutes.coerceIn(0, 10080),
            backupUsed = backupUsed.trim().ifBlank { "Thermal Blanket" }.take(80),
            adviceNote = adviceNote.trim().ifBlank { buildBackupAdvice(severity) }.take(300),
            resolved = false,
            synced = false,
            createdAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val res = repository.savePowerLog(log, isNew = true)
            if (severity == "HIGH" || severity == "CRITICAL") {
                ReminderScheduler.sendImmediateAlert(
                    context = context.applicationContext,
                    title = "Power Alert: ${log.area}",
                    message = log.adviceNote,
                    channelId = HatchReminderReceiver.CHANNEL_POWER,
                )
            }
            _statusBanner.value = if (res.isSuccess) "Power disruption logged & synced." else "Power log saved offline."
        }
    }

    fun logDevicePowerSnapshot(context: Context, powerState: DevicePowerState) {
        val severity = when {
            powerState.onExternalPower -> "LOW"
            powerState.batteryPct <= 25 -> "CRITICAL"
            powerState.batteryPct <= 50 -> "HIGH"
            else -> "MEDIUM"
        }
        val advice = if (powerState.onExternalPower) {
            "Mains power connected (${powerState.batteryPct}%). Keep backup inverter battery topped up."
        } else {
            "External power disconnected (${powerState.batteryPct}%). Close incubator door and ready backup heat."
        }
        logPowerDisruption(
            context = context,
            area = uiState.value.profile?.county?.ifBlank { "Device Monitor" } ?: "Device Monitor",
            severity = severity,
            source = "DEVICE_SENSOR",
            durationMinutes = if (powerState.onExternalPower) 0 else 15,
            backupUsed = if (powerState.onExternalPower) "AC Mains" else "Phone/Inverter Monitoring",
            adviceNote = advice,
        )
    }

    fun togglePowerLogResolved(log: PowerLogEntity) {
        viewModelScope.launch { repository.savePowerLog(log.copy(resolved = !log.resolved), isNew = false) }
    }

    fun logScheduledKplcCut(
        context: Context,
        regionName: String,
        townArea: String,
        durationMinutes: Int,
        windowLabel: String,
        backupPlan: String,
    ) {
        val label = townArea.trim().ifBlank { regionName }
        val advice = if (windowLabel.isNotBlank()) {
            "KPLC cut ($regionName): $windowLabel. Prepare backup battery or warm water bottles 1 hour early."
        } else {
            "KPLC planned cut in $regionName. Prepare backup heat and keep the incubator door closed."
        }
        logPowerDisruption(
            context = context,
            area = "$label ($regionName)",
            severity = if (durationMinutes >= 240) "HIGH" else "MEDIUM",
            source = "KPLC_SCHEDULED",
            durationMinutes = durationMinutes.coerceIn(30, 1440),
            backupUsed = backupPlan.trim().ifBlank { "Battery / Warm Water" },
            adviceNote = advice,
        )
    }

    fun updateKplcRegion(regionName: String, townOrCounty: String = "") {
        val existing = uiState.value.profile ?: return
        val matched = if (regionName.isNotBlank()) {
            KplcRegions.byName(regionName)
        } else {
            KplcRegions.matchFromLocation(townOrCounty) ?: KplcRegions.byName(existing.kplcRegion)
        }
        viewModelScope.launch {
            repository.saveProfile(
                existing.copy(
                    kplcRegion = matched.name,
                    county = townOrCounty.trim().ifBlank { existing.county }.take(60),
                )
            )
            _statusBanner.value = "KPLC region set to ${matched.name}."
        }
    }

    // --- Stories ---

    fun createMarketingStory(
        title: String,
        caption: String,
        mediaType: String,
        speciesName: String,
        hatchRatePct: Int,
        localUri: String,
        shareConsent: Boolean,
    ) {
        val story = MarketingStoryEntity(
            id = "s_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            userId = currentUserId,
            title = title.trim().ifBlank { "Hatch Success Update" }.take(100),
            caption = caption.trim().take(400),
            mediaType = mediaType,
            speciesName = speciesName.trim().ifBlank { "Kienyeji Chicken" }.take(60),
            hatchRatePct = hatchRatePct.coerceIn(0, 100),
            localUri = localUri.take(500),
            shareConsent = shareConsent,
            synced = false,
            createdAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val res = repository.saveStory(story)
            _statusBanner.value = if (res.isSuccess) "Story saved!" else "Story saved offline."
        }
    }

    fun deleteMarketingStory(storyId: String) {
        viewModelScope.launch {
            repository.deleteStory(currentUserId, storyId)
            _statusBanner.value = "Story deleted."
        }
    }

    // --- Reminders & Account ---

    fun saveWaterReminderSettings(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        isSwahili: Boolean,
    ) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        ReminderScheduler.scheduleDailyWaterReminder(
            context = context.applicationContext,
            enabled = enabled,
            hour = safeHour,
            minute = safeMinute,
            isSwahili = isSwahili,
        )
        val existing = uiState.value.profile ?: return
        viewModelScope.launch {
            val res = repository.saveProfile(
                existing.copy(
                    waterReminderEnabled = enabled,
                    waterReminderHour = safeHour,
                    waterReminderMinute = safeMinute,
                )
            )
            val hh = safeHour.toString().padStart(2, '0')
            val mm = safeMinute.toString().padStart(2, '0')
            _statusBanner.value = when {
                !enabled -> "Daily water alarm turned off."
                res.isSuccess -> "Daily water alarm set for $hh:$mm."
                else -> "Daily water alarm set offline for $hh:$mm."
            }
        }
    }

    fun activatePurchasedAccount(
        farmName: String,
        county: String,
        whatsappNumber: String,
        invoiceNumber: String,
    ) {
        val cleanPhone = whatsappNumber.filter { it.isDigit() || it == '+' }.trim()
        val cleanInvoice = invoiceNumber.trim().uppercase()
        if (cleanPhone.filter(Char::isDigit).length < 9) {
            _statusBanner.value = "Enter a valid WhatsApp number (e.g. 0712345678)."
            return
        }
        if (cleanInvoice.length < 5 || !cleanInvoice.matches(Regex("^[A-Z0-9\\-/]+$"))) {
            _statusBanner.value = "Enter your invoice number (min 5 letters/digits, e.g. INV-1042)."
            return
        }
        val matchedRegion = KplcRegions.matchFromLocation(county)?.name
            ?: uiState.value.profile?.kplcRegion ?: "Nairobi"
        val existing = uiState.value.profile ?: FarmerProfileEntity(
            userId = currentUserId,
            displayName = currentDisplayName.ifBlank { "Farmer" },
            farmName = farmName,
            county = county,
            kplcRegion = matchedRegion,
            planType = "FREE_OWNER",
            planStatus = "ACTIVE",
            monthlyFeeKsh = 0,
            machineSerial = cleanInvoice,
            machineVerified = true,
            smsPhone = cleanPhone,
            focusedBatchId = "",
            waterReminderEnabled = true,
            waterReminderHour = 8,
            waterReminderMinute = 0,
            lastSyncedAtMs = 0L,
        )
        viewModelScope.launch {
            val res = repository.saveProfile(
                existing.copy(
                    farmName = farmName.trim().take(80),
                    county = county.trim().ifBlank { existing.county }.take(60),
                    kplcRegion = matchedRegion,
                    smsPhone = cleanPhone.take(24),
                    machineSerial = cleanInvoice.take(40),
                    machineVerified = true,
                    planType = "FREE_OWNER",
                    planStatus = "ACTIVE",
                    monthlyFeeKsh = 0,
                )
            )
            _statusBanner.value = if (res.isSuccess) {
                "Free Owner account active! Invoice $cleanInvoice saved."
            } else {
                "Saved offline. Will confirm when connected."
            }
        }
    }

    fun selectMonthlyPlan(farmName: String, county: String, phone: String) {
        val matchedRegion = KplcRegions.matchFromLocation(county)?.name
            ?: uiState.value.profile?.kplcRegion ?: "Nairobi"
        val existing = uiState.value.profile ?: FarmerProfileEntity(
            userId = currentUserId,
            displayName = currentDisplayName.ifBlank { "Farmer" },
            farmName = farmName,
            county = county,
            kplcRegion = matchedRegion,
            planType = "MONTHLY_300",
            planStatus = "PENDING_PAYMENT",
            monthlyFeeKsh = 300,
            machineSerial = "",
            machineVerified = false,
            smsPhone = phone,
            focusedBatchId = "",
            waterReminderEnabled = true,
            waterReminderHour = 8,
            waterReminderMinute = 0,
            lastSyncedAtMs = 0L,
        )
        viewModelScope.launch {
            val res = repository.saveProfile(
                existing.copy(
                    farmName = farmName.trim().take(80),
                    county = county.trim().take(60),
                    kplcRegion = matchedRegion,
                    smsPhone = phone.trim().take(24),
                    planType = "MONTHLY_300",
                    planStatus = "PENDING_PAYMENT",
                    monthlyFeeKsh = 300,
                    machineVerified = false,
                )
            )
            _statusBanner.value = if (res.isSuccess) {
                "KSh 300/month plan saved. Finish payment via official support."
            } else {
                "Plan choice saved offline."
            }
        }
    }

    fun updateFarmDetails(displayName: String, farmName: String, county: String, phone: String) {
        val existing = uiState.value.profile ?: return
        val matchedRegion = KplcRegions.matchFromLocation(county)?.name ?: existing.kplcRegion
        viewModelScope.launch {
            val res = repository.saveProfile(
                existing.copy(
                    displayName = displayName.trim().ifBlank { existing.displayName }.take(80),
                    farmName = farmName.trim().take(80),
                    county = county.trim().take(60),
                    kplcRegion = matchedRegion,
                    smsPhone = phone.trim().take(24),
                )
            )
            _statusBanner.value = if (res.isSuccess) "Farm details saved." else "Saved offline."
        }
    }

    // --- Repair & Service Orders ---

    fun submitRepairRequest(
        invoiceNumber: String,
        issueCategory: String,
        startedDescription: String,
        mediaType: String,
        localUri: String,
    ) {
        val cleanInvoice = invoiceNumber.trim().uppercase().take(40)
        val cleanDesc = startedDescription.trim().take(500)
        if (cleanInvoice.length < 4) {
            _statusBanner.value = "Please enter your invoice number for repair."
            return
        }
        if (cleanDesc.isBlank()) {
            _statusBanner.value = "Please write when the problem started."
            return
        }
        val repair = RepairRequestEntity(
            id = "r_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            userId = currentUserId,
            invoiceNumber = cleanInvoice,
            issueCategory = issueCategory.trim().ifBlank { "Other" }.take(60),
            startedDescription = cleanDesc,
            mediaType = mediaType.takeIf { it in listOf("NONE", "PHOTO", "VIDEO") } ?: "NONE",
            localUri = localUri.take(500),
            requestStatus = "OPEN",
            synced = false,
            createdAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val res = repository.saveRepair(repair)
            _statusBanner.value = if (res.isSuccess) {
                "Repair request saved! Tap Send to Support to share your photo/video."
            } else {
                "Repair request saved offline."
            }
        }
    }

    fun deleteRepairRequest(repairId: String) {
        viewModelScope.launch {
            repository.deleteRepair(currentUserId, repairId)
            _statusBanner.value = "Repair request removed."
        }
    }

    fun placeServiceOrder(
        context: Context? = null,
        orderType: String,
        itemName: String,
        quantity: Int,
        unitPriceKsh: Int,
        phone: String,
        location: String,
        invoiceNumber: String,
        notes: String,
        productId: String = "",
        isCustomPart: Boolean = false,
        customPartDescription: String = "",
        machineModel: String = "",
        machinePhotoUri: String = "",
        oldPartPhotoUri: String = "",
        isTradeIn: Boolean = false,
        tradeInBrandModel: String = "",
        tradeInCapacityEggs: Int = 0,
        tradeInCondition: String = "",
        tradeInExpectedValueKsh: Int = 0,
    ) {
        val cleanPhone = phone.filter { it.isDigit() || it == '+' }.trim()
        val cleanLoc = location.trim().take(80)
        if (cleanPhone.filter(Char::isDigit).length < 9) {
            _statusBanner.value = "Enter a valid phone / WhatsApp number."
            return
        }
        if (cleanLoc.length < 2) {
            _statusBanner.value = "Enter your town or delivery location."
            return
        }
        if (itemName.trim().isBlank()) {
            _statusBanner.value = "Enter the part or item name."
            return
        }
        val safeQty = quantity.coerceIn(1, 5000)
        val safeUnit = unitPriceKsh.coerceIn(0, 1000000)
        val order = ServiceOrderEntity(
            id = "o_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            userId = currentUserId,
            orderType = ServiceCategory.fromCode(orderType).code,
            itemName = itemName.trim().take(100),
            quantity = safeQty,
            unitPriceKsh = safeUnit,
            totalKsh = (safeQty * safeUnit).coerceIn(0, 50000000),
            phone = cleanPhone.take(24),
            location = cleanLoc,
            invoiceNumber = invoiceNumber.trim().uppercase().take(40),
            notes = notes.trim().take(400),
            orderStatus = if (isCustomPart || isTradeIn) "AWAITING_QUOTE" else "PENDING",
            synced = false,
            createdAtMs = System.currentTimeMillis(),
            productId = productId.trim().take(80),
            isCustomPart = isCustomPart,
            customPartDescription = customPartDescription.trim().take(600),
            machineModel = machineModel.trim().take(100),
            machinePhotoUri = machinePhotoUri.trim().take(500),
            oldPartPhotoUri = oldPartPhotoUri.trim().take(500),
            isTradeIn = isTradeIn,
            tradeInBrandModel = tradeInBrandModel.trim().take(120),
            tradeInCapacityEggs = tradeInCapacityEggs.coerceAtLeast(0),
            tradeInCondition = tradeInCondition.trim().take(24),
            tradeInExpectedValueKsh = tradeInExpectedValueKsh.coerceAtLeast(0),
        )
        viewModelScope.launch {
            val res = repository.saveServiceOrder(order, context)
            res.fold(
                onSuccess = { savedOrder ->
                    _statusBanner.value = if (savedOrder.shopInvoiceNumber.isNotBlank()) {
                        "Order sent to VoltGo Django! Invoice ${savedOrder.shopInvoiceNumber} created."
                    } else {
                        "Order sent directly to VoltGo Django."
                    }
                },
                onFailure = { err ->
                    _statusBanner.value =
                        "Saved locally — not yet sent to Django (${err.message ?: "check WhatsApp login/connection"}). Tap Retry Upload."
                },
            )
        }
    }

    fun retryUploadServiceOrder(order: ServiceOrderEntity, context: Context? = null) {
        viewModelScope.launch {
            val res = repository.retryUploadServiceOrder(order, context)
            res.fold(
                onSuccess = { updated ->
                    _statusBanner.value = if (updated.shopInvoiceNumber.isNotBlank()) {
                        "Order sent to VoltGo! Invoice ${updated.shopInvoiceNumber}."
                    } else {
                        "Order sent to VoltGo Django!"
                    }
                },
                onFailure = { err ->
                    _statusBanner.value =
                        "Still could not send order to Django: ${err.message ?: "check connection or WhatsApp verification"}."
                },
            )
        }
    }

    fun deleteServiceOrder(orderId: String) {
        viewModelScope.launch {
            repository.deleteServiceOrder(currentUserId, orderId)
            _statusBanner.value = "Order removed."
        }
    }

    // --- VoltGo Brokered Marketplace (PII Hidden, 2 Free Slots, 10% Commission) ---

    fun createBrokeredMarketListing(
        title: String,
        category: String,
        priceKsh: Int,
        unit: String,
        county: String,
        description: String,
        localPhotoUri: String,
        listingFeeRef: String,
        privateSellerName: String,
        privateSellerPhone: String,
        privateSellerEmail: String,
        context: Context? = null,
    ) {
        val normalizedCategory = MarketCategoryCatalog.normalize(category)
        if (normalizedCategory == null) {
            _statusBanner.value = "Please select a category before posting."
            return
        }
        val cleanTitle = title.trim().take(100)
        val cleanCounty = county.trim().take(60)
        val cleanFeeRef = listingFeeRef.trim().uppercase().take(60)
        if (cleanTitle.length < 2 || priceKsh <= 0 || cleanCounty.isBlank()) {
            _statusBanner.value = "Add title, price, and county/town."
            return
        }
        val myExistingCount = uiState.value.marketListings.count { it.sellerId == currentUserId }
        val freeLimit = uiState.value.effectiveFreeListingLimit
        val isFreeSlot = isAdmin || myExistingCount < freeLimit
        val feeKsh = uiState.value.effectivePaidListingFeeKsh
        if (!isFreeSlot && feeKsh > 0 && cleanFeeRef.length < 5) {
            _statusBanner.value = "You've used your $freeLimit free listings. Enter M-Pesa fee ref (KSh $feeKsh)."
            return
        }

        val listingId = "m_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val cleanPrivPhone = privateSellerPhone.filter { it.isDigit() || it == '+' }.trim()
        val cleanPrivName = privateSellerName.trim().ifBlank { uiState.value.profile?.displayName.orEmpty() }
        val cleanPrivEmail = privateSellerEmail.trim().ifBlank { currentUserEmail.orEmpty() }
        val hasPrivate = cleanPrivPhone.isNotBlank() || cleanPrivEmail.isNotBlank()

        val listing = MarketListingEntity(
            id = listingId,
            sellerId = currentUserId,
            svDisplayLabel = "Farmer Submission",
            title = cleanTitle,
            category = normalizedCategory,
            priceKsh = priceKsh.coerceIn(1, 50000000),
            unit = unit.trim().ifBlank { MarketCategoryCatalog.byCode(normalizedCategory)?.defaultUnit ?: "each" }.take(30),
            county = cleanCounty,
            description = description.trim().take(500),
            localPhotoUri = localPhotoUri.take(500),
            status = "PENDING_VERIFICATION",
            isVerifiedBySv = false,
            isFreeQuotaSlot = isFreeSlot,
            listingFeeRef = if (isFreeSlot) "" else cleanFeeRef,
            viewCount = 0,
            sellerHasPrivateContact = hasPrivate,
            synced = false,
            createdAtMs = System.currentTimeMillis(),
        )
        val privateContact = if (hasPrivate) {
            MarketListingPrivateEntity(
                listingId = listingId,
                sellerId = currentUserId,
                sellerName = cleanPrivName.take(80),
                sellerPhone = cleanPrivPhone.take(24),
                sellerEmail = cleanPrivEmail.take(120),
                synced = false,
                updatedAtMs = System.currentTimeMillis(),
            )
        } else null

        viewModelScope.launch {
            val res = repository.saveBrokeredMarketListing(listing, privateContact, isNew = true, context = context)
            _statusBanner.value = res.fold(
                onSuccess = {
                    "Sent to Django (/admin/market/) for verification. Contact stays hidden from buyers."
                },
                onFailure = { err ->
                    "Saved locally — not yet sent to Django (${err.message ?: "check WhatsApp login/connection"}). Tap Retry in My Postings."
                },
            )
        }
    }

    fun retryUploadMarketListing(listing: MarketListingEntity, context: Context? = null) {
        viewModelScope.launch {
            val res = repository.saveBrokeredMarketListing(listing, privateContact = null, isNew = false, context = context)
            _statusBanner.value = res.fold(
                onSuccess = { "Uploaded to Django (/admin/market/) for verification!" },
                onFailure = { err -> "Upload failed: ${err.message ?: "check connection/login"}" },
            )
        }
    }

    fun recordListingView(listing: MarketListingEntity) {
        viewModelScope.launch {
            repository.incrementListingView(listing)
        }
    }

    fun submitMarketInquiry(
        context: Context,
        listing: MarketListingEntity,
        buyerName: String,
        buyerPhone: String,
        buyerLocation: String,
        quantity: Int,
        notes: String,
    ) {
        val cleanPhone = buyerPhone.filter { it.isDigit() || it == '+' }.trim()
        val cleanLoc = buyerLocation.trim().take(80)
        if (cleanPhone.filter(Char::isDigit).length < 9 || cleanLoc.isBlank()) {
            _statusBanner.value = "Enter your phone number and delivery location."
            return
        }
        val safeQty = quantity.coerceIn(1, 100000)
        val gross = (listing.priceKsh.toLong() * safeQty.toLong()).coerceAtMost(500_000_000L).toInt()
        val ratePct = uiState.value.effectiveCommissionPct.coerceIn(0, 50)
        val commissionKsh = ((gross.toLong() * ratePct.toLong()) / 100L).toInt()
        val sellerPayout = (gross - commissionKsh).coerceAtLeast(0)

        val inquiry = MarketInquiryEntity(
            id = "inq_${UUID.randomUUID().toString().replace("-", "").take(14)}",
            listingId = listing.id,
            listingTitle = listing.title,
            listingPriceKsh = listing.priceKsh,
            buyerId = currentUserId,
            buyerName = buyerName.trim().ifBlank { uiState.value.profile?.displayName ?: "Buyer" }.take(80),
            buyerPhone = cleanPhone.take(24),
            buyerLocation = cleanLoc,
            quantity = safeQty,
            grossTotalKsh = gross,
            commissionRatePct = ratePct,
            commissionKsh = commissionKsh,
            sellerPayoutKsh = sellerPayout,
            notes = notes.trim().take(500),
            status = "NEW",
            mpesaReceipt = "",
            synced = false,
            createdAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val res = repository.submitMarketInquiry(inquiry)
            if (isAdmin) {
                ReminderScheduler.sendImmediateAlert(
                    context = context.applicationContext,
                    title = "New Market Buyer Inquiry",
                    message = "${inquiry.buyerName} wants $safeQty x ${listing.title} (SV fee KSh $commissionKsh).",
                    channelId = HatchReminderReceiver.CHANNEL_INCUBATION,
                )
            }
            _statusBanner.value = if (res.isSuccess) {
                "Interest sent! VoltGo Admin will contact you to arrange payment & delivery."
            } else {
                "Saved offline. It will notify VoltGo Admin once connected."
            }
        }
    }

    fun toggleListingSold(listing: MarketListingEntity) {
        if (listing.sellerId != currentUserId && !isAdmin) return
        val next = listing.copy(status = if (listing.status == "SOLD") "ACTIVE" else "SOLD")
        viewModelScope.launch {
            repository.saveBrokeredMarketListing(next, privateContact = null, isNew = false)
            _statusBanner.value = if (next.status == "SOLD") "Marked as SOLD." else "Marked back as AVAILABLE."
        }
    }

    fun deleteMarketListing(listingId: String) {
        viewModelScope.launch {
            repository.deleteMarketListing(currentUserId, listingId)
            _statusBanner.value = "Listing deleted."
        }
    }

    // --- Admin Management Actions ---

    fun adminVerifyListing(listing: MarketListingEntity, approve: Boolean) {
        _statusBanner.value = "All listing verifications and approvals happen on the Django Admin server."
    }

    fun adminUpdateInquiryStatus(inquiry: MarketInquiryEntity, status: String, mpesaReceipt: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = repository.adminUpdateInquiryStatus(inquiry, status, mpesaReceipt)
            _statusBanner.value = if (res.isSuccess) {
                "Inquiry updated to $status."
            } else {
                "Failed to update inquiry."
            }
        }
    }

    fun adminSaveAppConfig(config: AppConfigEntity) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = repository.adminSaveAppConfig(config.copy(serverUpdatedAtMs = System.currentTimeMillis()))
            _statusBanner.value = if (res.isSuccess) {
                "Market & payment rules synced!"
            } else {
                "Saved locally — check connection to sync."
            }
        }
    }

    fun adminSaveCatalogItem(
        existingId: String?,
        category: ServiceCategory,
        name: String,
        swName: String,
        description: String,
        unitLabel: String,
        priceKsh: Int,
        stockQty: Int,
        isActive: Boolean,
        imageUrl: String = "",
    ) {
        if (!isAdmin) return
        if (name.isBlank()) {
            _statusBanner.value = "Enter item name."
            return
        }
        val isNew = existingId.isNullOrBlank()
        val id = existingId?.takeIf { it.isNotBlank() } ?: "cat_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val item = CatalogItemEntity(
            id = id,
            category = category.code,
            name = name.trim().take(100),
            swName = swName.trim().take(100),
            description = description.trim().take(500),
            unitLabel = unitLabel.trim().ifBlank { "unit" }.take(30),
            priceKsh = priceKsh.coerceAtLeast(0),
            stockQty = stockQty.coerceAtLeast(0),
            isActive = isActive,
            imageUrl = imageUrl.trim().take(500),
            synced = false,
            updatedAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val res = repository.adminSaveCatalogItem(item, isNew = isNew)
            _statusBanner.value = if (res.isSuccess) "Catalog item saved & synced." else "Saved locally."
        }
    }

    fun adminDeleteCatalogItem(itemId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.adminDeleteCatalogItem(itemId)
            _statusBanner.value = "Catalog item deleted."
        }
    }

    fun adminUploadKplcPdf(context: Context, pdfUri: Uri, sourceNote: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            _pdfUploadState.value = PdfUploadUiState(isUploading = true, lastResultMessage = "Uploading PDF to Django server...")
            val res = repository.adminUploadKplcPdfToDjango(context, pdfUri, sourceNote)
            res.fold(
                onSuccess = { response ->
                    _pdfUploadState.value = PdfUploadUiState(
                        isUploading = false,
                        lastResultMessage = "Processed ${response.filename}: ${response.parsedCount} notices, ${response.pushNotificationsSent} pushes, ${response.emailsSent} emails sent.",
                        lastParsedCount = response.parsedCount,
                        lastPushCount = response.pushNotificationsSent,
                        lastEmailCount = response.emailsSent,
                        isError = false,
                    )
                    _statusBanner.value = "KPLC PDF processed & users notified!"
                },
                onFailure = { err ->
                    _pdfUploadState.value = PdfUploadUiState(
                        isUploading = false,
                        lastResultMessage = err.message ?: "PDF upload failed. Check Django server URL.",
                        isError = true,
                    )
                },
            )
        }
    }

    fun adminCreateManualKplcNotice(
        region: String,
        county: String,
        area: String,
        disruptionDate: String,
        timeWindow: String,
        durationMinutes: Int,
        affectedLocations: String,
        adviceNote: String,
    ) {
        if (!isAdmin) return
        if (area.isBlank() || disruptionDate.isBlank()) {
            _statusBanner.value = "Enter affected area and disruption date."
            return
        }
        val notice = KplcNoticeEntity(
            id = "kplc_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            region = region.ifBlank { "Nairobi" },
            county = county.trim(),
            area = area.trim(),
            disruptionDate = disruptionDate.trim(),
            timeWindow = timeWindow.trim().ifBlank { "09:00 - 17:00" },
            durationMinutes = durationMinutes.coerceIn(0, 10080),
            affectedLocations = affectedLocations.trim(),
            adviceNote = adviceNote.trim().ifBlank { "Prepare backup battery & warm water 1 hour early." },
            sourcePdfName = "manual-admin",
            createdAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val res = repository.adminSaveKplcNotice(notice)
            _statusBanner.value = if (res.isSuccess) {
                "KPLC notice published to ${notice.region} farmers!"
            } else {
                "Failed to publish KPLC notice."
            }
        }
    }

    // --- General Sync & Testing ---

    fun syncNow() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.syncAllPending(currentUserId)
            _isSyncing.value = false
            _statusBanner.value = res.fold(
                onSuccess = { count ->
                    if (count > 0) "Synced $count pending record(s) to cloud." else "All offline data is up to date."
                },
                onFailure = { "Still offline — your records remain safely stored on-device." },
            )
        }
    }

    fun testOfflineReminder(context: Context) {
        ReminderScheduler.sendImmediateAlert(
            context = context.applicationContext,
            title = "Linda Mayai Incubator App Check",
            message = "Offline reminders and repeating alarms are working! Check egg turning & backup battery level.",
            channelId = HatchReminderReceiver.CHANNEL_INCUBATION,
        )
        _statusBanner.value = "Test offline alert sent."
    }

    private fun buildBackupAdvice(severity: String): String = when (severity) {
        "CRITICAL" -> "Switch to solar/inverter backup NOW. Wrap warm water bottles in towels and keep doors shut."
        "HIGH" -> "Charge backup batteries immediately and avoid opening incubator trays until power returns."
        "MEDIUM" -> "Prepare insulation blanket and confirm water levels in case the outage extends past 2 hours."
        else -> "Keep backup battery topped up above 80% for nighttime reliability."
    }

    private data class CommerceSlice(
        val orders: List<ServiceOrderEntity>,
        val listings: List<MarketListingEntity>,
        val inquiries: List<MarketInquiryEntity>,
        val config: AppConfigEntity?,
        val catalog: List<CatalogItemEntity>,
    )

    private data class MetaSlice(
        val notices: List<KplcNoticeEntity>,
        val privateContacts: List<MarketListingPrivateEntity>,
        val unsyncedCount: Int,
        val isSyncing: Boolean,
        val banner: String?,
    )
    private data class ServerSlice(
        val url: String,
        val status: String,
        val pdf: PdfUploadUiState,
        val shop: ShopSessionUiState,
    )
}
