package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.OfflineFarmAuth
import com.example.data.BirdSchedule
import com.example.data.BirdSchedules
import com.example.data.local.BatchEntity
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvNavy
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltOrange

@Composable
fun BatchesScreen(
    batches: List<BatchEntity>,
    focusedBatchId: String,
    selectedBatch: BatchEntity?,
    showCreateSheet: Boolean,
    onShowCreateSheet: (Boolean) -> Unit,
    onSelectBatch: (BatchEntity?) -> Unit,
    onFocusBatch: (String) -> Unit,
    onConfirmLockdown: (BatchEntity) -> Unit,
    onCreateBatch: (String, String, Int, String, Int, String, Boolean) -> Unit,
    onToggleMilestone: (BatchEntity, Int) -> Unit,
    onUpdateHatchStatus: (BatchEntity, String, Int, String) -> Unit,
    onUpdateBatchParameters: (BatchEntity, String, Int, String, String, Boolean) -> Unit,
    onUpdateBatchNotes: (BatchEntity, String) -> Unit,
    onConfirmMilestone: (BatchEntity, Int, String) -> Unit,
    onAskAiForBatch: (BatchEntity) -> Unit,
    onDeleteBatch: (String) -> Unit,
) {
    val s = LocalAppStrings.current
    var preselectedBreedId by remember { mutableStateOf(BirdSchedules.all.first().id) }

    if (selectedBatch != null) {
        BackHandler { onSelectBatch(null) }
        BatchDetailView(
            batch = selectedBatch,
            isFocused = selectedBatch.id == focusedBatchId,
            onBack = { onSelectBatch(null) },
            onFocusBatch = { onFocusBatch(selectedBatch.id) },
            onConfirmLockdown = { onConfirmLockdown(selectedBatch) },
            onConfirmMilestone = { day, title -> onConfirmMilestone(selectedBatch, day, title) },
            onAskAi = { onAskAiForBatch(selectedBatch) },
            onToggleMilestone = { day -> onToggleMilestone(selectedBatch, day) },
            onMarkHatched = { count, notes -> onUpdateHatchStatus(selectedBatch, "HATCHED", count, notes) },
            onSaveParameters = { name, eggs, machine, notes, reminders ->
                onUpdateBatchParameters(selectedBatch, name, eggs, machine, notes, reminders)
            },
            onSaveNotes = { notes -> onUpdateBatchNotes(selectedBatch, notes) },
            onDeleteConfirmed = {
                onDeleteBatch(selectedBatch.id)
                onSelectBatch(null)
            },
        )
        return
    }

    var filterCategory by remember { mutableStateOf("ALL") }
    val filteredSchedules = remember(filterCategory) {
        if (filterCategory == "ALL") BirdSchedules.all
        else BirdSchedules.all.filter { it.categoryTag == filterCategory }
    }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = s.batchesTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = s.batchesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (batches.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                s.noBatchesYet,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                s.noBatchesBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(batches, key = { it.id }) { batch ->
                    BatchSummaryRowCard(
                        batch = batch,
                        isFocused = batch.id == focusedBatchId,
                        onFocus = { onFocusBatch(batch.id) },
                        onClick = { onSelectBatch(batch) },
                    )
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (s.lang == AppLanguage.SW) "Aina za Kuku & Ndege Kenya" else "Kenyan Poultry Breeds",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BirdSchedules.categories.forEach { cat ->
                        FilterChip(
                            selected = filterCategory == cat,
                            onClick = { filterCategory = cat },
                            label = { Text(if (cat == "ALL") s.allBatches else cat) },
                            colors = FarmButtons.filterChipColors(),
                        )
                    }
                }
            }

            items(filteredSchedules, key = { "sched_${it.id}" }) { schedule ->
                SchedulePreviewCard(
                    schedule = schedule,
                    onStart = {
                        preselectedBreedId = schedule.id
                        onShowCreateSheet(true)
                    },
                )
            }
        }

        FloatingActionButton(
            onClick = { onShowCreateSheet(true) },
            containerColor = SvVoltOrange,
            contentColor = SvNavy,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("batches_add_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_batch))
        }
    }

    if (showCreateSheet) {
        CreateBatchSheet(
            initialSpeciesId = preselectedBreedId,
            onDismiss = { onShowCreateSheet(false) },
            onSave = { name, speciesId, eggs, machine, daysAgo, notes, reminders ->
                onCreateBatch(name, speciesId, eggs, machine, daysAgo, notes, reminders)
                onShowCreateSheet(false)
            },
        )
    }
}

