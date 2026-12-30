package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ServiceCatalogItem
import com.example.data.ServiceCategory
import com.example.data.WiringCheckResult
import com.example.data.local.CatalogItemEntity
import com.example.data.local.RepairRequestEntity
import com.example.data.local.ServiceOrderEntity
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvNavy
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltOrange
import com.example.util.CameraCaptureHelper
import com.example.viewmodel.ShopSessionUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceHubScreen(
    selectedSubTab: Int, // 0 = Repair, 1 = Order, 2 = Requests/Orders
    onSelectSubTab: (Int) -> Unit,
    selectedOrderCategory: ServiceCategory?, // null = All
    onSelectOrderCategory: (ServiceCategory?) -> Unit,
    catalogItems: List<CatalogItemEntity>,
    shopSession: ShopSessionUiState,
    activeReceiptText: String?,
    onDismissReceipt: () -> Unit,
    onRequestWhatsappOtp: (phone: String) -> Unit,
    onVerifyWhatsappOtp: (phone: String, code: String, displayName: String, county: String) -> Unit,
    onResetWhatsappOtp: () -> Unit,
    onDisconnectShop: () -> Unit,
    onSyncCatalogFromServer: () -> Unit,
    onRefreshOrders: () -> Unit,
    onFetchReceipt: (ServiceOrderEntity) -> Unit,
    isRefreshingProducts: Boolean = false,
    isRefreshingOrders: Boolean = false,
    defaultInvoice: String,
    defaultPhone: String,
    defaultLocation: String,
    repairs: List<RepairRequestEntity>,
    orders: List<ServiceOrderEntity>,
    onSubmitRepair: (invoice: String, issue: String, description: String, mediaType: String, localUri: String) -> Unit,
    onDeleteRepair: (String) -> Unit,
    onPlaceOrder: (
        orderType: String,
        itemName: String,
        quantity: Int,
        unitPriceKsh: Int,
        phone: String,
        location: String,
        invoiceNumber: String,
        notes: String,
        productId: String,
        isCustomPart: Boolean,
        customPartDescription: String,
        machineModel: String,
        machinePhotoUri: String,
        oldPartPhotoUri: String,
        isTradeIn: Boolean,
        tradeInBrandModel: String,
        tradeInCapacityEggs: Int,
        tradeInCondition: String,
        tradeInExpectedValueKsh: Int,
    ) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onRetryOrder: (ServiceOrderEntity) -> Unit = {},
    wiringChecks: List<WiringCheckResult> = emptyList(),
    isRunningWiringTest: Boolean = false,
    onRunWiringTest: (String) -> Unit = {},
) {
    val s = LocalAppStrings.current
    val isSw = s.lang == AppLanguage.SW
    val context = LocalContext.current
    var activeOrderItem by remember { mutableStateOf<ServiceCatalogItem?>(null) }
    var showCustomPartSheet by remember { mutableStateOf(false) }
    var showTradeInSheet by remember { mutableStateOf(false) }
    var showShopConnectSheet by remember { mutableStateOf(false) }

    val domainCatalog = remember(catalogItems) {
        catalogItems.filter { it.isActive }.map { entity ->
            ServiceCatalogItem(
                id = entity.id,
                category = ServiceCategory.fromCode(entity.category),
                name = entity.name,
                swName = entity.swName.ifBlank { entity.name },
                description = entity.description,
                unitLabel = entity.unitLabel.ifBlank { "unit" },
                priceKsh = entity.priceKsh,
                stockQty = entity.stockQty,
                isActive = entity.isActive,
                imageUrl = entity.imageUrl,
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SvTheme.colors.headerBg)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text(
                    text = s.serviceTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Text(
                    text = s.serviceSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                )
                Spacer(Modifier.height(12.dp))
                PrimaryTabRow(
                    selectedTabIndex = selectedSubTab.coerceIn(0, 2),
                    containerColor = Color.White.copy(alpha = 0.1f),
                    contentColor = Color.White,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)),
                ) {
                    Tab(
                        selected = selectedSubTab == 0,
                        onClick = { onSelectSubTab(0) },
                        text = {
                            Text(
                                s.tabRepair,
                                color = if (selectedSubTab == 0) SvVoltOrange else Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        modifier = Modifier.testTag("service_tab_repair"),
                    )
                    Tab(
                        selected = selectedSubTab == 1,
                        onClick = { onSelectSubTab(1) },
                        text = {
                            Text(
                                s.tabOrder,
                                color = if (selectedSubTab == 1) SvVoltOrange else Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        modifier = Modifier.testTag("service_tab_order"),
                    )
                    Tab(
                        selected = selectedSubTab == 2,
                        onClick = { onSelectSubTab(2) },
                        text = {
                            val totalCount = repairs.size + orders.size
                            Text(
                                if (totalCount > 0) "${s.tabRequests} ($totalCount)" else s.tabRequests,
                                color = if (selectedSubTab == 2) SvVoltOrange else Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        modifier = Modifier.testTag("service_tab_history"),
                    )
                }
            }
        }

        when (selectedSubTab) {
            0 -> RepairRequestTabContent(
                defaultInvoice = defaultInvoice,
                onSubmitRepair = { invoice, issue, desc, mediaType, uri ->
                    onSubmitRepair(invoice, issue, desc, mediaType, uri)
                    onSelectSubTab(2)
                },
            )

            1 -> {
                LaunchedEffect(Unit) { onSyncCatalogFromServer() }
                OrderCatalogTabContent(
                    itemsAll = domainCatalog,
                    selectedCategory = selectedOrderCategory,
                    onSelectCategory = onSelectOrderCategory,
                    shopSession = shopSession,
                    isRefreshing = isRefreshingProducts,
                    onOpenShopConnect = { showShopConnectSheet = true },
                    onSyncFromServer = onSyncCatalogFromServer,
                    onOpenCustomPart = { showCustomPartSheet = true },
                    onOpenTradeIn = { showTradeInSheet = true },
                    onPickItem = { activeOrderItem = it },
                    isSw = isSw,
                )
            }

            else -> {
                LaunchedEffect(shopSession.isConnected) {
                    if (shopSession.isConnected) onRefreshOrders()
                }
                ServiceHistoryTabContent(
                    repairs = repairs,
                    orders = orders,
                    shopConnected = shopSession.isConnected,
                    isRefreshing = isRefreshingOrders,
                    whatsappPhone = defaultPhone,
                    onRefreshOrders = onRefreshOrders,
                    onOpenShopConnect = { showShopConnectSheet = true },
                    onFetchReceipt = onFetchReceipt,
                onDeleteRepair = onDeleteRepair,
                onDeleteOrder = onDeleteOrder,
                onRetryOrder = onRetryOrder,
                onStartRepair = { onSelectSubTab(0) },
                onStartOrder = { onSelectSubTab(1) },
                onShareText = { subject, body, uri, mediaType ->
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        val parsed = if (uri.isNotBlank()) runCatching { Uri.parse(uri) }.getOrNull() else null
                        if (parsed != null && mediaType != "NONE") {
                            type = if (mediaType == "VIDEO") "video/*" else "image/*"
                            putExtra(Intent.EXTRA_STREAM, parsed)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        } else {
                            type = "text/plain"
                        }
                        putExtra(Intent.EXTRA_SUBJECT, subject)
                        putExtra(Intent.EXTRA_TEXT, body)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, s.sendWhatsAppSupport))
                    }
                },
                )
            }
        }
    }

    activeOrderItem?.let { item ->
        PlaceOrderSheet(
            item = item,
            defaultPhone = defaultPhone,
            defaultLocation = defaultLocation,
            defaultInvoice = defaultInvoice,
            isSw = isSw,
            onDismiss = { activeOrderItem = null },
            onSubmit = { qty, phone, location, invoice, machineModel, machinePhoto, oldPartPhoto, notes ->
                onPlaceOrder(
                    item.category.code,
                    item.name,
                    qty,
                    item.priceKsh,
                    phone,
                    location,
                    invoice,
                    notes,
                    item.id,
                    false,
                    "",
                    machineModel,
                    machinePhoto,
                    oldPartPhoto,
                    false,
                    "",
                    0,
                    "",
                    0,
                )
                activeOrderItem = null
                onSelectSubTab(2)
            },
        )
    }

    if (showCustomPartSheet) {
        CustomPartRequestSheet(
            defaultPhone = defaultPhone,
            defaultLocation = defaultLocation,
            defaultInvoice = defaultInvoice,
            isSw = isSw,
            onDismiss = { showCustomPartSheet = false },
            onSubmit = { partName, desc, qty, model, invoice, machinePhoto, oldPartPhoto, phone, loc ->
                onPlaceOrder(
                    ServiceCategory.SPARE_PART.code,
                    partName,
                    qty,
                    0,
                    phone,
                    loc,
                    invoice,
                    desc,
                    "",
                    true,
                    desc,
                    model,
                    machinePhoto,
                    oldPartPhoto,
                    false,
                    "",
                    0,
                    "",
                    0,
                )
                showCustomPartSheet = false
                onSelectSubTab(2)
            },
        )
    }

    if (showTradeInSheet) {
        TradeInUpgradeSheet(
            defaultPhone = defaultPhone,
            defaultLocation = defaultLocation,
            defaultInvoice = defaultInvoice,
            isSw = isSw,
            onDismiss = { showTradeInSheet = false },
            onSubmit = { brandModel, capacityEggs, condition, expectedKsh, notes, machinePhoto, invoice, phone, loc ->
                onPlaceOrder(
                    ServiceCategory.INCUBATOR.code,
                    "Trade-In: $brandModel ($capacityEggs eggs)",
                    1,
                    expectedKsh,
                    phone,
                    loc,
                    invoice,
                    notes,
                    "",
                    false,
                    "",
                    brandModel,
                    machinePhoto,
                    "",
                    true,
                    brandModel,
                    capacityEggs,
                    condition,
                    expectedKsh,
                )
                showTradeInSheet = false
                onSelectSubTab(2)
            },
        )
    }

    if (showShopConnectSheet) {
        ShopConnectionSheet(
            session = shopSession,
            defaultPhone = defaultPhone,
            defaultInvoice = defaultInvoice,
            isSw = isSw,
            onDismiss = { showShopConnectSheet = false },
            onRequestOtp = onRequestWhatsappOtp,
            onVerifyOtp = onVerifyWhatsappOtp,
            onResetOtp = onResetWhatsappOtp,
            onDisconnect = onDisconnectShop,
            onRefreshProducts = onSyncCatalogFromServer,
            onRefreshOrders = onRefreshOrders,
            wiringChecks = wiringChecks,
            isRunningWiringTest = isRunningWiringTest,
            onRunWiringTest = onRunWiringTest,
        )
    }

    activeReceiptText?.let { receipt ->
        AlertDialog(
            onDismissRequest = onDismissReceipt,
            icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = SvTheme.colors.positive) },
            title = { Text(if (isSw) "Risiti ya Malipo" else "Payment Receipt") },
            text = { Text(receipt, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(onClick = onDismissReceipt, colors = FarmButtons.primary()) {
                    Text(if (isSw) "Sawa" else "Close")
                }
            },
        )
    }
}

