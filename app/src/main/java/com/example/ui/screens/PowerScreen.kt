package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.KplcRegions
import com.example.data.local.KplcNoticeEntity
import com.example.data.local.PowerLogEntity
import com.example.data.remote.DjangoKplcRegionItemDto
import com.example.power.DevicePowerState
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.LightAlert
import com.example.ui.theme.SvNavy
import com.example.ui.theme.SvTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PowerScreen(
    powerState: DevicePowerState,
    powerLogs: List<PowerLogEntity>,
    kplcNotices: List<KplcNoticeEntity>,
    selectedRegionName: String,
    defaultCounty: String,
    onSelectKplcRegion: (String) -> Unit,
    onRefreshSensor: () -> Unit,
    onLogDeviceSnapshot: () -> Unit,
    onLogScheduledKplcCut: (region: String, town: String, durationMinutes: Int, windowLabel: String, backupPlan: String) -> Unit,
    onToggleResolved: (PowerLogEntity) -> Unit,
    remoteKplcRegions: List<DjangoKplcRegionItemDto> = emptyList(),
    isRefreshing: Boolean = false,
    onRefreshOutages: (String?) -> Unit = {},
) {
    val s = LocalAppStrings.current
    val c = SvTheme.colors
    val context = LocalContext.current
    var showKplcCutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshOutages(selectedRegionName.takeIf { it.isNotBlank() })
    }

    val activeRegion = remember(selectedRegionName, defaultCounty) {
        if (selectedRegionName.isNotBlank()) {
            KplcRegions.byName(selectedRegionName)
        } else {
            KplcRegions.matchFromLocation(defaultCounty) ?: KplcRegions.all.first()
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            onRefreshSensor()
            onRefreshOutages(activeRegion.name)
        },
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = s.powerTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = s.powerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 1. Live phone power status card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    if (powerState.onExternalPower) {
                                        listOf(c.headerBg, c.headerBgEnd)
                                    } else {
                                        listOf(LightAlert, Color(0xFF7F1D1D))
                                    }
                                )
                            )
                            .padding(18.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = if (powerState.onExternalPower) s.mainsOn else s.disconnectedAlert,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${powerState.powerSourceLabel} • Battery ${powerState.batteryPct}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshSensor,
                                    modifier = Modifier.testTag("power_refresh_button"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = Color.White)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onLogDeviceSnapshot,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = if (powerState.onExternalPower) SvNavy else LightAlert,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("power_snapshot_button"),
                                ) {
                                    Text(s.savePowerCheck, style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = { showKplcCutDialog = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("power_report_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.logScheduledCut, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Daily KPLC Scheduled Outage Region Card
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
                            s.kplcCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = s.kplcCardBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Text(
                            s.kplcRegionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (remoteKplcRegions.isNotEmpty()) {
                                remoteKplcRegions.forEach { region ->
                                    val label = region.name.ifBlank { region.id }
                                    val selected = label.equals(selectedRegionName, ignoreCase = true) ||
                                        region.id.equals(selectedRegionName, ignoreCase = true) ||
                                        (selectedRegionName.isBlank() && label.equals(activeRegion.name, ignoreCase = true))
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onSelectKplcRegion(label)
                                            onRefreshOutages(region.id.ifBlank { label })
                                        },
                                        label = { Text(label) },
                                        colors = FarmButtons.filterChipColors(),
                                    )
                                }
                            } else {
                                KplcRegions.all.forEach { region ->
                                    FilterChip(
                                        selected = region.name == activeRegion.name,
                                        onClick = {
                                            onSelectKplcRegion(region.name)
                                            onRefreshOutages(region.name)
                                        },
                                        label = { Text(region.name) },
                                        colors = FarmButtons.filterChipColors(),
                                    )
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = activeRegion.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = activeRegion.majorTowns,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeRegion.officialUrl)))
                                    }
                                },
                                colors = FarmButtons.primary(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("power_open_kplc_official"),
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.kplcOpenOfficial, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeRegion.trackerUrl)))
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("power_open_kplc_tracker"),
                            ) {
                                Text(s.kplcOpenTracker, maxLines = 1)
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = s.kplcNoApiNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }

            // 2b. Synced Regional KPLC Disruption Notices (from live /kplc/interruptions or PDF upload)
            val regionNotices = kplcNotices.filter {
                val rKey = activeRegion.name.lowercase()
                val nRegion = it.region.lowercase()
                nRegion == rKey ||
                    nRegion == rKey.replace(' ', '_') ||
                    rKey.contains(nRegion) ||
                    (defaultCounty.isNotBlank() && it.county.equals(defaultCounty, ignoreCase = true))
            }
            if (regionNotices.isNotEmpty()) {
                item {
                    Text(
                        text = "Scheduled Disruptions — ${activeRegion.name} (${regionNotices.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                items(regionNotices, key = { "notice_${it.id}" }) { notice ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = c.alertContainer),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${notice.area} • ${notice.disruptionDate}",
                                style = MaterialTheme.typography.titleSmall,
                                color = c.alert,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Time: ${notice.timeWindow}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (notice.affectedLocations.isNotBlank()) {
                                Text(
                                    text = "Affected: ${notice.affectedLocations}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (notice.adviceNote.isNotBlank()) {
                                Text(
                                    text = notice.adviceNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Simple backup heat tips
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(s.backupTipsTitle, style = MaterialTheme.typography.titleMedium)
                        BackupTipRow("0–30 min", "Keep the incubator door closed to hold heat.")
                        BackupTipRow("30 min–2 hrs", "Turn on solar battery or inverter backup.")
                        BackupTipRow("2+ hrs", "Put towel-wrapped warm water bottles (45°C) inside.")
                    }
                }
            }

            item {
                Text(
                    text = "${s.historyTitle} (${powerLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            if (powerLogs.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = s.noOutagesYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }
            } else {
                items(powerLogs, key = { it.id }) { log ->
                    PowerLogCard(log = log, onToggleResolved = { onToggleResolved(log) })
                }
            }
        }
    }

    if (showKplcCutDialog) {
        ScheduleKplcCutDialog(
            regionName = activeRegion.name,
            defaultTown = defaultCounty,
            onDismiss = { showKplcCutDialog = false },
            onSubmit = { town, duration, window, backup ->
                onLogScheduledKplcCut(activeRegion.name, town, duration, window, backup)
                showKplcCutDialog = false
            },
        )
    }
}

@Composable
private fun BackupTipRow(window: String, advice: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = window,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = advice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PowerLogCard(
    log: PowerLogEntity,
    onToggleResolved: () -> Unit,
) {
    val c = SvTheme.colors
    val badgeBg = when {
        log.resolved -> c.positiveContainer
        log.severity == "CRITICAL" || log.severity == "HIGH" -> c.alertContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val badgeTint = when {
        log.resolved -> c.positive
        log.severity == "CRITICAL" || log.severity == "HIGH" -> c.alert
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val sourceLabel = when (log.source) {
        "KPLC_SCHEDULED" -> "KPLC Schedule"
        "DEVICE_SENSOR" -> "Phone Monitor"
        else -> "Farmer Note"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleResolved),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (log.resolved) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(log.area, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(
                        text = if (log.resolved) "DONE" else sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeTint,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "${log.durationMinutes} min • Backup: ${log.backupUsed}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(log.adviceNote, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = HatchHelpers.formatTimestamp(log.createdAtMs) + if (log.synced) " • Synced" else " • Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScheduleKplcCutDialog(
    regionName: String,
    defaultTown: String,
    onDismiss: () -> Unit,
    onSubmit: (town: String, durationMinutes: Int, windowLabel: String, backupPlan: String) -> Unit,
) {
    val s = LocalAppStrings.current
    var town by remember { mutableStateOf(defaultTown.ifBlank { regionName }) }
    var windowLabel by remember { mutableStateOf("Tomorrow 9:00 AM - 5:00 PM") }
    var durationText by remember { mutableStateOf("480") }
    var backupPlan by remember { mutableStateOf("Solar Battery / Warm Water") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${s.logScheduledCut} ($regionName)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = town,
                    onValueChange = { town = it },
                    label = { Text(s.countyLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = windowLabel,
                    onValueChange = { windowLabel = it },
                    label = { Text("Date & Time (from KPLC PDF)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit) },
                    label = { Text("Minutes off") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = backupPlan,
                    onValueChange = { backupPlan = it },
                    label = { Text("Backup plan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(town, durationText.toIntOrNull() ?: 240, windowLabel, backupPlan)
                },
                colors = FarmButtons.danger(),
            ) {
                Text(s.savePowerCheck)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.closeGuide) }
        },
    )
}
