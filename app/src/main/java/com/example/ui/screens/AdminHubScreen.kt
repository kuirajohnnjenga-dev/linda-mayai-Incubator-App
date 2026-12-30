package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import com.example.data.KplcRegions
import com.example.data.ServiceCategory
import com.example.data.WiringCheckResult
import com.example.data.local.AppConfigEntity
import com.example.data.local.CatalogItemEntity
import com.example.data.local.MarketInquiryEntity
import com.example.data.local.MarketListingEntity
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltOrange
import com.example.viewmodel.HatchPulseUiState

private val InquiryStatuses = listOf("NEW", "CONTACTED", "PAYMENT_PENDING", "PAID", "DELIVERED", "CANCELLED")

@Composable
fun AdminHubScreen(
    uiState: HatchPulseUiState,
    onVerifyListing: (MarketListingEntity, approve: Boolean) -> Unit,
    onDeleteListing: (String) -> Unit,
    onUpdateInquiry: (MarketInquiryEntity, status: String, mpesaReceipt: String) -> Unit,
    onSaveCatalogItem: (
        existingId: String?,
        category: ServiceCategory,
        name: String,
        swName: String,
        description: String,
        unitLabel: String,
        priceKsh: Int,
        stockQty: Int,
        isActive: Boolean,
    ) -> Unit,
    onDeleteCatalogItem: (String) -> Unit,
    onSaveAppConfig: (AppConfigEntity) -> Unit,
    onSaveDjangoUrl: (String) -> Unit,
    onSyncDjango: () -> Unit,
    onUploadKplcPdf: (Uri, sourceNote: String) -> Unit,
    onCreateManualKplcNotice: (
        region: String,
        county: String,
        area: String,
        disruptionDate: String,
        timeWindow: String,
        durationMinutes: Int,
        affectedLocations: String,
        adviceNote: String,
    ) -> Unit,
    wiringChecks: List<WiringCheckResult> = emptyList(),
    isRunningWiringTest: Boolean = false,
    onRunWiringTest: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var editingItem by remember { mutableStateOf<CatalogItemEntity?>(null) }
    var showNewItemSheet by remember { mutableStateOf(false) }

    val privMap = remember(uiState.privateSellerContacts) {
        uiState.privateSellerContacts.associateBy { it.listingId }
    }

    if (!uiState.isAdmin) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Admin Access Only", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Sign in with the authorized VoltGo Admin Google account to manage listings, catalog, and KPLC PDFs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val pendingListingsCount = uiState.marketListings.count { it.status == "PENDING_VERIFICATION" }
    val newInquiriesCount = uiState.marketInquiries.count { it.status == "NEW" }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SvTheme.colors.headerBg)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text("VoltGo Admin Hub", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(
                    "Brokered orders • Verification • Dynamic catalog • KPLC PDF",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
                Spacer(Modifier.height(10.dp))
                PrimaryTabRow(
                    selectedTabIndex = tab,
                    containerColor = Color.White.copy(alpha = 0.1f),
                    contentColor = Color.White,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)),
                ) {
                    Tab(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        text = {
                            Text(
                                if (newInquiriesCount > 0) "Deals ($newInquiriesCount)" else "Deals",
                                color = if (tab == 0) SvVoltOrange else Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_inquiries"),
                    )
                    Tab(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        text = {
                            Text(
                                if (pendingListingsCount > 0) "Verify ($pendingListingsCount)" else "Verify",
                                color = if (tab == 1) SvVoltOrange else Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_verify"),
                    )
                    Tab(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        text = {
                            Text(
                                "Catalog",
                                color = if (tab == 2) SvVoltOrange else Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_catalog"),
                    )
                    Tab(
                        selected = tab == 3,
                        onClick = { tab = 3 },
                        text = {
                            Text(
                                "KPLC PDF",
                                color = if (tab == 3) SvVoltOrange else Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_kplc"),
                    )
                }
            }
        }

        when (tab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val totalCommission = uiState.marketInquiries
                    .filter { it.status == "PAID" || it.status == "DELIVERED" }
                    .sumOf { it.commissionKsh }
                item {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Paid/Delivered VoltGo Commission", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("KSh $totalCommission", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (uiState.marketInquiries.isEmpty()) {
                    item {
                        Text("No buyer inquiries yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                    }
                } else {
                    items(uiState.marketInquiries, key = { it.id }) { inq ->
                        val sellerPriv = privMap[inq.listingId]
                        var receipt by remember(inq.id, inq.mpesaReceipt) { mutableStateOf(inq.mpesaReceipt) }
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(inq.listingTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(99.dp)) {
                                        Text(inq.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                }
                                Text(
                                    "Qty ${inq.quantity} • Gross: KSh ${inq.grossTotalKsh} • VoltGo ${inq.commissionRatePct}%: KSh ${inq.commissionKsh} • Seller Payout: KSh ${inq.sellerPayoutKsh}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SvTheme.colors.accentText,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text("Buyer: ${inq.buyerName} (${inq.buyerPhone}) • ${inq.buyerLocation}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (sellerPriv != null) {
                                        "Private Seller: ${sellerPriv.sellerName} • ${sellerPriv.sellerPhone}" +
                                            if (sellerPriv.sellerEmail.isNotBlank()) " • ${sellerPriv.sellerEmail}" else ""
                                    } else {
                                        "Private Seller contact: Not provided / check Django admin"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (inq.notes.isNotBlank()) Text("Note: ${inq.notes}", style = MaterialTheme.typography.bodySmall)

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${inq.buyerPhone}"))) } },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Buyer")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val phone = sellerPriv?.sellerPhone.orEmpty()
                                            if (phone.isNotBlank()) runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
                                        },
                                        enabled = !sellerPriv?.sellerPhone.isNullOrBlank(),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Seller")
                                    }
                                    if (!sellerPriv?.sellerEmail.isNullOrBlank()) {
                                        IconButton(onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${sellerPriv!!.sellerEmail}")).apply {
                                                        putExtra(Intent.EXTRA_SUBJECT, "VoltGo Order: ${inq.listingTitle}")
                                                        putExtra(Intent.EXTRA_TEXT, "Buyer ready for ${inq.quantity} x ${inq.listingTitle} in ${inq.buyerLocation}. Payout after delivery: KSh ${inq.sellerPayoutKsh}.")
                                                    }
                                                )
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Email, contentDescription = "Email seller")
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = receipt,
                                    onValueChange = { receipt = it.uppercase() },
                                    label = { Text("M-Pesa Receipt Ref (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    InquiryStatuses.forEach { st ->
                                        FilterChip(
                                            selected = inq.status == st,
                                            onClick = { onUpdateInquiry(inq, st, receipt) },
                                            label = { Text(st) },
                                            colors = FarmButtons.filterChipColors(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Verification & Approval Happen on Django",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "This app operates strictly as a client node. Review, approve, or reject farmer market submissions in the Django Admin portal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                            Button(
                                onClick = {
                                    val adminUrl = "${uiState.djangoBaseUrl.trimEnd('/')}/admin/market/"
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adminUrl))) }
                                },
                                colors = FarmButtons.primary(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_open_django_portal"),
                            ) {
                                Text("Open Django Market Approval")
                            }
                        }
                    }
                }
                if (uiState.marketListings.isEmpty()) {
                    item { Text("No marketplace listings yet.", modifier = Modifier.padding(16.dp)) }
                } else {
                    items(uiState.marketListings, key = { it.id }) { listing ->
                        val sellerPriv = privMap[listing.id]
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(listing.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(6.dp))
                                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(99.dp)) {
                                        Text(
                                            listing.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(listing.status, style = MaterialTheme.typography.labelSmall, color = SvTheme.colors.accentText, fontWeight = FontWeight.Bold)
                                }
                                Text("KSh ${listing.priceKsh}/${listing.unit} • ${listing.county} • ${listing.viewCount} views", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    if (listing.isFreeQuotaSlot) "Quota: Free slot" else "Paid slot • Fee Ref: ${listing.listingFeeRef.ifBlank { "MISSING" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (listing.isFreeQuotaSlot) SvTheme.colors.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (sellerPriv != null) {
                                    Text("Seller (Private): ${sellerPriv.sellerName} • ${sellerPriv.sellerPhone} ${sellerPriv.sellerEmail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "Read-only node view — approve or reject in Django Admin.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            2 -> AdminCatalogAndConfigTab(
                uiState = uiState,
                onAddCatalogItem = { showNewItemSheet = true },
                onEditCatalogItem = { editingItem = it },
                onDeleteCatalogItem = onDeleteCatalogItem,
                onSaveAppConfig = onSaveAppConfig,
                onSaveDjangoUrl = onSaveDjangoUrl,
                onSyncDjango = onSyncDjango,
                wiringChecks = wiringChecks,
                isRunningWiringTest = isRunningWiringTest,
                onRunWiringTest = onRunWiringTest,
            )

            3 -> AdminKplcPdfTab(
                uiState = uiState,
                onUploadPdf = onUploadKplcPdf,
                onCreateManualNotice = onCreateManualKplcNotice,
            )
        }
    }

    if (showNewItemSheet || editingItem != null) {
        CatalogItemEditorSheet(
            existing = editingItem,
            onDismiss = {
                showNewItemSheet = false
                editingItem = null
            },
            onSave = { id, cat, name, swName, desc, unit, price, stock, active ->
                onSaveCatalogItem(id, cat, name, swName, desc, unit, price, stock, active)
                showNewItemSheet = false
                editingItem = null
            },
        )
    }
}

@Composable
private fun AdminCatalogAndConfigTab(
    uiState: HatchPulseUiState,
    onAddCatalogItem: () -> Unit,
    onEditCatalogItem: (CatalogItemEntity) -> Unit,
    onDeleteCatalogItem: (String) -> Unit,
    onSaveAppConfig: (AppConfigEntity) -> Unit,
    onSaveDjangoUrl: (String) -> Unit,
    onSyncDjango: () -> Unit,
    wiringChecks: List<WiringCheckResult> = emptyList(),
    isRunningWiringTest: Boolean = false,
    onRunWiringTest: (String) -> Unit = {},
) {
    val cfg = uiState.appConfig
    var djangoUrl by remember(uiState.djangoBaseUrl) { mutableStateOf(uiState.djangoBaseUrl) }
    var commText by remember(cfg?.commissionRatePct) { mutableStateOf((cfg?.commissionRatePct ?: 10).toString()) }
    var freeLimitText by remember(cfg?.freeListingLimit) { mutableStateOf((cfg?.freeListingLimit ?: 2).toString()) }
    var feeText by remember(cfg?.paidListingFeeKsh) { mutableStateOf((cfg?.paidListingFeeKsh ?: 0).toString()) }
    var paybill by remember(cfg?.mpesaPaybill) { mutableStateOf(cfg?.mpesaPaybill.orEmpty()) }
    var supportEmail by remember(cfg?.supportEmail) { mutableStateOf(cfg?.supportEmail.orEmpty()) }
    var supportWa by remember(cfg?.supportWhatsapp) { mutableStateOf(cfg?.supportWhatsapp.orEmpty()) }
    var payInstructions by remember(cfg?.paymentInstructions) { mutableStateOf(cfg?.paymentInstructions.orEmpty()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            val adminPortalContext = LocalContext.current
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Django Server Connection (Temp Override Enabled)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = djangoUrl,
                        onValueChange = { djangoUrl = it },
                        label = { Text("Temporary Base URL (SERVER_BASE_URL)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_django_url_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveDjangoUrl(djangoUrl) },
                            enabled = djangoUrl.trim().startsWith("http"),
                            colors = FarmButtons.dark(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_save_temp_url_button"),
                        ) {
                            Text("Save Temp URL", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onSaveDjangoUrl("") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("admin_reset_temp_url_button"),
                        ) {
                            Text("Reset", maxLines = 1)
                        }
                    }
                    Text(uiState.djangoSyncStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val adminUrl = "${djangoUrl.trimEnd('/')}/admin/"
                                runCatching { adminPortalContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adminUrl))) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text("Open Admin")
                        }
                        Button(onClick = onSyncDjango, colors = FarmButtons.primary(), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Now")
                        }
                    }
                    OutlinedButton(
                        onClick = { onRunWiringTest(djangoUrl) },
                        enabled = djangoUrl.trim().startsWith("http") && !isRunningWiringTest,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_test_wiring_button"),
                    ) {
                        if (isRunningWiringTest) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRunningWiringTest) "Testing Endpoints..." else "Test Django Wiring")
                    }
                    if (wiringChecks.isNotEmpty()) {
                        DjangoWiringResultsCard(checks = wiringChecks)
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Market Rules & Payment Config", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = commText, onValueChange = { commText = it.filter(Char::isDigit) }, label = { Text("Comm %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = freeLimitText, onValueChange = { freeLimitText = it.filter(Char::isDigit) }, label = { Text("Free Slots") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = feeText, onValueChange = { feeText = it.filter(Char::isDigit) }, label = { Text("Extra Fee") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = paybill, onValueChange = { paybill = it }, label = { Text("M-Pesa Paybill") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = supportWa, onValueChange = { supportWa = it }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = supportEmail, onValueChange = { supportEmail = it }, label = { Text("Admin Notification Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = payInstructions, onValueChange = { payInstructions = it }, label = { Text("Payment & Escrow Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveAppConfig(
                                AppConfigEntity(
                                    configKey = "global",
                                    commissionRatePct = (commText.toIntOrNull() ?: 10).coerceIn(0, 50),
                                    freeListingLimit = (freeLimitText.toIntOrNull() ?: 2).coerceIn(0, 100),
                                    paidListingFeeKsh = (feeText.toIntOrNull() ?: 0).coerceAtLeast(0),
                                    mpesaPaybill = paybill.trim(),
                                    mpesaAccountPrefix = cfg?.mpesaAccountPrefix ?: "SV-",
                                    supportWhatsapp = supportWa.trim(),
                                    supportEmail = supportEmail.trim(),
                                    paymentInstructions = payInstructions.trim(),
                                    brokerTerms = cfg?.brokerTerms.orEmpty(),
                                    serverUpdatedAtMs = System.currentTimeMillis(),
                                )
                            )
                        },
                        colors = FarmButtons.dark(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_config_button"),
                    ) {
                        Text("Save & Sync Rules")
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Live Catalog (${uiState.catalogItems.size})", style = MaterialTheme.typography.titleMedium)
                Button(onClick = onAddCatalogItem, colors = FarmButtons.primary(), shape = RoundedCornerShape(12.dp), modifier = Modifier.height(48.dp).testTag("admin_add_catalog_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Item")
                }
            }
        }

        items(uiState.catalogItems, key = { it.id }) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall)
                        Text("${item.category} • KSh ${item.priceKsh}/${item.unitLabel} • ${if (item.isActive) "Active" else "Hidden"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onEditCatalogItem(item) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit catalog item")
                    }
                    IconButton(onClick = { onDeleteCatalogItem(item.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete catalog item", tint = SvTheme.colors.alert)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKplcPdfTab(
    uiState: HatchPulseUiState,
    onUploadPdf: (Uri, String) -> Unit,
    onCreateManualNotice: (String, String, String, String, String, Int, String, String) -> Unit,
) {
    var sourceNote by remember { mutableStateOf("") }
    var manualRegion by remember { mutableStateOf(KplcRegions.all.first().name) }
    var manualCounty by remember { mutableStateOf("") }
    var manualArea by remember { mutableStateOf("") }
    var manualDate by remember { mutableStateOf("") }
    var manualWindow by remember { mutableStateOf("09:00 - 17:00") }
    var manualAffected by remember { mutableStateOf("") }
    var manualAdvice by remember { mutableStateOf("Prepare backup battery & warm water 1 hour early.") }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onUploadPdf(uri, sourceNote)
    }

    val pdfState = uiState.pdfUploadState

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text("Upload KPLC Outage PDF (Admin Only)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text(
                        "Uploads the official KPLC PDF directly to your Django backend (/api/v1/admin/kplc/upload-pdf/), parses regions, syncs notices, and triggers push & email alerts to farmers in affected areas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                    )
                    OutlinedTextField(
                        value = sourceNote,
                        onValueChange = { sourceNote = it },
                        label = { Text("Note / Schedule Label (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        enabled = !pdfState.isUploading,
                        colors = FarmButtons.primary(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_upload_kplc_pdf_button"),
                    ) {
                        if (pdfState.isUploading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Select KPLC PDF & Broadcast", fontWeight = FontWeight.Bold)
                        }
                    }
                    pdfState.lastResultMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pdfState.isError) SvTheme.colors.alert else SvTheme.colors.positive,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Or Publish Regional Notice Manually", style = MaterialTheme.typography.titleMedium)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KplcRegions.all.forEach { reg ->
                            FilterChip(selected = manualRegion == reg.name, onClick = { manualRegion = reg.name }, label = { Text(reg.name) }, colors = FarmButtons.filterChipColors())
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = manualCounty, onValueChange = { manualCounty = it }, label = { Text("County") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = manualDate, onValueChange = { manualDate = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = manualArea, onValueChange = { manualArea = it }, label = { Text("Area (e.g. Ruiru / Juja)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = manualWindow, onValueChange = { manualWindow = it }, label = { Text("Time Window") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = manualAffected, onValueChange = { manualAffected = it }, label = { Text("Affected Estates / Towns") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = manualAdvice, onValueChange = { manualAdvice = it }, label = { Text("Advice Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onCreateManualNotice(manualRegion, manualCounty, manualArea, manualDate, manualWindow, 480, manualAffected, manualAdvice)
                            manualArea = ""
                            manualAffected = ""
                        },
                        enabled = manualArea.isNotBlank() && manualDate.isNotBlank(),
                        colors = FarmButtons.dark(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text("Publish Notice to $manualRegion Farmers")
                    }
                }
            }
        }

        if (uiState.kplcNotices.isNotEmpty()) {
            item { Text("Active Regional Notices (${uiState.kplcNotices.size})", style = MaterialTheme.typography.titleMedium) }
            items(uiState.kplcNotices, key = { it.id }) { n ->
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${n.region} • ${n.area}", style = MaterialTheme.typography.titleSmall)
                        Text("${n.disruptionDate} • ${n.timeWindow}", style = MaterialTheme.typography.bodySmall, color = SvTheme.colors.accentText, fontWeight = FontWeight.SemiBold)
                        if (n.affectedLocations.isNotBlank()) Text(n.affectedLocations, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogItemEditorSheet(
    existing: CatalogItemEntity?,
    onDismiss: () -> Unit,
    onSave: (String?, ServiceCategory, String, String, String, String, Int, Int, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(ServiceCategory.fromCode(existing?.category ?: "SPARE_PART")) }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var swName by remember { mutableStateOf(existing?.swName.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var unitLabel by remember { mutableStateOf(existing?.unitLabel ?: "unit") }
    var priceText by remember { mutableStateOf(existing?.priceKsh?.toString().orEmpty()) }
    var stockText by remember { mutableStateOf(existing?.stockQty?.toString() ?: "0") }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(if (existing == null) "Add Catalog Item" else "Edit Catalog Item", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ServiceCategory.entries.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.labelEn) }, colors = FarmButtons.filterChipColors())
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = swName, onValueChange = { swName = it }, label = { Text("Kiswahili Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter(Char::isDigit) }, label = { Text("Price (KSh)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = unitLabel, onValueChange = { unitLabel = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = stockText, onValueChange = { stockText = it.filter(Char::isDigit) }, label = { Text("Stock") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Active / visible to farmers", style = MaterialTheme.typography.titleSmall)
                Switch(checked = isActive, onCheckedChange = { isActive = it })
            }
            Button(
                onClick = { onSave(existing?.id, category, name, swName, description, unitLabel, priceText.toIntOrNull() ?: 0, stockText.toIntOrNull() ?: 0, isActive) },
                enabled = name.isNotBlank(),
                colors = FarmButtons.primary(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Save & Sync Item", fontWeight = FontWeight.Bold)
            }
        }
    }
}