@Composable
fun BatchSummaryRowCard(
    batch: BatchEntity,
    isFocused: Boolean = false,
    onFocus: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val c = SvTheme.colors
    val dayNum = HatchHelpers.currentDayNumber(batch)
    val remaining = HatchHelpers.daysRemaining(batch)
    val isHatched = batch.currentStatus == "HATCHED"
    val isLockdown = !isHatched && (batch.currentStatus == "LOCKDOWN" || dayNum >= batch.lockdownDay)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isFocused) 4.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("batch_card_${batch.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isLockdown) c.alertContainer else MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "D$dayNum",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isLockdown) c.alert else MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        batch.batchName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${batch.speciesName} • ${batch.eggCount} eggs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = if (isLockdown) c.alertContainer else c.positiveContainer,
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Text(
                        text = when {
                            isHatched -> "${batch.hatchedCount} hatched"
                            remaining == 0 -> s.hatchDayToday
                            else -> "${remaining}d"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLockdown) c.alert else c.positive,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { HatchHelpers.progressFraction(batch) },
                color = if (isLockdown) c.alert else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
            )
            if (onFocus != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isFocused) "Showing on Home" else if (batch.synced) "Synced" else "Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFocused) c.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!isFocused) {
                        OutlinedButton(
                            onClick = onFocus,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Show on Home")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchedulePreviewCard(
    schedule: BirdSchedule,
    onStart: () -> Unit,
) {
    val c = SvTheme.colors
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onStart),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${schedule.totalDays}d",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        schedule.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(99.dp),
                    ) {
                        Text(
                            text = schedule.purposeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Text(
                    text = "${schedule.targetTempC}°C • ${schedule.targetHumidityPct}% → Day ${schedule.lockdownDay}: ${schedule.lockdownHumidityPct}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.accentText,
                )
                Text(
                    text = schedule.kenyaNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BatchDetailView(
    batch: BatchEntity,
    isFocused: Boolean,
    onBack: () -> Unit,
    onFocusBatch: () -> Unit,
    onConfirmLockdown: () -> Unit,
    onConfirmMilestone: (Int, String) -> Unit,
    onAskAi: () -> Unit,
    onToggleMilestone: (Int) -> Unit,
    onMarkHatched: (Int, String) -> Unit,
    onSaveParameters: (String, Int, String, String, Boolean) -> Unit,
    onSaveNotes: (String) -> Unit,
    onDeleteConfirmed: () -> Unit,
) {
    val s = LocalAppStrings.current
    val c = SvTheme.colors
    val isSw = s.lang == AppLanguage.SW
    val context = LocalContext.current
    val schedule = BirdSchedules.byId(batch.speciesId)
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val dayNum = HatchHelpers.currentDayNumber(batch, nowMs)
    val doneSet = HatchHelpers.completedMilestoneSet(batch)
    var hatchedInput by remember(batch.id, batch.hatchedCount, batch.eggCount) {
        mutableStateOf(if (batch.hatchedCount > 0) batch.hatchedCount.toString() else batch.eggCount.toString())
    }
    var notesInput by remember(batch.id, batch.notes) { mutableStateOf(batch.notes) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var pendingMilestoneConfirm by remember { mutableStateOf<com.example.data.IncubationMilestone?>(null) }

    val dueImportant = HatchHelpers.dueUnconfirmedImportantMilestones(batch, schedule, nowMs)
    val nextImportant = HatchHelpers.nextImportantMilestone(batch, schedule, nowMs)
    val notesChanged = notesInput.trim() != batch.notes.trim()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.headerBg)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("batch_detail_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(batch.batchName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    "${batch.speciesName} • ${batch.eggCount} ${if (isSw) "mayai" else "eggs"} • ${batch.machineLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
            IconButton(onClick = { showEditSheet = true }, modifier = Modifier.testTag("batch_detail_edit")) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = if (isSw) "Hariri kundi" else "Edit batch",
                    tint = Color.White,
                )
            }
            IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.testTag("batch_detail_delete")) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete batch", tint = Color.White)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (dueImportant.isNotEmpty()) {
                items(dueImportant, key = { "alarm_${it.dayNumber}" }) { urgent ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = c.alertContainer),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_detail_alarm_card_${urgent.dayNumber}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isSw) {
                                    "ALAMU INAENDELEA • Siku ${urgent.dayNumber}: ${urgent.title}"
                                } else {
                                    "ALARM ACTIVE • Day ${urgent.dayNumber}: ${urgent.title}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = c.alert,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isSw) {
                                    "${urgent.instruction}\nAlamu itajirudia kila saa hadi uthibitishe."
                                } else {
                                    "${urgent.instruction}\nThis alarm repeats every hour until you confirm completion."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.onAlertContainer,
                            )
                            Button(
                                onClick = { pendingMilestoneConfirm = urgent },
                                colors = FarmButtons.danger(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("batch_detail_confirm_alarm_${urgent.dayNumber}"),
                            ) {
                                Text(
                                    text = if (isSw) "Thibitisha & Zima Alamu" else "Confirm Done & Stop Alarm",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            if (nextImportant != null) {
                item {
                    val remainingMs = HatchHelpers.milestoneTriggerTimeMs(batch, nextImportant.dayNumber) - nowMs
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_detail_countdown_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (isSw) {
                                    "KIPIMA MUDA • Siku Muhimu Inayofuata"
                                } else {
                                    "COUNTDOWN • Next Important Day"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Day ${nextImportant.dayNumber}: ${nextImportant.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = HatchHelpers.formatCountdown(remainingMs),
                                style = MaterialTheme.typography.headlineMedium,
                                color = SvNavy,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "${HatchHelpers.milestoneDateLabel(batch, nextImportant.dayNumber)} • " +
                                    if (isSw) "Alamu italia hadi uthibitishe" else "Alarm repeats until confirmed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Text(
                                "${s.dayLabel} $dayNum ${s.ofLabel} ${batch.totalDays}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "${s.estHatch}: ${HatchHelpers.expectedHatchDateLabel(batch)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accentText,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { HatchHelpers.progressFraction(batch) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(99.dp)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "${batch.targetTempC}°C",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "${batch.targetHumidityPct}% → ${batch.lockdownHumidityPct}% RH",
                                style = MaterialTheme.typography.titleSmall,
                                color = c.accentText,
                            )
                            Text(
                                if (batch.lockdownConfirmed) s.confirmedFlat else "Lockdown D${batch.lockdownDay}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = schedule.kenyaNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = schedule.turningGuidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { showEditSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("batch_detail_edit_button"),
                            ) {
                                Text(if (isSw) "Hariri Vipimo" else "Edit Parameters")
                            }
                            if (!isFocused) {
                                OutlinedButton(
                                    onClick = onFocusBatch,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Text(if (isSw) "Weka Juu" else "Pin First")
                                }
                            }
                        }
                        Button(
                            onClick = onAskAi,
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("batch_detail_ask_ai_button"),
                        ) {
                            Text(
                                text = if (isSw) "Uliza AI Kuhusu Kundi Hili" else "Ask AI About This Batch",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Dedicated Batch Notes card (editable anytime during incubation)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (isSw) "Maelezo / Kumbukumbu za Kundi" else "Batch Notes",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        )
                        OutlinedTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            label = { Text(if (isSw) "Andika mabadiliko, umeme, au matokeo ya candling" else "Log temperature checks, candling, or observations") },
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_notes_input"),
                        )
                        Button(
                            onClick = { onSaveNotes(notesInput) },
                            enabled = notesChanged,
                            shape = RoundedCornerShape(14.dp),
                            colors = FarmButtons.primary(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("batch_save_notes_button"),
                        ) {
                            Text(if (isSw) "Hifadhi Maelezo" else "Save Notes")
                        }
                    }
                }
            }

            item {
                Text(
                    s.milestoneChecklist,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            items(schedule.milestones, key = { "m_${it.dayNumber}" }) { milestone ->
                val done = doneSet.contains(milestone.dayNumber)
                val isToday = dayNum == milestone.dayNumber
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            done -> c.positiveContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleMilestone(milestone.dayNumber) }
                        .testTag("milestone_day_${milestone.dayNumber}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (done) "Done" else "Mark done",
                            tint = if (done) c.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${s.dayLabel.uppercase()} ${milestone.dayNumber} • ${milestone.category}" + if (isToday) " • TODAY" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                    done -> c.positive
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                milestone.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                milestone.instruction,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    val outcomeReady = hatchedInput.isNotBlank()
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            s.recordHatchResult,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = hatchedInput,
                            onValueChange = { hatchedInput = it.filter(Char::isDigit) },
                            label = { Text("${s.chicksHatched} (${batch.eggCount})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            label = { Text(s.notesLabel) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { onMarkHatched(hatchedInput.toIntOrNull() ?: 0, notesInput) },
                            enabled = outcomeReady,
                            shape = RoundedCornerShape(14.dp),
                            colors = FarmButtons.positive(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("batch_mark_hatched_button"),
                        ) {
                            Text(s.saveOutcome)
                        }
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        EditBatchSheet(
            batch = batch,
            isSw = isSw,
            onDismiss = { showEditSheet = false },
            onSave = { name, eggs, machine, notes, reminders ->
                onSaveParameters(name, eggs, machine, notes, reminders)
                showEditSheet = false
            },
        )
    }

    pendingMilestoneConfirm?.let { milestone ->
        AlertDialog(
            onDismissRequest = { pendingMilestoneConfirm = null },
            title = {
                Text(
                    text = if (isSw) {
                        "Thibitisha Siku ${milestone.dayNumber}"
                    } else {
                        "Confirm Day ${milestone.dayNumber}?"
                    },
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (isSw) {
                        "Je, umefanya \"${milestone.title}\" kwa ${batch.batchName}? Ukithibitisha, alamu ya kila saa itazimwa."
                    } else {
                        "Have you completed \"${milestone.title}\" for ${batch.batchName}?\n\n${milestone.instruction}\n\nConfirming will stop the repeating hourly alarm."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (milestone.dayNumber == batch.lockdownDay) {
                            onConfirmLockdown()
                        } else {
                            onConfirmMilestone(milestone.dayNumber, milestone.title)
                        }
                        pendingMilestoneConfirm = null
                    },
                    colors = FarmButtons.positive(),
                    modifier = Modifier.testTag("batch_detail_dialog_confirm_milestone"),
                ) {
                    Text(if (isSw) "Ndiyo, Thibitisha" else "Yes, Confirmed")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMilestoneConfirm = null }) {
                    Text(if (isSw) "Bado" else "Not Yet")
                }
            },
        )
    }

    if (showDeleteDialog) {
        ConfirmDeleteBatchDialog(
            batch = batch,
            hasPin = OfflineFarmAuth.hasPin(context),
            isSw = isSw,
            onDismiss = { showDeleteDialog = false },
            onVerifyPin = { pin -> OfflineFarmAuth.verifyPin(context, pin) },
            onConfirmDelete = {
                showDeleteDialog = false
                onDeleteConfirmed()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditBatchSheet(
    batch: BatchEntity,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Int, String, String, Boolean) -> Unit,
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var batchName by remember(batch.id) { mutableStateOf(batch.batchName) }
    var eggCountText by remember(batch.id) { mutableStateOf(batch.eggCount.toString()) }
    var machineLabel by remember(batch.id) { mutableStateOf(batch.machineLabel) }
    var notes by remember(batch.id) { mutableStateOf(batch.notes) }
    var remindersEnabled by remember(batch.id) { mutableStateOf(batch.remindersEnabled) }

    val parsedEggs = eggCountText.toIntOrNull() ?: 0
    val canSave = batchName.isNotBlank() && parsedEggs > 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isSw) "Hariri Kundi" else "Edit Batch Parameters",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = batchName,
                onValueChange = { batchName = it },
                label = { Text(s.batchNameHint) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_batch_name_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = eggCountText,
                    onValueChange = { eggCountText = it.filter(Char::isDigit) },
                    label = { Text(s.eggCountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_batch_eggs_input"),
                )
                OutlinedTextField(
                    value = machineLabel,
                    onValueChange = { machineLabel = it },
                    label = { Text(s.machineLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("edit_batch_machine_input"),
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(s.notesLabel) },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_batch_notes_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.offlineAlarmsTitle, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (isSw) "Vikumbusho vya offline kwa kundi hili" else "Offline reminders for this batch",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = remindersEnabled,
                    onCheckedChange = { remindersEnabled = it },
                    modifier = Modifier.testTag("edit_batch_reminders_switch"),
                )
            }

            Button(
                onClick = {
                    onSave(
                        batchName,
                        parsedEggs.coerceAtLeast(1),
                        machineLabel,
                        notes,
                        remindersEnabled,
                    )
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                colors = FarmButtons.primary(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("edit_batch_save_button"),
            ) {
                Text(if (isSw) "Hifadhi Mabadiliko" else "Save Changes", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun ConfirmDeleteBatchDialog(
    batch: BatchEntity,
    hasPin: Boolean,
    isSw: Boolean,
    onDismiss: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onConfirmDelete: () -> Unit,
) {
    var confirmInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val ready = if (hasPin) {
        confirmInput.length >= 4 && confirmInput.all(Char::isDigit)
    } else {
        confirmInput.trim().equals("DELETE", ignoreCase = true) ||
            confirmInput.trim().equals("FUTA", ignoreCase = true)
    }

    val c = SvTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = c.alert,
            )
        },
        title = {
            Text(
                text = if (isSw) "Tahadhari: Futa Kundi?" else "Careful: Delete Batch?",
                color = c.alert,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isSw) {
                        "Unakaribia kufuta \"${batch.batchName}\" (${batch.eggCount} mayai). Hatua hii haiwezi kurudishwa nyuma."
                    } else {
                        "You are about to delete \"${batch.batchName}\" (${batch.eggCount} eggs). This cannot be undone."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = {
                        confirmInput = if (hasPin) it.filter(Char::isDigit).take(6) else it
                        errorMsg = null
                    },
                    label = {
                        Text(
                            if (hasPin) {
                                if (isSw) "Weka PIN yako (4–6)" else "Enter Farm PIN to confirm"
                            } else {
                                if (isSw) "Andika FUTA kuthibitisha" else "Type DELETE to confirm"
                            }
                        )
                    },
                    visualTransformation = if (hasPin) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                    keyboardOptions = if (hasPin) KeyboardOptions(keyboardType = KeyboardType.NumberPassword) else KeyboardOptions.Default,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_batch_confirm_input"),
                )
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = c.alert)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (hasPin) {
                        if (onVerifyPin(confirmInput)) {
                            onConfirmDelete()
                        } else {
                            errorMsg = if (isSw) "PIN si sahihi. Kundi halijafutwa." else "Wrong PIN. Batch was NOT deleted."
                        }
                    } else {
                        onConfirmDelete()
                    }
                },
                enabled = ready,
                colors = FarmButtons.danger(),
                modifier = Modifier.testTag("delete_batch_confirm_button"),
            ) {
                Text(if (isSw) "Futa Kabisa" else "Delete Forever")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isSw) "Ghairi" else "Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateBatchSheet(
    initialSpeciesId: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, Int, String, Boolean) -> Unit,
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSpeciesId by remember(initialSpeciesId) { mutableStateOf(initialSpeciesId) }
    val selectedSchedule = BirdSchedules.byId(selectedSpeciesId)
    var batchName by remember { mutableStateOf("") }
    var eggCountText by remember { mutableStateOf("120") }
    var machineLabel by remember { mutableStateOf("HP-120") }
    var daysAgo by remember { mutableIntStateOf(0) }
    var notes by remember { mutableStateOf("") }
    var remindersEnabled by remember { mutableStateOf(true) }

    val canSave = (eggCountText.toIntOrNull() ?: 0) > 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                s.startNewBatch,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                s.selectBirdLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BirdSchedules.all.forEach { sp ->
                    FilterChip(
                        selected = selectedSpeciesId == sp.id,
                        onClick = { selectedSpeciesId = sp.id },
                        label = { Text("${sp.shortName} (${sp.totalDays}d)") },
                        colors = FarmButtons.filterChipColors(),
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${selectedSchedule.name} • ${selectedSchedule.purposeLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "${selectedSchedule.targetTempC}°C • ${selectedSchedule.targetHumidityPct}% → Day ${selectedSchedule.lockdownDay}: ${selectedSchedule.lockdownHumidityPct}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = selectedSchedule.kenyaNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }

            OutlinedTextField(
                value = batchName,
                onValueChange = { batchName = it },
                label = { Text(s.batchNameHint) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_batch_name_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = eggCountText,
                    onValueChange = { eggCountText = it.filter(Char::isDigit) },
                    label = { Text(s.eggCountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = machineLabel,
                    onValueChange = { machineLabel = it },
                    label = { Text(s.machineLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.startedDaysAgo, style = MaterialTheme.typography.labelLarge)
                    Text("${s.dayLabel} ${daysAgo + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { if (daysAgo > 0) daysAgo-- },
                        enabled = daysAgo > 0,
                        modifier = Modifier.height(48.dp),
                    ) { Text("-") }
                    OutlinedButton(
                        onClick = { if (daysAgo < selectedSchedule.totalDays - 1) daysAgo++ },
                        enabled = daysAgo < selectedSchedule.totalDays - 1,
                        modifier = Modifier.height(48.dp),
                    ) { Text("+") }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(s.notesLabel) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.offlineAlarmsTitle, style = MaterialTheme.typography.titleSmall)
                    Text(s.lockdownHourlyNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = remindersEnabled, onCheckedChange = { remindersEnabled = it })
            }

            Button(
                onClick = {
                    onSave(
                        batchName,
                        selectedSpeciesId,
                        eggCountText.toIntOrNull()?.coerceAtLeast(1) ?: 60,
                        machineLabel,
                        daysAgo,
                        notes,
                        remindersEnabled,
                    )
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                colors = FarmButtons.primary(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_batch_save_button"),
            ) {
                Text(s.saveBatchBtn, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
