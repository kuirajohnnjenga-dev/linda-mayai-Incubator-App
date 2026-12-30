package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.RepairRequestEntity
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvTheme

@Composable
fun RepairScreen(
    defaultInvoice: String,
    whatsappPhone: String,
    repairs: List<RepairRequestEntity>,
    onBack: () -> Unit,
    onSubmitRepair: (invoice: String, issue: String, description: String, mediaType: String, localUri: String) -> Unit,
    onDeleteRepair: (String) -> Unit,
) {
    BackHandler { onBack() }

    val s = LocalAppStrings.current
    val c = SvTheme.colors
    val context = LocalContext.current

    val issueOptions = remember(s.lang) {
        if (s.lang == AppLanguage.SW) {
            listOf(
                "Joto / Heater",
                "Unyevu / Maji",
                "Motor ya kugeuza",
                "Feni (Fan)",
                "Kioo / Controller",
                "Umeme / Chaja",
                "Nyingine",
            )
        } else {
            listOf(
                "Heater / Temp",
                "Humidity / Water",
                "Egg Turner Motor",
                "Fan",
                "Display / Controller",
                "Power / Charger",
                "Other",
            )
        }
    }

    var invoiceInput by remember(defaultInvoice) { mutableStateOf(defaultInvoice) }
    var selectedIssue by remember(issueOptions) { mutableStateOf(issueOptions.first()) }
    var descriptionInput by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedMediaType by remember { mutableStateOf("NONE") }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            val mime = context.contentResolver.getType(uri).orEmpty()
            pickedMediaType = if (mime.startsWith("video/")) "VIDEO" else "PHOTO"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Simple top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.headerBg)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("repair_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.repairTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                Text(
                    text = s.repairSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 2,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = invoiceInput,
                            onValueChange = { invoiceInput = it.uppercase() },
                            label = { Text(s.invoiceLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("repair_invoice_input"),
                        )

                        Text(
                            text = s.whatNotWorking,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("repair_description_input"),
                        )

                        // Photo or short 1-min video picker (zero extra permissions)
                        OutlinedButton(
                            onClick = {
                                mediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("repair_attach_media_button"),
                        ) {
                            Icon(
                                imageVector = if (pickedMediaType == "VIDEO") Icons.Rounded.Videocam else Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (pickedUri == null) s.attachMediaBtn else "${pickedMediaType} selected (change)",
                            )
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        } else if (pickedUri != null && pickedMediaType == "VIDEO") {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.Videocam,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Video attached on phone. Tap Send to Support after saving.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }

                        val canSubmitRepair = invoiceInput.trim().length >= 4 && descriptionInput.trim().isNotBlank()
                        Button(
                            onClick = {
                                onSubmitRepair(
                                    invoiceInput,
                                    selectedIssue,
                                    descriptionInput,
                                    pickedMediaType,
                                    pickedUri?.toString().orEmpty(),
                                )
                                descriptionInput = ""
                                pickedUri = null
                                pickedMediaType = "NONE"
                            },
                            enabled = canSubmitRepair,
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("repair_submit_button"),
                        ) {
                            Text(s.submitRepairBtn, style = MaterialTheme.typography.titleSmall)
                        }
                        if (!canSubmitRepair) {
                            Text(
                                text = if (s.lang == AppLanguage.SW) {
                                    "Weka namba ya invoice na maelezo ya tatizo kuwasha kitufe."
                                } else {
                                    "Add your invoice number and problem description to enable Save."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (repairs.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                Icons.Rounded.Build,
                                contentDescription = null,
                                tint = c.accentText,
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(s.noRepairsYet, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            } else {
                items(repairs, key = { it.id }) { repair ->
                    RepairHistoryCard(
                        repair = repair,
                        shareLabel = s.sendWhatsAppSupport,
                        onShare = {
                            val summary = buildString {
                                append("Incubator Repair Request\n")
                                append("Invoice: ${repair.invoiceNumber}\n")
                                if (whatsappPhone.isNotBlank()) append("WhatsApp: $whatsappPhone\n")
                                append("Problem: ${repair.issueCategory}\n")
                                append("When it started: ${repair.startedDescription}\n")
                                append("Media: ${repair.mediaType}")
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                val parsed = if (repair.localUri.isNotBlank()) {
                                    runCatching { Uri.parse(repair.localUri) }.getOrNull()
                                } else {
                                    null
                                }
                                if (parsed != null && repair.mediaType != "NONE") {
                                    type = if (repair.mediaType == "VIDEO") "video/*" else "image/*"
                                    putExtra(Intent.EXTRA_STREAM, parsed)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                } else {
                                    type = "text/plain"
                                }
                                putExtra(Intent.EXTRA_SUBJECT, "Repair Request • ${repair.invoiceNumber}")
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, s.sendWhatsAppSupport))
                            }
                        },
                        onDelete = { onDeleteRepair(repair.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RepairHistoryCard(
    repair: RepairRequestEntity,
    shareLabel: String,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = SvTheme.colors
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = repair.issueCategory,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Invoice: ${repair.invoiceNumber} • ${if (repair.synced) "Synced" else "Offline"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = if (repair.requestStatus == "FIXED") c.positiveContainer else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Text(
                        text = repair.requestStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (repair.requestStatus == "FIXED") c.positive else MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = repair.startedDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(shareLabel)
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete repair request",
                        tint = c.alert,
                    )
                }
            }
        }
    }
}
