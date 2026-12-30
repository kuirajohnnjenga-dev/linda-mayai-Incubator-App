package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ServiceCatalogItem
import com.example.data.ServiceCategory
import com.example.data.WiringCheckResult
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvTheme
import com.example.util.CameraCaptureHelper
import com.example.viewmodel.ShopSessionUiState

@Composable
internal fun PhotoAttachBox(
    label: String,
    photoUri: String,
    tagPrefix: String,
    isSw: Boolean,
    onPhotoSelected: (String) -> Unit,
) {
    val context = LocalContext.current
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    val takePicture = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success && pendingCaptureUri != null) {
            onPhotoSelected(pendingCaptureUri.toString())
        }
    }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onPhotoSelected(uri.toString())
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                if (photoUri.isNotBlank()) {
                    IconButton(onClick = { onPhotoSelected("") }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = if (isSw) "Ondoa picha" else "Remove photo",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            if (photoUri.isNotBlank() && !photoUri.equals("null", ignoreCase = true)) {
                SafeMarketImage(
                    rawUrl = photoUri,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val uri = CameraCaptureHelper.createImageCaptureUri(context)
                        pendingCaptureUri = uri
                        takePicture.launch(uri)
                    },
                    colors = FarmButtons.dark(),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${tagPrefix}_camera"),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isSw) "Kamera" else "Camera", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${tagPrefix}_gallery"),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isSw) "Galeri" else "Gallery", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaceOrderSheet(
    item: ServiceCatalogItem,
    defaultPhone: String,
    defaultLocation: String,
    defaultInvoice: String,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        qty: Int,
        phone: String,
        location: String,
        invoice: String,
        machineModel: String,
        machinePhotoUri: String,
        oldPartPhotoUri: String,
        notes: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var qty by remember { mutableIntStateOf(if (item.category == ServiceCategory.EGGS) 30 else 1) }
    var phone by remember { mutableStateOf(defaultPhone) }
    var location by remember { mutableStateOf(defaultLocation) }
    var invoice by remember { mutableStateOf(defaultInvoice) }
    var machineModel by remember { mutableStateOf("") }
    var machinePhotoUri by remember { mutableStateOf("") }
    var oldPartPhotoUri by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val needsDiagnosticPhotos = item.category == ServiceCategory.SPARE_PART ||
        item.category == ServiceCategory.TECHNICIAN ||
        item.category == ServiceCategory.BACKUP_POWER
    val estTotal = qty * item.priceKsh
    val canOrder = phone.filter(Char::isDigit).length >= 9 && location.trim().length >= 2

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (isSw) item.swName else item.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                "KSh ${item.priceKsh} / ${item.unitLabel}",
                style = MaterialTheme.typography.titleSmall,
                color = SvTheme.colors.accentText,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isSw) "Idadi" else "Quantity", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { qty = (qty - if (item.category == ServiceCategory.EGGS) 10 else 1).coerceAtLeast(1) },
                        enabled = qty > 1,
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                    }
                    Text("$qty", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 12.dp))
                    IconButton(
                        onClick = { qty = (qty + if (item.category == ServiceCategory.EGGS) 10 else 1).coerceAtMost(5000) },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                    }
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (isSw) "Jumla (kabla ya VAT)" else "Subtotal (excl. VAT)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        "KSh $estTotal",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(if (isSw) "Simu / WhatsApp" else "Phone / WhatsApp") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(if (isSw) "Mji / Eneo la Kufikisha" else "Delivery Town / Area") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = invoice,
                onValueChange = { invoice = it.uppercase() },
                label = { Text(if (isSw) "Ankara ya Mashine (si lazima)" else "Machine Invoice (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (needsDiagnosticPhotos) {
                OutlinedTextField(
                    value = machineModel,
                    onValueChange = { machineModel = it },
                    label = { Text(if (isSw) "Aina / Model ya Mashine" else "Machine Model / Capacity") },
                    placeholder = { Text("e.g. SV-528 Solar Dual") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                PhotoAttachBox(
                    label = if (isSw) "Picha ya Mashine (hiari — kusaidia kufananisha)" else "Machine Picture (helps exact matching)",
                    photoUri = machinePhotoUri,
                    tagPrefix = "order_machine_photo",
                    isSw = isSw,
                    onPhotoSelected = { machinePhotoUri = it },
                )
                PhotoAttachBox(
                    label = if (isSw) "Picha ya Kipuri cha Zamani (hiari)" else "Old / Broken Part Picture (optional)",
                    photoUri = oldPartPhotoUri,
                    tagPrefix = "order_old_part_photo",
                    isSw = isSw,
                    onPhotoSelected = { oldPartPhotoUri = it },
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(if (isSw) "Maelezo ya ziada (si lazima)" else "Notes (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSubmit(qty, phone, location, invoice, machineModel, machinePhotoUri, oldPartPhotoUri, notes) },
                enabled = canOrder,
                colors = FarmButtons.primary(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("place_order_submit"),
            ) {
                Text(
                    if (isSw) "Hifadhi Oda • KSh $estTotal" else "Submit Order • KSh $estTotal",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomPartRequestSheet(
    defaultPhone: String,
    defaultLocation: String,
    defaultInvoice: String,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        partName: String,
        description: String,
        qty: Int,
        machineModel: String,
        invoice: String,
        machinePhotoUri: String,
        oldPartPhotoUri: String,
        phone: String,
        location: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var partName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var qty by remember { mutableIntStateOf(1) }
    var machineModel by remember { mutableStateOf("") }
    var invoice by remember { mutableStateOf(defaultInvoice) }
    var machinePhotoUri by remember { mutableStateOf("") }
    var oldPartPhotoUri by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(defaultPhone) }
    var location by remember { mutableStateOf(defaultLocation) }

    val canSubmit = partName.trim().length >= 2 &&
        description.trim().length >= 5 &&
        phone.filter(Char::isDigit).length >= 9 &&
        location.trim().length >= 2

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
                if (isSw) "Omba Kipuri Kisicho Kwenye Orodha" else "Request Custom / Unlisted Part",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                if (isSw) {
                    "Tuma jina, maelezo na picha za mashine na kipuri cha zamani tupate jibu sahihi mara ya kwanza."
                } else {
                    "Share the part name, description, and photos of your machine and old part so we quote right the first time."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = partName,
                onValueChange = { partName = it },
                label = { Text(if (isSw) "Jina la Kipuri *" else "Part Name *") },
                placeholder = { Text(if (isSw) "mf. Motor ya kugeuza 220V" else "e.g. 220V Egg Turner Gear") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("custom_part_name"),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(if (isSw) "Maelezo (ukubwa, volt, tatizo) *" else "Description (size, voltage, socket, issue) *") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("custom_part_description"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isSw) "Idadi" else "Quantity", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { qty = (qty - 1).coerceAtLeast(1) }, enabled = qty > 1) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                    }
                    Text("$qty", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 12.dp))
                    IconButton(onClick = { qty = (qty + 1).coerceAtMost(500) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                    }
                }
            }
            OutlinedTextField(
                value = machineModel,
                onValueChange = { machineModel = it },
                label = { Text(if (isSw) "Aina / Model ya Mashine" else "Machine Brand / Model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            PhotoAttachBox(
                label = if (isSw) "Picha ya Mashine (mbele / lebo)" else "Machine Picture (front or label)",
                photoUri = machinePhotoUri,
                tagPrefix = "custom_machine_photo",
                isSw = isSw,
                onPhotoSelected = { machinePhotoUri = it },
            )
            PhotoAttachBox(
                label = if (isSw) "Picha ya Kipuri cha Zamani" else "Old / Broken Part Picture",
                photoUri = oldPartPhotoUri,
                tagPrefix = "custom_part_photo",
                isSw = isSw,
                onPhotoSelected = { oldPartPhotoUri = it },
            )
            OutlinedTextField(
                value = invoice,
                onValueChange = { invoice = it.uppercase() },
                label = { Text(if (isSw) "Namba ya Ankara (si lazima)" else "Machine Invoice (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(if (isSw) "Simu / WhatsApp *" else "Phone / WhatsApp *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(if (isSw) "Mji / Eneo *" else "Delivery Town / Area *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onSubmit(partName, description, qty, machineModel, invoice, machinePhotoUri, oldPartPhotoUri, phone, location)
                },
                enabled = canSubmit,
                colors = FarmButtons.primary(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("custom_part_submit"),
            ) {
                Text(
                    if (isSw) "Tuma Ombi la Kipuri" else "Submit Part Request",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TradeInUpgradeSheet(
    defaultPhone: String,
    defaultLocation: String,
    defaultInvoice: String,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        oldBrandModel: String,
        capacityEggs: Int,
        condition: String,
        expectedValueKsh: Int,
        upgradeNotes: String,
        machinePhotoUri: String,
        invoice: String,
        phone: String,
        location: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val conditions = listOf("EXCELLENT", "GOOD", "NEEDS_REPAIR", "SCRAP")
    var brandModel by remember { mutableStateOf("") }
    var capacityInput by remember { mutableStateOf("") }
    var selectedCondition by remember { mutableStateOf("GOOD") }
    var expectedValueInput by remember { mutableStateOf("") }
    var upgradeNotes by remember { mutableStateOf("") }
    var machinePhotoUri by remember { mutableStateOf("") }
    var invoice by remember { mutableStateOf(defaultInvoice) }
    var phone by remember { mutableStateOf(defaultPhone) }
    var location by remember { mutableStateOf(defaultLocation) }

    val canSubmit = brandModel.trim().length >= 2 &&
        (capacityInput.toIntOrNull() ?: 0) >= 1 &&
        phone.filter(Char::isDigit).length >= 9 &&
        location.trim().length >= 2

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
                if (isSw) "Uza / Boresha Mashine ya Zamani" else "Sell / Upgrade Old Incubator",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                if (isSw) {
                    "Weka taarifa za mashine yako ya zamani na picha yake tupime thamani ya kubadilisha."
                } else {
                    "Tell us about your current incubator and add a clear photo for a fast trade-in or upgrade offer."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = brandModel,
                onValueChange = { brandModel = it },
                label = { Text(if (isSw) "Aina / Jina la Mashine *" else "Old Incubator Brand / Model *") },
                placeholder = { Text("e.g. Cabinet 96-Egg Solar") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tradein_brand_input"),
            )
            OutlinedTextField(
                value = capacityInput,
                onValueChange = { capacityInput = it.filter(Char::isDigit) },
                label = { Text(if (isSw) "Uwezo wa Mayai (idadi) *" else "Egg Capacity *") },
                placeholder = { Text("e.g. 96") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tradein_capacity_input"),
            )
            Text(if (isSw) "Hali ya Mashine" else "Condition", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                conditions.forEach { cond ->
                    FilterChip(
                        selected = selectedCondition == cond,
                        onClick = { selectedCondition = cond },
                        label = { Text(cond.replace('_', ' ')) },
                        colors = FarmButtons.filterChipColors(),
                    )
                }
            }
            OutlinedTextField(
                value = expectedValueInput,
                onValueChange = { expectedValueInput = it.filter(Char::isDigit) },
                label = { Text(if (isSw) "Bei Unayotarajia (KSh, si lazima)" else "Expected Trade-In Value (KSh, optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            PhotoAttachBox(
                label = if (isSw) "Picha ya Mashine ya Zamani" else "Photo of Old Incubator",
                photoUri = machinePhotoUri,
                tagPrefix = "tradein_photo",
                isSw = isSw,
                onPhotoSelected = { machinePhotoUri = it },
            )
            OutlinedTextField(
                value = upgradeNotes,
                onValueChange = { upgradeNotes = it },
                label = { Text(if (isSw) "Mashine unayotaka / Kasoro zilizopo" else "Target upgrade size / known faults") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = invoice,
                onValueChange = { invoice = it.uppercase() },
                label = { Text(if (isSw) "Ankara ya awali (si lazima)" else "Previous Invoice (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(if (isSw) "Simu / WhatsApp *" else "Phone / WhatsApp *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(if (isSw) "Kaunti / Mji *" else "County / Town *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onSubmit(
                        brandModel,
                        capacityInput.toIntOrNull() ?: 0,
                        selectedCondition,
                        expectedValueInput.toIntOrNull() ?: 0,
                        upgradeNotes,
                        machinePhotoUri,
                        invoice,
                        phone,
                        location,
                    )
                },
                enabled = canSubmit,
                colors = FarmButtons.primary(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("tradein_submit"),
            ) {
                Text(
                    if (isSw) "Tuma Ombi la Kubadilisha" else "Submit Trade-In Request",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShopConnectionSheet(
    session: ShopSessionUiState,
    defaultPhone: String,
    defaultInvoice: String,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onRequestOtp: (phone: String) -> Unit,
    onVerifyOtp: (phone: String, code: String, displayName: String, county: String) -> Unit,
    onResetOtp: () -> Unit,
    onDisconnect: () -> Unit,
    onRefreshProducts: () -> Unit,
    onRefreshOrders: () -> Unit,
    wiringChecks: List<WiringCheckResult> = emptyList(),
    isRunningWiringTest: Boolean = false,
    onRunWiringTest: (String) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val serverUrl = session.tunnelUrl.ifBlank { com.example.data.remote.ExternalApiConfig.DEFAULT_BASE_URL }
    var phone by remember(session.customerPhone, session.otpSentToPhone, defaultPhone) {
        mutableStateOf(session.customerPhone.ifBlank { session.otpSentToPhone.ifBlank { defaultPhone } })
    }
    var displayName by remember(session.customerName) { mutableStateOf(session.customerName) }
    var county by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    val awaitingOtp = session.otpChallengeId.isNotBlank() && !session.isConnected

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (session.isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                    contentDescription = null,
                    tint = if (session.isConnected) SvTheme.colors.positive else SvTheme.colors.accentText,
                )
                Text(
                    if (isSw) "Uthibitisho wa WhatsApp (Django)" else "WhatsApp Verification (Django)",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }

            if (session.isConnected) {
                Surface(
                    color = SvTheme.colors.positiveContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            session.customerName.ifBlank { if (isSw) "Akaunti imethibitishwa" else "Verified on Django" },
                            style = MaterialTheme.typography.titleSmall,
                            color = SvTheme.colors.positive,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            buildString {
                                append(session.customerPhone)
                                if (session.verifiedInvoice.isNotBlank()) append(" • Inv: ${session.verifiedInvoice}")
                                if (session.daysUntilExpiry > 0) {
                                    append(" • ")
                                    append(if (isSw) "Siku ${session.daysUntilExpiry} zimebaki" else "Expires in ${session.daysUntilExpiry}d")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (session.statusMsg.isNotBlank()) {
                            Text(session.statusMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onRefreshProducts(); onDismiss() },
                        colors = FarmButtons.primary(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(if (isSw) "Pakua Bidhaa" else "Sync Poultry")
                    }
                    OutlinedButton(
                        onClick = { onRefreshOrders(); onDismiss() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(if (isSw) "Kagua Oda" else "Check Orders")
                    }
                }
                TextButton(
                    onClick = { onDisconnect(); onDismiss() },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(if (isSw) "Ondoka kwenye duka" else "Disconnect", color = SvTheme.colors.alert)
                }
            } else if (session.isSessionExpired) {
                Surface(
                    color = SvTheme.colors.alertContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isSw) {
                            "Uthibitisho wa mwezi umekwisha. Tafadhali thibitisha tena kwa msimbo wa WhatsApp."
                        } else {
                            "Your monthly verification has expired. Please re-verify with a new WhatsApp code."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SvTheme.colors.alert,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                enabled = !awaitingOtp,
                label = { Text(if (isSw) "Namba ya WhatsApp" else "WhatsApp Phone Number") },
                placeholder = { Text("+254712345678") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("shop_login_phone"),
            )

            if (awaitingOtp) {
                OutlinedTextField(
                    value = otpCode,
                    onValueChange = { if (it.length <= 8) otpCode = it.filter(Char::isDigit) },
                    label = { Text(if (isSw) "Msimbo wa WhatsApp (OTP)" else "WhatsApp Verification Code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shop_login_otp"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(if (isSw) "Jina (mpya)" else "Full Name (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("shop_register_name"),
                    )
                    OutlinedTextField(
                        value = county,
                        onValueChange = { county = it },
                        label = { Text(if (isSw) "Kaunti (mpya)" else "County (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("shop_register_county"),
                    )
                }
            }

            if (session.statusMsg.isNotBlank() && !session.isConnected) {
                Text(
                    text = session.statusMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (!session.isConnected) {
                Text(
                    if (isSw) {
                        "Akaunti mpya na za zamani zinathibitishwa kwenye seva ya Django na hudumu siku 30."
                    } else {
                        "New and existing accounts are verified on Django and renew every 30 days."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (awaitingOtp) {
                Button(
                    onClick = {
                        onVerifyOtp(phone, otpCode, displayName, county)
                        otpCode = ""
                    },
                    enabled = otpCode.length >= 4 && !session.isOtpBusy,
                    colors = FarmButtons.primary(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("shop_verify_otp_submit"),
                ) {
                    if (session.isOtpBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isSw) "Thibitisha & Ingia" else "Verify Code & Connect", fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { onResetOtp(); otpCode = "" }) {
                        Text(if (isSw) "Badili Namba" else "Change Number")
                    }
                    TextButton(
                        onClick = { onRequestOtp(phone) },
                        enabled = !session.isOtpBusy,
                    ) {
                        Text(if (isSw) "Tuma Tena" else "Resend Code")
                    }
                }
            } else {
                Button(
                    onClick = { onRequestOtp(phone) },
                    enabled = phone.filter(Char::isDigit).length >= 9 && !session.isOtpBusy,
                    colors = FarmButtons.primary(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("shop_request_otp_submit"),
                ) {
                    if (session.isOtpBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isSw) "Tuma Msimbo wa WhatsApp" else "Send WhatsApp Code", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = { onRunWiringTest(serverUrl) },
                enabled = serverUrl.startsWith("http") && !isRunningWiringTest,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("shop_test_wiring_button"),
            ) {
                if (isRunningWiringTest) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isRunningWiringTest) {
                        if (isSw) "Inakagua API..." else "Testing Endpoints..."
                    } else {
                        if (isSw) "Jaribu Muunganisho wa Django" else "Test Django Wiring"
                    },
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (wiringChecks.isNotEmpty()) {
                DjangoWiringResultsCard(checks = wiringChecks)
            }
        }
    }
}

@Composable
internal fun DjangoWiringResultsCard(checks: List<WiringCheckResult>) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("django_wiring_results_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val okCount = checks.count { it.ok }
            Text(
                text = "Endpoint Diagnostics ($okCount/${checks.size} OK)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
            checks.forEach { check ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = if (check.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = if (check.ok) "OK" else "Failed",
                        tint = if (check.ok) SvTheme.colors.positive else SvTheme.colors.alert,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${check.label} (${check.endpoint})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = buildString {
                                append(check.detail)
                                if (check.latencyMs > 0L) append(" • ${check.latencyMs} ms")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (check.ok) SvTheme.colors.positive else SvTheme.colors.alert,
                        )
                    }
                }
            }
        }
    }
}

