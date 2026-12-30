package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Egg
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.OfflineFarmAuth
import com.example.auth.signOutUser
import com.example.data.BirdSchedules
import com.example.data.HatchPulseRepository
import com.example.data.ServiceCategory
import com.example.data.local.BatchEntity
import com.example.notifications.HatchReminderReceiver
import com.example.notifications.ReminderScheduler
import com.example.power.DevicePowerMonitor
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminHubScreen
import com.example.ui.screens.AiAdvisorScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BatchesScreen
import com.example.ui.screens.HatchHelpers
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntroVideoScreen
import com.example.ui.screens.LearnShareScreen
import com.example.ui.screens.MarketScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PowerScreen
import com.example.ui.screens.ServiceHubScreen
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.AppStrings
import com.example.ui.strings.LocalAppStrings
import com.example.ui.strings.stringsFor
import com.example.ui.theme.HatchPulseTheme
import com.example.ui.theme.SvNavy
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltOrange
import com.example.viewmodel.AiAdvisorViewModel
import com.example.viewmodel.HatchPulseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val UI_PREFS = "hatchpulse_ui_prefs"
private const val KEY_LANG = "app_language"
private const val KEY_INTRO_SEEN = "intro_seen_v1"

enum class AppTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home),
    BATCHES("batches", Icons.Rounded.Egg, Icons.Outlined.Egg),
    SERVICE("service", Icons.Rounded.Build, Icons.Outlined.Build),
    MARKET("market", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    ACCOUNT("account", Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle);

    fun label(s: AppStrings): String = when (this) {
        HOME -> s.navHome
        BATCHES -> s.navBatches
        SERVICE -> s.navService
        MARKET -> s.navMarket
        ACCOUNT -> s.navAccount
    }
}