@Composable
private fun RepairRequestTabContent(
    defaultInvoice: String,
    onSubmitRepair: (invoice: String, issue: String, description: String, mediaType: String, localUri: String) -> Unit,
) {
    val s = LocalAppStrings.current
    val isSw = s.lang == AppLanguage.SW
    val context = LocalContext.current

    val issueOptions = remember(s.lang) {
        if (isSw) {
            listOf("Joto / Heater", "Unyevu / Maji", "Motor ya kugeuza", "Feni (Fan)", "Kioo / Controller", "Umeme / Chaja", "Nyingine")
        } else {
            listOf("Heater / Temp", "Humidity / Water", "Egg Turner Motor", "Fan", "Display / Controller", "Power / Charger", "Other")
        }
    }

    var invoiceInput by remember(defaultInvoice) { mutableStateOf(defaultInvoice) }
    var selectedIssue by remember(issueOptions) { mutableStateOf(issueOptions.first()) }
    var descriptionInput by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedMediaType by remember { mutableStateOf("NONE") }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            val mime = context.contentResolver.getType(uri).orEmpty()
            pickedMediaType = if (mime.startsWith("video/")) "VIDEO" else "PHOTO"
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success && pendingPhotoUri != null) {
            pickedUri = pendingPhotoUri
            pickedMediaType = "PHOTO"
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo(),
    ) { success ->
        if (success && pendingVideoUri != null) {
            pickedUri = pendingVideoUri
            pickedMediaType = "VIDEO"
        }
    }

    val canSubmit = invoiceInput.trim().length >= 4 && descriptionInput.trim().isNotBlank()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(SvVoltOrange),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = SvNavy)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.prominentRepairTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                        Text(s.repairSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = invoiceInput,
                        onValueChange = { invoiceInput = it.uppercase() },
                        label = { Text(s.invoiceLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("repair_invoice_input"),
                    )

                    Text(s.whatNotWorking, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        issueOptions.forEach { option ->
                            FilterChip(
                                selected = selectedIssue == option,
                                onClick = { selectedIssue = option },
                                label = { Text(option) },
                                colors = FarmButtons.filterChipColors(),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = descriptionInput,
                        onValueChange = { descriptionInput = it },
                        label = { Text(s.whenStartedDesc) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("repair_description_input"),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val uri = CameraCaptureHelper.createImageCaptureUri(context)
                                pendingPhotoUri = uri
                                takePictureLauncher.launch(uri)
                            },
                            colors = FarmButtons.dark(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("repair_take_photo_button"),
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Photo", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val uri = CameraCaptureHelper.createVideoCaptureUri(context)
                                pendingVideoUri = uri
                                captureVideoLauncher.launch(uri)
                            },
                            colors = FarmButtons.dark(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("repair_record_video_button"),
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Video", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("repair_attach_media_button"),
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gallery", maxLines = 1)
                        }
                    }

                    Text(
                        text = s.shortVideoHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (pickedUri != null && pickedMediaType == "PHOTO") {
                        AsyncImage(
                            model = pickedUri,
                            contentDescription = "Selected repair photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp)),
                        )
                    } else if (pickedUri != null && pickedMediaType == "VIDEO") {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                Spacer(Modifier.width(8.dp))
                                Text("Video captured/selected. After saving, tap Send to Support.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSubmitRepair(invoiceInput, selectedIssue, descriptionInput, pickedMediaType, pickedUri?.toString().orEmpty())
                            descriptionInput = ""
                            pickedUri = null
                            pickedMediaType = "NONE"
                        },
                        enabled = canSubmit,
                        colors = FarmButtons.primary(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("repair_submit_button"),
                    ) {
                        Text(s.submitRepairBtn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderCatalogTabContent(
    itemsAll: List<ServiceCatalogItem>,
    selectedCategory: ServiceCategory?,
    onSelectCategory: (ServiceCategory?) -> Unit,
    shopSession: ShopSessionUiState,
    isRefreshing: Boolean,
    onOpenShopConnect: () -> Unit,
    onSyncFromServer: () -> Unit,
    onOpenCustomPart: () -> Unit,
    onOpenTradeIn: () -> Unit,
    onPickItem: (ServiceCatalogItem) -> Unit,
    isSw: Boolean,
) {
    val items = remember(itemsAll, selectedCategory) {
        if (selectedCategory == null) itemsAll else itemsAll.filter { it.category == selectedCategory }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onSyncFromServer,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        // Compact Django Shop Connection Strip
        item {
            Surface(
                color = if (shopSession.isConnected) SvTheme.colors.positiveContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (shopSession.isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = if (shopSession.isConnected) SvTheme.colors.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (shopSession.isConnected) {
                                    shopSession.customerName.ifBlank { if (isSw) "Duka limeunganishwa" else "Django Shop Connected" }
                                } else {
                                    if (isSw) "Unganisha na Duka la Django" else "Connect Django Shop Server"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (shopSession.isConnected) SvTheme.colors.positive else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (shopSession.isConnected) {
                                    if (shopSession.verifiedInvoice.isNotBlank()) "Inv: ${shopSession.verifiedInvoice}" else shopSession.customerPhone
                                } else {
                                    if (isSw) "Ingia kwa msimbo wa WhatsApp" else "Sign in with WhatsApp code"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenShopConnect,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(48.dp).testTag("open_shop_connect_button"),
                    ) {
                        Text(if (shopSession.isConnected) (if (isSw) "Simamia" else "Manage") else (if (isSw) "Unganisha" else "Connect"))
                    }
                }
            }
        }

        // Prominent Quick Actions: Custom Unlisted Part + Old Incubator Trade-In / Upgrade
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenCustomPart,
                    colors = FarmButtons.dark(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).height(52.dp).testTag("open_custom_part_button"),
                ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSw) "Kipuri Maalum" else "Custom Part", maxLines = 1, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onOpenTradeIn,
                    colors = FarmButtons.primary(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).height(52.dp).testTag("open_tradein_button"),
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSw) "Uza / Boresha" else "Trade-In", maxLines = 1, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Category Filter Chips (Spare Parts, Incubators, Poultry Gear, Power & Solar, Eggs, Technician)
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text(if (isSw) "Zote" else "All") },
                    colors = FarmButtons.filterChipColors(),
                )
                ServiceCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(if (isSw) cat.labelSw else cat.labelEn) },
                        colors = FarmButtons.filterChipColors(),
                        modifier = Modifier.testTag("order_filter_${cat.code.lowercase()}"),
                    )
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = SvTheme.colors.accentText, modifier = Modifier.size(38.dp))
                        Text(
                            if (isSw) "Bidhaa zinatoka moja kwa moja kwa seva" else "Live catalog synced from Django shop",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            if (isSw) {
                                "Hakuna bidhaa kwenye kundi hili bado. Pakua kutoka seva au tumia 'Kipuri Maalum' / 'Uza & Boresha' hapo juu."
                            } else {
                                "No items synced in this category yet. Pull live products from /api/v1/products, or use Custom Part / Trade-In above."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onSyncFromServer,
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("catalog_sync_button"),
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSw) "Pakua Kutoka Seva" else "Sync Catalog from Server", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(items, key = { it.id }) { item ->
                val icon = when (item.category) {
                    ServiceCategory.SPARE_PART -> Icons.Rounded.SettingsSuggest
                    ServiceCategory.INCUBATOR -> Icons.Rounded.PrecisionManufacturing
                    ServiceCategory.DRINKERS_FEEDERS -> Icons.Rounded.WaterDrop
                    ServiceCategory.FEEDS -> Icons.Rounded.Grass
                    ServiceCategory.POULTRY_EQUIPMENT -> Icons.Rounded.Inventory2
                    ServiceCategory.BACKUP_POWER -> Icons.Rounded.BatteryChargingFull
                    ServiceCategory.EGGS -> Icons.Rounded.Egg
                    ServiceCategory.TECHNICIAN -> Icons.Rounded.Engineering
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            val itemCtx = androidx.compose.ui.platform.LocalContext.current
                            val safeImg = remember(item.imageUrl) {
                                com.example.data.remote.DjangoApiClient.resolveMediaUrl(
                                    com.example.data.remote.DjangoApiClient(itemCtx).getBaseUrl(),
                                    item.imageUrl,
                                )
                            }
                            if (safeImg.isNotBlank()) {
                                AsyncImage(
                                    model = safeImg,
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(24.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isSw) item.swName else item.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "KSh ${item.priceKsh} / ${item.unitLabel}" + if (item.stockQty > 0) " • ${item.stockQty} in stock" else "",
                                style = MaterialTheme.typography.labelLarge,
                                color = SvTheme.colors.accentText,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onPickItem(item) },
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.height(48.dp).testTag("order_item_${item.id}"),
                        ) {
                            Text(if (isSw) "Agiza" else "Order", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceHistoryTabContent(
    repairs: List<RepairRequestEntity>,
    orders: List<ServiceOrderEntity>,
    shopConnected: Boolean,
    isRefreshing: Boolean,
    whatsappPhone: String,
    onRefreshOrders: () -> Unit,
    onOpenShopConnect: () -> Unit,
    onFetchReceipt: (ServiceOrderEntity) -> Unit,
    onDeleteRepair: (String) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onRetryOrder: (ServiceOrderEntity) -> Unit,
    onStartRepair: () -> Unit,
    onStartOrder: () -> Unit,
    onShareText: (subject: String, body: String, uri: String, mediaType: String) -> Unit,
) {
    val s = LocalAppStrings.current
    val isSw = s.lang == AppLanguage.SW

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefreshOrders,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = if (shopConnected) onRefreshOrders else onOpenShopConnect,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("refresh_orders_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (shopConnected) {
                            if (isSw) "Kagua Uthibitisho & VAT" else "Check Confirmations"
                        } else {
                            if (isSw) "Unganisha Duka" else "Connect Shop"
                        }
                    )
                }
            }
        }

        if (repairs.isEmpty() && orders.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(36.dp))
                        Text(if (isSw) "Hakuna maombi au oda bado" else "No repair requests or orders yet", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onStartRepair, colors = FarmButtons.primary(), shape = RoundedCornerShape(12.dp), modifier = Modifier.height(48.dp)) {
                                Text(s.tabRepair)
                            }
                            OutlinedButton(onClick = onStartOrder, shape = RoundedCornerShape(12.dp), modifier = Modifier.height(48.dp)) {
                                Text(s.tabOrder)
                            }
                        }
                    }
                }
            }
        }

        if (repairs.isNotEmpty()) {
            item { Text("${s.repairTitle} (${repairs.size})", style = MaterialTheme.typography.titleMedium) }
            items(repairs, key = { it.id }) { repair ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(repair.issueCategory, style = MaterialTheme.typography.titleSmall)
                                Text("Invoice: ${repair.invoiceNumber} • ${if (repair.synced) "Synced" else "Offline"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(color = if (repair.requestStatus == "FIXED") SvTheme.colors.positiveContainer else MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(99.dp)) {
                                Text(repair.requestStatus, style = MaterialTheme.typography.labelSmall, color = if (repair.requestStatus == "FIXED") SvTheme.colors.positive else MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Text(repair.startedDescription, style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    val summary = "Linda Mayai Incubator Repair\nInvoice: ${repair.invoiceNumber}\nPhone: $whatsappPhone\nProblem: ${repair.issueCategory}\nDetails: ${repair.startedDescription}\nMedia: ${repair.mediaType}"
                                    onShareText("SV Repair • ${repair.invoiceNumber}", summary, repair.localUri, repair.mediaType)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.sendWhatsAppSupport)
                            }
                            IconButton(onClick = { onDeleteRepair(repair.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete repair", tint = SvTheme.colors.alert)
                            }
                        }
                    }
                }
            }
        }

        if (orders.isNotEmpty()) {
            item { Text("${s.tabOrder} (${orders.size})", style = MaterialTheme.typography.titleMedium) }
            items(orders, key = { it.id }) { order ->
                val displayTotal = if (order.grandTotalKsh > 0) order.grandTotalKsh else order.totalKsh
                val displayInvoice = order.shopInvoiceNumber.ifBlank { order.invoiceNumber }
                val isPaid = order.orderStatus.equals("PAID", true) ||
                    order.orderStatus.equals("DELIVERED", true) ||
                    order.paymentRef.isNotBlank()

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(order.itemName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
                                    if (order.isCustomPart) {
                                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(6.dp)) {
                                            Text("CUSTOM", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    } else if (order.isTradeIn) {
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                            Text("TRADE-IN", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Text(
                                    buildString {
                                        append(order.orderType.replace('_', ' '))
                                        append(" • Qty ${order.quantity}")
                                        if (displayTotal > 0) append(" • KSh $displayTotal")
                                        if (order.vatAmountKsh > 0) append(" (incl. VAT ${order.vatAmountKsh})")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SvTheme.colors.accentText,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (displayInvoice.isNotBlank()) {
                                    Text("Invoice: $displayInvoice", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(
                                color = when {
                                    !order.synced -> SvTheme.colors.alertContainer
                                    isPaid -> SvTheme.colors.positiveContainer
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                },
                                shape = RoundedCornerShape(99.dp),
                            ) {
                                Text(
                                    text = if (!order.synced) {
                                        if (isSw) "HAIJATUMWA" else "OFFLINE • NOT SENT"
                                    } else {
                                        order.orderStatus.replace('_', ' ')
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        !order.synced -> SvTheme.colors.alert
                                        isPaid -> SvTheme.colors.positive
                                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (order.machineModel.isNotBlank()) {
                            Text("Machine: ${order.machineModel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (order.isTradeIn && order.tradeInCondition.isNotBlank()) {
                            Text(
                                "Old machine: ${order.tradeInCapacityEggs} eggs • ${order.tradeInCondition.replace('_', ' ')}" +
                                    if (order.tradeInExpectedValueKsh > 0) " • Asking KSh ${order.tradeInExpectedValueKsh}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (order.customPartDescription.isNotBlank()) {
                            Text(order.customPartDescription, style = MaterialTheme.typography.bodySmall)
                        }

                        val safeMachinePhoto = order.machinePhotoUri.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }.orEmpty()
                        val safeOldPartPhoto = order.oldPartPhotoUri.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }.orEmpty()
                        if (safeMachinePhoto.isNotBlank() || safeOldPartPhoto.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (safeMachinePhoto.isNotBlank()) {
                                    SafeMarketImage(
                                        rawUrl = safeMachinePhoto,
                                        contentDescription = "Machine photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
                                    )
                                }
                                if (safeOldPartPhoto.isNotBlank()) {
                                    SafeMarketImage(
                                        rawUrl = safeOldPartPhoto,
                                        contentDescription = "Old part photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
                                    )
                                }
                            }
                        }

                        if (order.paymentRequestMsg.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    order.paymentRequestMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        if (order.paymentRef.isNotBlank()) {
                            Text(
                                "Payment Ref: ${order.paymentRef}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SvTheme.colors.positive,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Text("Delivery: ${order.location} • ${order.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!order.synced) {
                                    Button(
                                        onClick = { onRetryOrder(order) },
                                        colors = FarmButtons.primary(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp).testTag("retry_order_btn_${order.id}"),
                                    ) {
                                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isSw) "Tuma Tena" else "Retry Upload", maxLines = 1, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.CloudDone,
                                            contentDescription = null,
                                            tint = SvTheme.colors.positive,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isSw) "Imetumwa Django" else "Sent to Django",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SvTheme.colors.positive,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                if (order.shopInvoiceNumber.isNotBlank() || order.receiptSummary.isNotBlank()) {
                                    TextButton(
                                        onClick = { onFetchReceipt(order) },
                                        modifier = Modifier.height(48.dp).testTag("receipt_btn_${order.id}"),
                                    ) {
                                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isSw) "Risiti" else "Receipt", maxLines = 1)
                                    }
                                }
                            }
                            IconButton(onClick = { onDeleteOrder(order.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete order", tint = SvTheme.colors.alert)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
