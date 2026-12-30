package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.MarketCategoryCatalog
import com.example.data.ServiceCategory
import com.example.data.local.CatalogItemEntity
import com.example.data.local.MarketListingEntity
import com.example.data.remote.DjangoApiClient
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltOrange
import com.example.util.CameraCaptureHelper

/**
 * Resolves relative `/media/...` URLs against [BuildConfig.SERVER_BASE_URL],
 * strips blank/`"null"`/`"none"` values, and renders a graceful icon placeholder
 * when the photo is missing or fails to load from Django.
 */
@Composable
fun SafeMarketImage(
    rawUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Rounded.Storefront,
    fallbackContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    fallbackIconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val safeUrl = remember(rawUrl) {
        DjangoApiClient.resolveMediaUrl(DjangoApiClient(context).getBaseUrl(), rawUrl)
    }
    var loadFailed by remember(safeUrl) { mutableStateOf(false) }

    if (safeUrl.isNotBlank() && !loadFailed) {
        AsyncImage(
            model = safeUrl,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onError = { loadFailed = true },
            modifier = modifier,
        )
    } else {
        Surface(
            color = fallbackContainerColor,
            modifier = modifier,
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = contentDescription,
                    tint = fallbackIconTint,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

fun categoryFallbackIcon(categoryCode: String): ImageVector = when (categoryCode.trim().uppercase()) {
    "DRINKERS_FEEDERS" -> Icons.Rounded.WaterDrop
    "FEED", "FEEDS" -> Icons.Rounded.Grass
    else -> Icons.Rounded.Storefront
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketQuickOrderSheet(
    item: CatalogItemEntity,
    defaultPhone: String,
    defaultLocation: String,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onPlaceOrder: (quantity: Int, phone: String, location: String, notes: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var qty by remember(item.id) { mutableIntStateOf(1) }
    var phone by remember { mutableStateOf(defaultPhone) }
    var location by remember { mutableStateOf(defaultLocation) }
    var notes by remember { mutableStateOf("") }

    val displayName = if (isSw) item.swName.ifBlank { item.name } else item.name
    val subtotal = qty * item.priceKsh
    val canSubmit = phone.filter(Char::isDigit).length >= 9 && location.trim().length >= 2 && qty >= 1
    val catDef = ServiceCategory.fromCode(item.category)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isSw) "Agiza kutoka Duka la VoltGo" else "Order from VoltGo Shop",
                style = MaterialTheme.typography.headlineSmall,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SafeMarketImage(
                    rawUrl = item.imageUrl,
                    contentDescription = displayName,
                    fallbackIcon = categoryFallbackIcon(item.category),
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isSw) catDef.labelSw else catDef.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = SvTheme.colors.accentText,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2)
                    Text(
                        text = "KSh ${item.priceKsh} / ${item.unitLabel}" +
                            if (item.stockQty > 0) " • ${item.stockQty} in stock" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Quantity stepper with accessible 48.dp touch targets
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isSw) "Idadi (${item.unitLabel})" else "Quantity (${item.unitLabel})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { if (qty > 1) qty-- },
                            enabled = qty > 1,
                            modifier = Modifier.testTag("quick_order_qty_minus"),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = qty.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(
                            onClick = {
                                val maxQty = if (item.stockQty > 0) item.stockQty.coerceAtMost(5000) else 5000
                                if (qty < maxQty) qty++
                            },
                            modifier = Modifier.testTag("quick_order_qty_plus"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(if (isSw) "Namba ya Simu / WhatsApp" else "Phone / WhatsApp") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("quick_order_phone_input"),
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(if (isSw) "Mji / Kaunti ya Ufikishaji" else "Delivery Town / County") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("quick_order_location_input"),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(if (isSw) "Maelezo ya ziada (si lazima)" else "Delivery notes (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isSw) "Jumla Ndogo: KSh $subtotal" else "Subtotal: KSh $subtotal",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isSw) {
                            "Oda inatumwa moja kwa moja kwenye duka la Django kuunda ankara na VAT."
                        } else {
                            "Sent straight to the VoltGo Django shop to issue an official invoice (VAT confirmed on server)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }

            Button(
                onClick = { onPlaceOrder(qty, phone.trim(), location.trim(), notes.trim()) },
                enabled = canSubmit,
                colors = FarmButtons.primary(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("quick_order_submit_button"),
            ) {
                Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSw) "Tuma Oda (KSh $subtotal)" else "Place Order (KSh $subtotal)",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailSheet(
    listing: MarketListingEntity,
    isMine: Boolean,
    commissionPct: Int,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onInterested: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SafeMarketImage(
                rawUrl = listing.localPhotoUri,
                contentDescription = listing.title,
                fallbackIcon = categoryFallbackIcon(listing.category),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Text(listing.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                "KSh ${listing.priceKsh} / ${listing.unit}",
                style = MaterialTheme.typography.titleMedium,
                color = SvTheme.colors.accentText,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "${listing.county} • ${listing.svDisplayLabel} • ${listing.viewCount} views",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (listing.description.isNotBlank()) {
                Text(listing.description, style = MaterialTheme.typography.bodyMedium)
            }
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isSw) {
                        "Mawasiliano ya muuzaji yanalindwa na VoltGo. Bonyeza 'Agiza / Nina Nia' ili timu ya VoltGo ipange malipo salama ($commissionPct% kamisheni) na usafiri."
                    } else {
                        "Seller identity & phone stay private. Tap 'Buy / Order' so VoltGo Systems arranges verified payment ($commissionPct% brokerage fee) and delivery."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
            if (!isMine && listing.status.equals("ACTIVE", ignoreCase = true)) {
                Button(
                    onClick = onInterested,
                    colors = FarmButtons.primary(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("listing_detail_buy_button"),
                ) {
                    Text(if (isSw) "Agiza kupitia VoltGo" else "Buy / Order via VoltGo", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyerInquirySheet(
    listing: MarketListingEntity,
    defaultName: String,
    defaultPhone: String,
    defaultLocation: String,
    commissionPct: Int,
    supportEmail: String,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, Int, String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var buyerName by remember { mutableStateOf(defaultName) }
    var buyerPhone by remember { mutableStateOf(defaultPhone) }
    var buyerLocation by remember { mutableStateOf(defaultLocation) }
    var qtyText by remember { mutableStateOf("1") }
    var notes by remember { mutableStateOf("") }

    val qty = (qtyText.toIntOrNull() ?: 1).coerceAtLeast(1)
    val total = qty * listing.priceKsh
    val canSubmit = buyerPhone.filter(Char::isDigit).length >= 9 && buyerLocation.trim().length >= 2

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (isSw) "Agiza kupitia Soko la VoltGo" else "Order via Farmers Market",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                "${listing.title} • KSh ${listing.priceKsh}/${listing.unit}",
                style = MaterialTheme.typography.titleSmall,
                color = SvTheme.colors.accentText,
            )
            OutlinedTextField(value = buyerName, onValueChange = { buyerName = it }, label = { Text("Your Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = buyerPhone,
                    onValueChange = { buyerPhone = it },
                    label = { Text("Phone / WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1.3f).testTag("inquiry_phone_input"),
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.7f),
                )
            }
            OutlinedTextField(
                value = buyerLocation,
                onValueChange = { buyerLocation = it },
                label = { Text("Delivery Town / County") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("inquiry_location_input"),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Preferred delivery date / note") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Estimated Total: KSh $total",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Includes VoltGo escrow coordination ($commissionPct% brokerage charged to seller payout). Do not pay strangers directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }
            Button(
                onClick = { onSubmit(buyerName, buyerPhone, buyerLocation, qty, notes) },
                enabled = canSubmit,
                colors = FarmButtons.primary(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("inquiry_submit_button"),
            ) {
                Text(if (isSw) "Tuma Oda kwa VoltGo" else "Send Order to VoltGo", fontWeight = FontWeight.Bold)
            }
            if (supportEmail.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$supportEmail")).apply {
                            putExtra(Intent.EXTRA_SUBJECT, "Market Order: ${listing.title} ($qty ${listing.unit})")
                            putExtra(Intent.EXTRA_TEXT, "Buyer: $buyerName ($buyerPhone)\nLocation: $buyerLocation\nItem: ${listing.title}\nQty: $qty\nEst Total: KSh $total\nNotes: $notes")
                        }
                        runCatching { context.startActivity(mail) }
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Also Email VoltGo Admin")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowItWorksSheet(
    commissionPct: Int,
    freeLimit: Int,
    paidFeeKsh: Int,
    paybill: String,
    instructions: String,
    terms: String,
    isSw: Boolean,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                if (isSw) "Jinsi Soko la VoltGo Linavyofanya Kazi" else "How VoltGo Market Works",
                style = MaterialTheme.typography.headlineSmall,
            )
            StepRow("1", "Free Listings", "Each farmer gets $freeLimit free listing(s). Extra listings cost KSh $paidFeeKsh (M-Pesa verified by Django admin).")
            StepRow("2", "Django Approval", "Every farmer listing goes to VoltGo's Django /admin/market/ queue (Waiting for approval) before going live.")
            StepRow("3", "Seller Privacy", "Buyers never see your phone or name. They order directly through VoltGo Systems.")
            StepRow("4", "$commissionPct% Commission & Payout", "Buyer pays VoltGo; after confirmed delivery, VoltGo keeps $commissionPct% and pays ${100 - commissionPct}% to the seller.")
            if (paybill.isNotBlank() || instructions.isNotBlank()) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (paybill.isNotBlank()) {
                            Text(
                                "M-Pesa Paybill: $paybill",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (instructions.isNotBlank()) {
                            Text(instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
            if (terms.isNotBlank()) {
                Text(terms, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StepRow(number: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = SvVoltOrange, shape = RoundedCornerShape(99.dp)) {
            Text(
                text = number,
                color = SvTheme.colors.headerBg,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateListingSheet(
    requiresFeeRef: Boolean,
    paidFeeKsh: Int,
    paybill: String,
    defaultName: String,
    defaultCounty: String,
    defaultPhone: String,
    defaultEmail: String,
    commissionPct: Int,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, String, String, String, String, String, String, String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("each") }
    var county by remember { mutableStateOf(defaultCounty) }
    var description by remember { mutableStateOf("") }
    var feeRef by remember { mutableStateOf("") }
    var privName by remember { mutableStateOf(defaultName) }
    var privPhone by remember { mutableStateOf(defaultPhone) }
    var privEmail by remember { mutableStateOf(defaultEmail) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val selectedCatDef = remember(category) { MarketCategoryCatalog.byCode(category) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) photoUri = uri
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success && pendingCameraUri != null) photoUri = pendingCameraUri
    }

    val priceVal = priceText.toIntOrNull() ?: 0
    val feeOk = !requiresFeeRef || feeRef.trim().length >= 5
    val canPost = category.isNotBlank() && title.trim().length >= 2 && priceVal > 0 && county.trim().isNotBlank() && feeOk

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isSw) "Weka Bidhaa (Ukaguzi wa Django)" else "Post Item for Django Approval",
                style = MaterialTheme.typography.headlineSmall,
            )
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isSw) {
                        "Bidhaa yako (vifaranga, mashine, chakula, vyombo vya maji, au mazao) hutumwa kwenye Django /admin/market/ kwa ukaguzi kabla ya kuonekana kwenye Soko la Wakulima. Kamisheni: $commissionPct%."
                    } else {
                        "Your posting (chicks, incubators, feeds, drinkers, or produce) is submitted straight to Django /admin/market/ (Waiting for approval) before appearing in Farmers Market. Commission: $commissionPct% only on completed sales."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isSw) "Chagua Kategoria (Lazima) *" else "Select Category (Required) *",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (category.isBlank()) SvTheme.colors.alert else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MarketCategoryCatalog.ALL.forEach { cat ->
                        FilterChip(
                            selected = category == cat.code,
                            onClick = {
                                category = cat.code
                                if (unit == "each" || MarketCategoryCatalog.ALL.any { it.defaultUnit == unit }) {
                                    unit = cat.defaultUnit
                                }
                            },
                            label = { Text(if (isSw) cat.labelSw else cat.labelEn) },
                            colors = FarmButtons.filterChipColors(),
                            modifier = Modifier.testTag("market_post_cat_${cat.code.lowercase()}"),
                        )
                    }
                }
                if (category.isBlank()) {
                    Text(
                        text = if (isSw) {
                            "Tafadhali chagua kategoria ili bidhaa yako ionekane kirahisi."
                        } else {
                            "Choose a category first so buyers and VoltGo can index your item properly."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SvTheme.colors.alert,
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = {
                    val hint = selectedCatDef?.let { if (isSw) it.titleHintSw else it.titleHintEn }
                        ?: if (isSw) "Jina la bidhaa" else "Title (select category above)"
                    Text(hint)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("market_title_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit) },
                    label = { Text("Price (KSh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("market_price_input"),
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit (bag, tray, chick)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = county,
                onValueChange = { county = it },
                label = { Text("Town / County") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("market_county_input"),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Details (breed, age, size, quantity)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val uri = CameraCaptureHelper.createImageCaptureUri(context)
                        pendingCameraUri = uri
                        takePictureLauncher.launch(uri)
                    },
                    colors = FarmButtons.dark(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("market_camera_button"),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
                OutlinedButton(
                    onClick = {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("market_gallery_button"),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
            }
            photoUri?.let { selectedUri ->
                AsyncImage(
                    model = selectedUri,
                    contentDescription = "Selected listing photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            }

            if (requiresFeeRef) {
                OutlinedTextField(
                    value = feeRef,
                    onValueChange = { feeRef = it.uppercase() },
                    label = {
                        Text("M-Pesa Fee Ref (KSh $paidFeeKsh" + if (paybill.isNotBlank()) " • Paybill $paybill)" else ")")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("market_fee_ref_input"),
                )
            }

            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Private — shared with VoltGo Django Admin ONLY (never shown to buyers)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedTextField(value = privName, onValueChange = { privName = it }, label = { Text("Seller Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = privPhone,
                            onValueChange = { privPhone = it },
                            label = { Text("Phone / WhatsApp") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("market_private_phone_input"),
                        )
                        OutlinedTextField(
                            value = privEmail,
                            onValueChange = { privEmail = it },
                            label = { Text("Email (optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        title, category, priceVal, unit, county, description,
                        photoUri?.toString().orEmpty(), feeRef, privName, privPhone, privEmail,
                    )
                },
                enabled = canPost,
                colors = FarmButtons.primary(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("market_submit_button"),
            ) {
                Text(if (isSw) "Tuma kwa Ukaguzi wa Django" else "Submit for Django Approval", fontWeight = FontWeight.Bold)
            }
        }
    }
}