private enum class SecondaryScreen {
    NONE,
    POWER,
    LEARN,
    ADMIN_HUB,
    AI_ADVISOR,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute before setContent, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        lifecycleScope.launch(Dispatchers.IO) {
            HatchReminderReceiver.ensureChannels(applicationContext)
        }
        setContent {
            HatchPulseTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE) }
    var currentLanguage by rememberSaveable {
        val saved = prefs.getString(KEY_LANG, AppLanguage.EN.code)
        mutableStateOf(if (saved == AppLanguage.SW.code) AppLanguage.SW else AppLanguage.EN)
    }
    val setLanguage: (AppLanguage) -> Unit = { lang ->
        currentLanguage = lang
        prefs.edit().putString(KEY_LANG, lang.code).apply()
    }
    val onToggleLanguage: () -> Unit = {
        setLanguage(if (currentLanguage == AppLanguage.EN) AppLanguage.SW else AppLanguage.EN)
    }

    var setupState by remember { mutableStateOf(OfflineFarmAuth.getSetup(context)) }
    var showIntroVideo by rememberSaveable { mutableStateOf(!prefs.getBoolean(KEY_INTRO_SEEN, false)) }
    var openAuthInLoginMode by rememberSaveable { mutableStateOf(false) }
    // Only open the full OnboardingScreen when explicitly requested from Account Settings.
    // New users start directly on AuthScreen (Phone + Set PIN + WhatsApp OTP in one flow).
    var showOnboarding by rememberSaveable { mutableStateOf(false) }
    var offlineUserId by rememberSaveable {
        val client = com.example.data.remote.DjangoApiClient(context)
        val saved = OfflineFarmAuth.getActiveSessionUserId(context)
        val valid = if (saved != null && saved.startsWith("wa_") && client.isSessionExpired()) null else saved
        mutableStateOf(valid)
    }
    var offlineUserName by rememberSaveable {
        mutableStateOf(setupState.displayName.ifBlank { "Farmer" })
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            auth.currentUser?.uid?.let { uid ->
                OfflineFarmAuth.linkSignedInUserId(context, uid)
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val client = com.example.data.remote.DjangoApiClient(context)
        if (client.isSessionExpired()) {
            client.clearAuthToken()
            if (offlineUserId?.startsWith("wa_") == true) {
                OfflineFarmAuth.clearActiveSession(context)
                offlineUserId = null
            }
        }
    }

    CompositionLocalProvider(LocalAppStrings provides stringsFor(currentLanguage)) {
        if (showIntroVideo) {
            IntroVideoScreen(
                onToggleLanguage = onToggleLanguage,
                onFinished = {
                    prefs.edit().putBoolean(KEY_INTRO_SEEN, true).apply()
                    openAuthInLoginMode = false
                    showIntroVideo = false
                },
                onExistingUserLogin = {
                    prefs.edit().putBoolean(KEY_INTRO_SEEN, true).apply()
                    openAuthInLoginMode = true
                    showIntroVideo = false
                },
            )
            return@CompositionLocalProvider
        }

        if (showOnboarding) {
            OnboardingScreen(
                currentLanguage = currentLanguage,
                initialSetup = setupState,
                onSetLanguage = setLanguage,
                onCompleteSetup = { name, farm, town, region, phone, invoice, pin, hour, minute ->
                    OfflineFarmAuth.saveOnboardingDetails(
                        context = context,
                        displayName = name,
                        farmName = farm,
                        town = town,
                        kplcRegion = region,
                        phone = phone,
                        invoiceNumber = invoice,
                        pin = pin,
                        waterHour = hour,
                        waterMinute = minute,
                    )
                    ReminderScheduler.scheduleDailyWaterReminder(
                        context = context.applicationContext,
                        enabled = true,
                        hour = hour,
                        minute = minute,
                        isSwahili = currentLanguage == AppLanguage.SW,
                    )
                    setupState = OfflineFarmAuth.getSetup(context)
                    showOnboarding = false
                },
            )
            return@CompositionLocalProvider
        }

        val firebaseUser = currentUser
        val activeOfflineId = offlineUserId
        when {
            firebaseUser != null -> {
                key("online_${firebaseUser.uid}") {
                    AuthenticatedShell(
                        currentUserId = firebaseUser.uid,
                        userEmail = firebaseUser.email.orEmpty(),
                        userDisplayName = firebaseUser.displayName.orEmpty()
                            .ifBlank { setupState.displayName.ifBlank { "Farmer" } },
                        isOfflineSession = false,
                        isSwahili = currentLanguage == AppLanguage.SW,
                        pendingSetupApply = setupState,
                        onToggleLanguage = onToggleLanguage,
                        onOpenSetupWizard = { showOnboarding = true },
                        onWatchIntro = { showIntroVideo = true },
                        onExitOffline = {},
                    )
                }
            }

            activeOfflineId != null -> {
                key("offline_$activeOfflineId") {
                    AuthenticatedShell(
                        currentUserId = activeOfflineId,
                        userEmail = "",
                        userDisplayName = offlineUserName,
                        isOfflineSession = true,
                        isSwahili = currentLanguage == AppLanguage.SW,
                        pendingSetupApply = setupState,
                        onToggleLanguage = onToggleLanguage,
                        onOpenSetupWizard = { showOnboarding = true },
                        onWatchIntro = { showIntroVideo = true },
                        onExitOffline = {
                            OfflineFarmAuth.clearActiveSession(context)
                            offlineUserId = null
                        },
                    )
                }
            }

            else -> {
                AuthScreen(
                    initialExistingUserLogin = openAuthInLoginMode,
                    onToggleLanguage = onToggleLanguage,
                    onWatchIntro = { showIntroVideo = true },
                    onOfflineUnlock = { uid, name ->
                        offlineUserId = uid
                        offlineUserName = name
                    },
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        offlineUserId = null
                    },
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    isOfflineSession: Boolean,
    isSwahili: Boolean,
    pendingSetupApply: com.example.auth.OfflineSetupData,
    onToggleLanguage: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    onWatchIntro: () -> Unit,
    onExitOffline: () -> Unit,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context.applicationContext) }

    val viewModel: HatchPulseViewModel = viewModel(
        key = "${currentUserId}_$isOfflineSession",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                HatchPulseViewModel(
                    repository = HatchPulseRepository(app),
                    currentUserId = currentUserId,
                    currentDisplayName = userDisplayName,
                    currentUserEmail = userEmail,
                    isOfflineSession = isOfflineSession,
                )
            }
        },
    )
    val aiViewModel: AiAdvisorViewModel = viewModel(key = "ai_${currentUserId}_$isOfflineSession")
    val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    var appliedSetupOnce by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pendingSetupApply.setupDone) {
        if (pendingSetupApply.setupDone && !appliedSetupOnce) {
            appliedSetupOnce = true
            viewModel.applyOnboardingProfile(
                displayName = pendingSetupApply.displayName.ifBlank { userDisplayName },
                farmName = pendingSetupApply.farmName,
                town = pendingSetupApply.town,
                kplcRegion = pendingSetupApply.kplcRegion,
                phone = pendingSetupApply.phone,
                invoiceNumber = pendingSetupApply.invoiceNumber,
                waterHour = pendingSetupApply.waterHour,
                waterMinute = pendingSetupApply.waterMinute,
            )
        }
    }

    val powerMonitor = remember(context) { DevicePowerMonitor(context.applicationContext) }
    DisposableEffect(powerMonitor) {
        powerMonitor.start()
        onDispose { powerMonitor.stop() }
    }
    val powerState by powerMonitor.state.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var notificationRequested by rememberSaveable { mutableStateOf(false) }
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        if (!notificationRequested && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                withFrameNanos { }
                delay(650L)
                notificationRequested = true
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var secondaryScreen by rememberSaveable { mutableStateOf(SecondaryScreen.NONE) }
    var serviceSubTab by rememberSaveable { mutableIntStateOf(0) }
    var orderCategoryFilter by remember { mutableStateOf<ServiceCategory?>(null) }
    var learnSubTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedBatchId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateBatchSheet by rememberSaveable { mutableStateOf(false) }
    var aiInitialPrompt by rememberSaveable { mutableStateOf("") }
    val selectedBatch: BatchEntity? = uiState.batches.firstOrNull { it.id == selectedBatchId }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val openRepairHub: () -> Unit = {
        secondaryScreen = SecondaryScreen.NONE
        serviceSubTab = 0
        currentTab = AppTab.SERVICE
    }
    val openOrderCategoryHub: (ServiceCategory) -> Unit = { cat ->
        secondaryScreen = SecondaryScreen.NONE
        orderCategoryFilter = cat
        serviceSubTab = 1
        currentTab = AppTab.SERVICE
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && secondaryScreen == SecondaryScreen.NONE) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tab.label(s)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    secondaryScreen = SecondaryScreen.NONE
                                    if (tab != AppTab.BATCHES) selectedBatchId = null
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (tab == AppTab.SERVICE) SvNavy else MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = if (tab == AppTab.SERVICE) SvVoltOrange else MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && secondaryScreen == SecondaryScreen.NONE) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tab.label(s)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    secondaryScreen = SecondaryScreen.NONE
                                    if (tab != AppTab.BATCHES) selectedBatchId = null
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = if (tab == AppTab.SERVICE) SvNavy else MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = if (tab == AppTab.SERVICE) SvVoltOrange else MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (secondaryScreen) {
                        SecondaryScreen.POWER -> {
                            BackHandler { secondaryScreen = SecondaryScreen.NONE }
                            val remoteRegions by viewModel.remoteKplcRegions.collectAsStateWithLifecycle()
                            val isRefreshingPower by viewModel.isRefreshingPower.collectAsStateWithLifecycle()
                            Column(modifier = Modifier.fillMaxSize()) {
                                SecondaryTopBar(
                                    title = s.powerTitle,
                                    onBack = { secondaryScreen = SecondaryScreen.NONE },
                                )
                                PowerScreen(
                                    powerState = powerState,
                                    powerLogs = uiState.powerLogs,
                                    kplcNotices = uiState.kplcNotices,
                                    selectedRegionName = uiState.profile?.kplcRegion.orEmpty(),
                                    defaultCounty = uiState.profile?.county.orEmpty(),
                                    onSelectKplcRegion = { region -> viewModel.updateKplcRegion(region) },
                                    onRefreshSensor = { powerMonitor.refresh() },
                                    onLogDeviceSnapshot = { viewModel.logDevicePowerSnapshot(context, powerState) },
                                    onLogScheduledKplcCut = { region, town, duration, window, backup ->
                                        viewModel.logScheduledKplcCut(context, region, town, duration, window, backup)
                                    },
                                    onToggleResolved = { log -> viewModel.togglePowerLogResolved(log) },
                                    remoteKplcRegions = remoteRegions,
                                    isRefreshing = isRefreshingPower,
                                    onRefreshOutages = { region -> viewModel.refreshOutages(region) },
                                )
                            }
                        }

                        SecondaryScreen.LEARN -> {
                            BackHandler { secondaryScreen = SecondaryScreen.NONE }
                            val newsItems by viewModel.newsItems.collectAsStateWithLifecycle()
                            val isRefreshingNews by viewModel.isRefreshingNews.collectAsStateWithLifecycle()
                            Column(modifier = Modifier.fillMaxSize()) {
                                SecondaryTopBar(
                                    title = s.learnTitle,
                                    onBack = { secondaryScreen = SecondaryScreen.NONE },
                                )
                                LearnShareScreen(
                                    selectedTab = learnSubTab,
                                    onSelectTab = { learnSubTab = it },
                                    stories = uiState.stories,
                                    onCreateStory = { title, caption, type, species, rate, uri, consent ->
                                        viewModel.createMarketingStory(title, caption, type, species, rate, uri, consent)
                                    },
                                    onDeleteStory = { id -> viewModel.deleteMarketingStory(id) },
                                    newsItems = newsItems,
                                    isRefreshingNews = isRefreshingNews,
                                    onRefreshNews = { viewModel.refreshNews() },
                                )
                            }
                        }

                        SecondaryScreen.ADMIN_HUB -> {
                            BackHandler { secondaryScreen = SecondaryScreen.NONE }
                            Column(modifier = Modifier.fillMaxSize()) {
                                SecondaryTopBar(
                                    title = "Admin Hub",
                                    onBack = { secondaryScreen = SecondaryScreen.NONE },
                                )
                                val wiringChecks by viewModel.wiringChecks.collectAsStateWithLifecycle()
                                val isRunningWiringTest by viewModel.isRunningWiringTest.collectAsStateWithLifecycle()
                                AdminHubScreen(
                                    uiState = uiState,
                                    onVerifyListing = { listing, approve -> viewModel.adminVerifyListing(listing, approve) },
                                    onDeleteListing = { id -> viewModel.deleteMarketListing(id) },
                                    onUpdateInquiry = { inq, status, receipt -> viewModel.adminUpdateInquiryStatus(inq, status, receipt) },
                                    onSaveCatalogItem = { id, cat, name, swName, desc, unit, price, stock, active ->
                                        viewModel.adminSaveCatalogItem(id, cat, name, swName, desc, unit, price, stock, active)
                                    },
                                    onDeleteCatalogItem = { id -> viewModel.adminDeleteCatalogItem(id) },
                                    onSaveAppConfig = { cfg -> viewModel.adminSaveAppConfig(cfg) },
                                    onSaveDjangoUrl = { url -> viewModel.saveDjangoBaseUrl(url) },
                                    onSyncDjango = { viewModel.syncWithDjangoServer(context) },
                                    onUploadKplcPdf = { uri, note -> viewModel.adminUploadKplcPdf(context, uri, note) },
                                    onCreateManualKplcNotice = { reg, county, area, date, window, dur, affected, advice ->
                                        viewModel.adminCreateManualKplcNotice(reg, county, area, date, window, dur, affected, advice)
                                    },
                                    wiringChecks = wiringChecks,
                                    isRunningWiringTest = isRunningWiringTest,
                                    onRunWiringTest = { url -> viewModel.runWiringDiagnostics(url) },
                                )
                            }
                        }

                        SecondaryScreen.AI_ADVISOR -> {
                            BackHandler { secondaryScreen = SecondaryScreen.NONE }
                            val activeBatches = remember(uiState.batches) {
                                uiState.batches.filter {
                                    it.currentStatus == "INCUBATING" || it.currentStatus == "LOCKDOWN"
                                }
                            }
                            Column(modifier = Modifier.fillMaxSize()) {
                                SecondaryTopBar(
                                    title = if (isSwahili) "Msaidizi wa AI" else "AI Hatch Advisor",
                                    onBack = { secondaryScreen = SecondaryScreen.NONE },
                                )
                                AiAdvisorScreen(
                                    uiState = aiUiState,
                                    initialPrompt = aiInitialPrompt,
                                    activeBatchCount = activeBatches.size,
                                    catalogCount = uiState.catalogItems.size,
                                    onSendMessage = { msg ->
                                        aiInitialPrompt = ""
                                        aiViewModel.sendMessage(
                                            userText = msg,
                                            activeBatches = activeBatches,
                                            catalogItems = uiState.catalogItems,
                                            kplcNotices = uiState.kplcNotices,
                                            region = uiState.profile?.kplcRegion ?: "Nairobi",
                                            isSwahili = isSwahili,
                                        )
                                    },
                                    onClearChat = { aiViewModel.clearChat() },
                                    onOpenOrderCategory = openOrderCategoryHub,
                                    onOpenRepair = openRepairHub,
                                )
                            }
                        }

                        SecondaryScreen.NONE -> when (currentTab) {
                            AppTab.HOME -> HomeScreen(
                                uiState = uiState,
                                displayName = userDisplayName,
                                isOfflineSession = isOfflineSession,
                                onToggleLanguage = onToggleLanguage,
                                onConfirmMilestone = { batch, day, title ->
                                    viewModel.confirmImportantMilestone(context, batch, day, title)
                                },
                                onOpenNewBatch = {
                                    currentTab = AppTab.BATCHES
                                    showCreateBatchSheet = true
                                },
                                onOpenBatchDetail = { batch ->
                                    selectedBatchId = batch.id
                                    currentTab = AppTab.BATCHES
                                },
                                onOpenAllBatches = {
                                    selectedBatchId = null
                                    currentTab = AppTab.BATCHES
                                },
                                onOpenRepair = openRepairHub,
                                onOpenAiAdvisor = {
                                    aiInitialPrompt = ""
                                    secondaryScreen = SecondaryScreen.AI_ADVISOR
                                },
                                onOpenOrderCategory = openOrderCategoryHub,
                                onNavigatePower = { secondaryScreen = SecondaryScreen.POWER },
                                onNavigateMarket = { currentTab = AppTab.MARKET },
                                onNavigateLearn = { subTab ->
                                    learnSubTab = subTab
                                    secondaryScreen = SecondaryScreen.LEARN
                                },
                                onSyncNow = { viewModel.syncNow() },
                            )

                            AppTab.BATCHES -> BatchesScreen(
                                batches = uiState.batches,
                                focusedBatchId = uiState.profile?.focusedBatchId.orEmpty(),
                                selectedBatch = selectedBatch,
                                showCreateSheet = showCreateBatchSheet,
                                onShowCreateSheet = { showCreateBatchSheet = it },
                                onSelectBatch = { selectedBatchId = it?.id },
                                onFocusBatch = { id -> viewModel.setFocusedBatch(id) },
                                onConfirmLockdown = { batch -> viewModel.confirmLockdownFlat(context, batch) },
                                onCreateBatch = { name, speciesId, eggs, machine, daysAgo, notes, reminders ->
                                    viewModel.createBatch(context, name, speciesId, eggs, machine, daysAgo, notes, reminders)
                                },
                                onToggleMilestone = { batch, day -> viewModel.toggleMilestoneDone(batch, day) },
                                onUpdateHatchStatus = { batch, status, count, notes ->
                                    viewModel.updateBatchHatchStatus(batch, status, count, notes)
                                },
                                onUpdateBatchParameters = { batch, name, eggs, machine, notes, reminders ->
                                    viewModel.updateBatchParameters(context, batch, name, eggs, machine, notes, reminders)
                                },
                                onUpdateBatchNotes = { batch, notes ->
                                    viewModel.updateBatchNotes(batch, notes)
                                },
                                onConfirmMilestone = { batch, day, title ->
                                    viewModel.confirmImportantMilestone(context, batch, day, title)
                                },
                                onAskAiForBatch = { batch ->
                                    val day = HatchHelpers.currentDayNumber(batch)
                                    val sched = BirdSchedules.byId(batch.speciesId)
                                    aiInitialPrompt = if (isSwahili) {
                                        "Naomba ushauri kwa kundi langu ${batch.batchName} (${sched.shortName}, Siku $day/${batch.totalDays}). Ni mipangilio na vipuri gani vinafaa?"
                                    } else {
                                        "Give me advice for my ${batch.batchName} batch (${sched.shortName}, Day $day/${batch.totalDays}). What settings, checks, or spare parts do you recommend?"
                                    }
                                    secondaryScreen = SecondaryScreen.AI_ADVISOR
                                },
                                onDeleteBatch = { id -> viewModel.deleteBatch(id) },
                            )

                            AppTab.SERVICE -> {
                                val activeReceiptText by viewModel.activeReceiptText.collectAsStateWithLifecycle()
                                val wiringChecks by viewModel.wiringChecks.collectAsStateWithLifecycle()
                                val isRunningWiringTest by viewModel.isRunningWiringTest.collectAsStateWithLifecycle()
                                val isRefreshingProducts by viewModel.isRefreshingProducts.collectAsStateWithLifecycle()
                                val isRefreshingOrders by viewModel.isRefreshingOrders.collectAsStateWithLifecycle()
                                ServiceHubScreen(
                                    selectedSubTab = serviceSubTab,
                                    onSelectSubTab = { serviceSubTab = it },
                                    selectedOrderCategory = orderCategoryFilter,
                                    onSelectOrderCategory = { orderCategoryFilter = it },
                                    catalogItems = uiState.catalogItems,
                                    shopSession = uiState.shopSession,
                                    activeReceiptText = activeReceiptText,
                                    onDismissReceipt = { viewModel.dismissReceiptDialog() },
                                    onRequestWhatsappOtp = { phone -> viewModel.requestWhatsappOtp(phone) },
                                    onVerifyWhatsappOtp = { phone, code, name, county ->
                                        viewModel.verifyWhatsappOtp(
                                            phone = phone,
                                            code = code,
                                            displayName = name,
                                            county = county,
                                            farmName = uiState.profile?.farmName.orEmpty(),
                                            context = context,
                                        )
                                    },
                                    onResetWhatsappOtp = { viewModel.resetWhatsappOtpStep() },
                                    onDisconnectShop = { viewModel.disconnectDjangoShop() },
                                    onSyncCatalogFromServer = { viewModel.refreshDjangoShopProducts() },
                                    onRefreshOrders = { viewModel.refreshDjangoShopOrders() },
                                    onFetchReceipt = { order -> viewModel.fetchOrderReceipt(order) },
                                    isRefreshingProducts = isRefreshingProducts,
                                    isRefreshingOrders = isRefreshingOrders,
                                    defaultInvoice = uiState.profile?.machineSerial.orEmpty(),
                                    defaultPhone = uiState.profile?.smsPhone.orEmpty(),
                                    defaultLocation = uiState.profile?.county.orEmpty(),
                                    repairs = uiState.repairs,
                                    orders = uiState.serviceOrders,
                                    onSubmitRepair = { invoice, issue, desc, mediaType, uri ->
                                        viewModel.submitRepairRequest(invoice, issue, desc, mediaType, uri)
                                    },
                                    onDeleteRepair = { id -> viewModel.deleteRepairRequest(id) },
                                    onPlaceOrder = { type, item, qty, unitPrice, phone, loc, invoice, notes, productId, isCustom, customDesc, model, machinePhoto, oldPartPhoto, isTradeIn, tradeBrand, tradeCap, tradeCond, tradeVal ->
                                        viewModel.placeServiceOrder(
                                            context = context,
                                            orderType = type,
                                            itemName = item,
                                            quantity = qty,
                                            unitPriceKsh = unitPrice,
                                            phone = phone,
                                            location = loc,
                                            invoiceNumber = invoice,
                                            notes = notes,
                                            productId = productId,
                                            isCustomPart = isCustom,
                                            customPartDescription = customDesc,
                                            machineModel = model,
                                            machinePhotoUri = machinePhoto,
                                            oldPartPhotoUri = oldPartPhoto,
                                            isTradeIn = isTradeIn,
                                            tradeInBrandModel = tradeBrand,
                                            tradeInCapacityEggs = tradeCap,
                                            tradeInCondition = tradeCond,
                                            tradeInExpectedValueKsh = tradeVal,
                                        )
                                    },
                                    onDeleteOrder = { id -> viewModel.deleteServiceOrder(id) },
                                    onRetryOrder = { order -> viewModel.retryUploadServiceOrder(order, context) },
                                    wiringChecks = wiringChecks,
                                    isRunningWiringTest = isRunningWiringTest,
                                    onRunWiringTest = { url -> viewModel.runWiringDiagnostics(url) },
                                )
                            }

                            AppTab.MARKET -> {
                                val isRefreshingMarket by viewModel.isRefreshingMarket.collectAsStateWithLifecycle()
                                val isRefreshingProducts by viewModel.isRefreshingProducts.collectAsStateWithLifecycle()
                                val isRefreshingOrders by viewModel.isRefreshingOrders.collectAsStateWithLifecycle()
                                val activeReceiptText by viewModel.activeReceiptText.collectAsStateWithLifecycle()
                                MarketScreen(
                                    currentUserId = currentUserId,
                                    isAdmin = uiState.isAdmin,
                                    appConfig = uiState.appConfig,
                                    defaultName = uiState.profile?.displayName.orEmpty().ifBlank { userDisplayName },
                                    defaultCounty = uiState.profile?.county.orEmpty(),
                                    defaultPhone = uiState.profile?.smsPhone.orEmpty(),
                                    defaultEmail = userEmail,
                                    listings = uiState.marketListings,
                                    myInquiries = uiState.marketInquiries.filter { it.buyerId == currentUserId },
                                    myOrders = uiState.serviceOrders,
                                    activeReceiptText = activeReceiptText,
                                    onDismissReceipt = { viewModel.dismissReceiptDialog() },
                                    onCreateListing = { title, cat, price, unit, county, desc, photoUri, feeRef, privName, privPhone, privEmail ->
                                        viewModel.createBrokeredMarketListing(
                                            title, cat, price, unit, county, desc, photoUri, feeRef, privName, privPhone, privEmail, context
                                        )
                                    },
                                    onRetryUploadListing = { listing ->
                                        viewModel.retryUploadMarketListing(listing, context)
                                    },
                                    onRecordView = { listing -> viewModel.recordListingView(listing) },
                                    onSubmitInquiry = { listing, name, phone, loc, qty, notes ->
                                        viewModel.submitMarketInquiry(context, listing, name, phone, loc, qty, notes)
                                    },
                                    onToggleSold = { listing -> viewModel.toggleListingSold(listing) },
                                    onDeleteListing = { id -> viewModel.deleteMarketListing(id) },
                                    webProducts = uiState.catalogItems,
                                    isRefreshing = isRefreshingMarket || isRefreshingProducts || isRefreshingOrders,
                                    onSyncWebProducts = {
                                        viewModel.refreshDjangoShopProducts()
                                        viewModel.refreshMarketListings(context)
                                    },
                                    onRefreshMarket = { viewModel.refreshMarketListings(context) },
                                    onRefreshOrders = { viewModel.refreshDjangoShopOrders() },
                                    onPlaceShopOrder = { item, qty, phone, loc, notes ->
                                        viewModel.placeServiceOrder(
                                            context = context,
                                            orderType = item.category,
                                            itemName = item.name,
                                            quantity = qty,
                                            unitPriceKsh = item.priceKsh,
                                            phone = phone,
                                            location = loc,
                                            invoiceNumber = uiState.profile?.machineSerial.orEmpty(),
                                            notes = notes,
                                            productId = item.id,
                                        )
                                    },
                                    onFetchReceipt = { order -> viewModel.fetchOrderReceipt(order) },
                                    onDeleteOrder = { id -> viewModel.deleteServiceOrder(id) },
                                    onRetryOrder = { order -> viewModel.retryUploadServiceOrder(order, context) },
                                )
                            }

                            AppTab.ACCOUNT -> {
                                val wiringChecks by viewModel.wiringChecks.collectAsStateWithLifecycle()
                                val isRunningWiringTest by viewModel.isRunningWiringTest.collectAsStateWithLifecycle()
                                AccountScreen(
                                    uiState = uiState,
                                    userEmail = userEmail,
                                    fallbackName = userDisplayName,
                                    isOfflineSession = isOfflineSession,
                                    onToggleLanguage = onToggleLanguage,
                                    onOpenSetupWizard = onOpenSetupWizard,
                                    onActivateOwner = { farm, county, whatsapp, invoice ->
                                        viewModel.activatePurchasedAccount(farm, county, whatsapp, invoice)
                                    },
                                    onSelectMonthlyPlan = { farm, county, phone ->
                                        viewModel.selectMonthlyPlan(farm, county, phone)
                                    },
                                    onSaveWaterAlarm = { enabled, hour, minute ->
                                        viewModel.saveWaterReminderSettings(context, enabled, hour, minute, isSwahili)
                                    },
                                    onUpdateFarmDetails = { name, farm, county, phone ->
                                        viewModel.updateFarmDetails(name, farm, county, phone)
                                    },
                                    onOpenRepair = openRepairHub,
                                    onOpenAiAdvisor = {
                                        aiInitialPrompt = ""
                                        secondaryScreen = SecondaryScreen.AI_ADVISOR
                                    },
                                    onWatchIntro = onWatchIntro,
                                    onOpenAdminHub = { secondaryScreen = SecondaryScreen.ADMIN_HUB },
                                    onNavigatePower = { secondaryScreen = SecondaryScreen.POWER },
                                    onNavigateLearn = { secondaryScreen = SecondaryScreen.LEARN },
                                    onSyncNow = { viewModel.syncNow() },
                                    onTestReminder = { viewModel.testOfflineReminder(context) },
                                    onSignOut = {
                                        if (isOfflineSession) {
                                            onExitOffline()
                                        } else {
                                            signOutUser(credentialManager, scope)
                                        }
                                    },
                                    wiringChecks = wiringChecks,
                                    isRunningWiringTest = isRunningWiringTest,
                                    onSaveTempBaseUrl = { url -> viewModel.saveDjangoBaseUrl(url) },
                                    onResetBaseUrl = { viewModel.resetDjangoBaseUrl() },
                                    onRunWiringTest = { url -> viewModel.runWiringDiagnostics(url) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryTopBar(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SvTheme.colors.headerBg)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("secondary_back_button")) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = Color.White,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
        )
    }
}
