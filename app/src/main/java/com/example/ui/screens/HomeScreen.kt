package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BirdSchedules
import com.example.data.IncubationMilestone
import com.example.data.ServiceCategory
import com.example.data.local.BatchEntity
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvNavy
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltGold
import com.example.ui.theme.SvVoltOrange
import com.example.viewmodel.HatchPulseUiState
import kotlinx.coroutines.delay

private data class ServiceShowcaseItem(
    val tag: String,
    val kicker: String,
    val title: String,
    val subtitle: String,
    val actionLabel: String,
    val accent: Color,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    uiState: HatchPulseUiState,
    displayName: String,
    isOfflineSession: Boolean = false,
    onToggleLanguage: () -> Unit,
    onConfirmMilestone: (BatchEntity, Int, String) -> Unit,
    onOpenNewBatch: () -> Unit,
    onOpenBatchDetail: (BatchEntity) -> Unit,
    onOpenAllBatches: () -> Unit = {},
    onOpenRepair: () -> Unit,
    onOpenAiAdvisor: () -> Unit,
    onOpenOrderCategory: (ServiceCategory) -> Unit,
    onNavigatePower: () -> Unit,
    onNavigateMarket: () -> Unit,
    onNavigateLearn: (Int) -> Unit,
    onSyncNow: () -> Unit,
) {
    val s = LocalAppStrings.current
    val extra = SvTheme.colors
    val isSw = s.lang == AppLanguage.SW
    val profile = uiState.profile
    val activeBatches = remember(uiState.batches) {
        uiState.batches.filter {
            it.currentStatus == "INCUBATING" || it.currentStatus == "LOCKDOWN"
        }
    }
    val displayedActiveBatches = remember(activeBatches) { activeBatches.take(2) }
    val hiddenActiveCount = (activeBatches.size - displayedActiveBatches.size).coerceAtLeast(0)

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    var pendingConfirm by remember { mutableStateOf<Pair<BatchEntity, IncubationMilestone>?>(null) }

    val logoPreview = if (LocalInspectionMode.current) painterResource(R.drawable.ic_sv_brand_logo) else null
    val farmerFirstName = (profile?.displayName ?: displayName)
        .substringBefore(" ")
        .ifBlank { if (isSw) "Mkulima" else "Farmer" }

    val openLabel = if (isSw) "Fungua" else "Open"
    val showcaseItems = remember(
        isSw,
        extra.alert,
        extra.positive,
        onNavigateMarket,
        onOpenRepair,
        onOpenAiAdvisor,
        onOpenOrderCategory,
        onNavigatePower,
        onNavigateLearn,
    ) {
        listOf(
            ServiceShowcaseItem(
                tag = "showcase_ai_advisor",
                kicker = if (isSw) "MSAIDIZI WA AI" else "AI ADVISOR",
                title = if (isSw) "Ushauri wa AI wa Linda Mayai" else "AI Hatch Advisor",
                subtitle = if (isSw) {
                    "Pata vipimo vya joto, unyevu na mapendekezo ya vipuri."
                } else {
                    "Get breed settings, fault help & product recommendations."
                },
                actionLabel = if (isSw) "Uliza" else "Ask AI",
                accent = SvVoltOrange,
                onClick = onOpenAiAdvisor,
            ),
            ServiceShowcaseItem(
                tag = "showcase_market",
                kicker = if (isSw) "SOKO" else "MARKET",
                title = if (isSw) "Soko la Wakulima" else "Farmers Market",
                subtitle = if (isSw) {
                    "Uza na nunua vifaranga, mayai na kuku kupitia SV."
                } else {
                    "Buy and sell chicks, eggs and poultry through SV."
                },
                actionLabel = openLabel,
                accent = SvVoltOrange,
                onClick = onNavigateMarket,
            ),
            ServiceShowcaseItem(
                tag = "showcase_repair",
                kicker = if (isSw) "UKARABATI" else "REPAIRS",
                title = if (isSw) "Fundi wa Mashine" else "Incubator Repair",
                subtitle = if (isSw) {
                    "Tuma picha au video fupi upate msaada wa haraka."
                } else {
                    "Send a photo or short clip for fast fault help."
                },
                actionLabel = openLabel,
                accent = extra.alert,
                onClick = onOpenRepair,
            ),
            ServiceShowcaseItem(
                tag = "showcase_parts",
                kicker = if (isSw) "VIPURI" else "SPARE PARTS",
                title = if (isSw) "Agiza Vipuri" else "Order Spare Parts",
                subtitle = if (isSw) {
                    "Pata vipuri halisi au omba kipuri kisicho kwenye orodha."
                } else {
                    "Order catalog parts or request any unlisted part with photos."
                },
                actionLabel = openLabel,
                accent = extra.positive,
                onClick = { onOpenOrderCategory(ServiceCategory.SPARE_PART) },
            ),
            ServiceShowcaseItem(
                tag = "showcase_incubators",
                kicker = if (isSw) "MASHINE & KUBADILISHA" else "INCUBATORS & TRADE-IN",
                title = if (isSw) "Nunua au Boresha Mashine" else "Incubators & Upgrades",
                subtitle = if (isSw) {
                    "Tazama mashine au uza ya zamani upate mpya."
                } else {
                    "Browse incubators or trade in your old machine to upgrade."
                },
                actionLabel = openLabel,
                accent = SvVoltOrange,
                onClick = { onOpenOrderCategory(ServiceCategory.INCUBATOR) },
            ),
            ServiceShowcaseItem(
                tag = "showcase_poultry_gear",
                kicker = if (isSw) "VIFAA VYA KUKU" else "POULTRY GEAR",
                title = if (isSw) "Vyombo vya Maji & Chakula" else "Drinkers, Feeders & Gear",
                subtitle = if (isSw) {
                    "Vifaa vyote vya ufugaji wa kuku na brooder."
                } else {
                    "Quality drinkers, feeders, brooder heaters and crates."
                },
                actionLabel = openLabel,
                accent = extra.positive,
                onClick = { onOpenOrderCategory(ServiceCategory.POULTRY_EQUIPMENT) },
            ),
            ServiceShowcaseItem(
                tag = "showcase_backups",
                kicker = if (isSw) "UMEME & SOLA" else "POWER & SOLAR",
                title = if (isSw) "Backup za Sola & Betri" else "Solar & Power Backups",
                subtitle = if (isSw) {
                    "Betri, inverter na sola za kulinda mayai."
                } else {
                    "Batteries, inverters and solar backup kits for hatches."
                },
                actionLabel = openLabel,
                accent = SvVoltGold,
                onClick = { onOpenOrderCategory(ServiceCategory.BACKUP_POWER) },
            ),
            ServiceShowcaseItem(
                tag = "showcase_eggs",
                kicker = if (isSw) "MAYAI" else "FERTILIZED EGGS",
                title = if (isSw) "Mayai ya Kutotolesha" else "Fertilized Hatching Eggs",
                subtitle = if (isSw) {
                    "Kenbro, Kuroiler, Kienyeji na aina bora Kenya."
                } else {
                    "Quality Kenbro, Kuroiler and Kienyeji eggs."
                },
                actionLabel = openLabel,
                accent = SvVoltGold,
                onClick = { onOpenOrderCategory(ServiceCategory.EGGS) },
            ),
            ServiceShowcaseItem(
                tag = "showcase_technician",
                kicker = if (isSw) "FUNDI SHAMBANI" else "TECHNICIAN",
                title = if (isSw) "Mwite Fundi Shambani" else "Book a Technician Visit",
                subtitle = if (isSw) {
                    "Ufungaji, calibration na ukaguzi wa mashine."
                } else {
                    "On-site setup, calibration and machine check."
                },
                actionLabel = openLabel,
                accent = SvVoltOrange,
                onClick = { onOpenOrderCategory(ServiceCategory.TECHNICIAN) },
            ),
            ServiceShowcaseItem(
                tag = "showcase_power",
                kicker = if (isSw) "UMEME" else "KPLC OUTAGES",
                title = if (isSw) "Ratiba ya Kukatika Umeme" else "Power Outage Notices",
                subtitle = if (isSw) {
                    "Jua mapema maeneo ya KPLC na ujiandae backup."
                } else {
                    "Check scheduled KPLC cuts for your region."
                },
                actionLabel = openLabel,
                accent = extra.alert,
                onClick = onNavigatePower,
            ),
            ServiceShowcaseItem(
                tag = "showcase_training",
                kicker = if (isSw) "MAFUNZO" else "TRAINING",
                title = if (isSw) "Mwongozo wa Uanguaji" else "Training & Farm Stories",
                subtitle = if (isSw) {
                    "Video fupi za kila hatua ya kutotolesha mayai."
                } else {
                    "Short guides for every incubation stage."
                },
                actionLabel = openLabel,
                accent = extra.positive,
                onClick = { onNavigateLearn(0) },
            ),
        )
    }

    val pagerState = rememberPagerState(pageCount = { showcaseItems.size })

    LaunchedEffect(pagerState, showcaseItems.size) {
        if (showcaseItems.size <= 1) return@LaunchedEffect
        while (true) {
            delay(3800L)
            if (!pagerState.isScrollInProgress) {
                val nextPage = (pagerState.currentPage + 1) % showcaseItems.size
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
        ) {
            // Compact VoltGo Navy Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(extra.headerBg, extra.headerBgEnd),
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        AsyncImage(
                            model = R.drawable.ic_sv_brand_logo,
                            contentDescription = stringResource(R.string.cd_app_logo),
                            placeholder = logoPreview,
                            error = logoPreview,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isOfflineSession) {
                                    "OFFLINE • $farmerFirstName"
                                } else {
                                    "${s.hello}, $farmerFirstName"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOfflineSession) SvVoltGold else Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
                            .testTag("home_language_toggle"),
                    ) {
                        Text(
                            text = s.switchLangLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = SvNavy,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            // Scrollable main content: Active batches + Ask for Repair + Auto-scrolling Services
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 18.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (uiState.unsyncedCount > 0) {
                    item {
                        OutlinedButton(
                            onClick = onSyncNow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(48.dp)
                                .testTag("home_sync_button"),
                        ) {
                            if (uiState.isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = "${uiState.unsyncedCount} ${s.offlinePending} • ${s.syncNowBtn}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Active Batches Section Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isSw) "Makundi Yanayoendelea" else "Active Batches",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(99.dp),
                            ) {
                                Text(
                                    text = "${activeBatches.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            if (activeBatches.isNotEmpty()) {
                                TextButton(
                                    onClick = onOpenAllBatches,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_see_all_batches_header"),
                                ) {
                                    Text(
                                        text = if (isSw) "Ona yote" else "See all",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = extra.accentText,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Batches List (clean, text-first, minimal icons)
                if (activeBatches.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(22.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("home_empty_batches_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (isSw) "Hakuna kundi linaloendelea" else "No active batches",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = if (isSw) {
                                        "Bonyeza kitufe cha + chini kuanza kufuatilia mayai yako."
                                    } else {
                                        "Tap the + button below to start tracking your eggs."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    items(displayedActiveBatches, key = { it.id }) { batch ->
                        ActiveBatchCard(
                            batch = batch,
                            nowMs = nowMs,
                            isSw = isSw,
                            onClick = { onOpenBatchDetail(batch) },
                            onRequestConfirmMilestone = { milestone ->
                                pendingConfirm = batch to milestone
                            },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    if (hiddenActiveCount > 0) {
                        item {
                            OutlinedButton(
                                onClick = onOpenAllBatches,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(48.dp)
                                    .testTag("home_view_all_batches_button"),
                            ) {
                                Text(
                                    text = if (isSw) {
                                        "+$hiddenActiveCount makundi mengine — Tazama yote"
                                    } else {
                                        "+$hiddenActiveCount more active batch${if (hiddenActiveCount == 1) "" else "es"} — View all"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Single in-page action button: Ask for Repair
                item {
                    Button(
                        onClick = onOpenRepair,
                        colors = FarmButtons.dark(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .height(54.dp)
                            .testTag("home_request_repair_cta"),
                    ) {
                        Text(
                            text = if (isSw) "Omba Msaada wa Ukarabati" else "Ask for Repair",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Auto-scrolling Services Showcase
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isSw) "Huduma Nyingine za VoltGo" else "More VoltGo Services",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(8.dp))

                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_services_carousel"),
                    ) { page ->
                        val item = showcaseItems[page]
                        ServiceShowcaseCard(item = item)
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(showcaseItems.size) { index ->
                            val isSelected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .animateContentSize()
                                    .height(6.dp)
                                    .width(if (isSelected) 20.dp else 6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        if (isSelected) SvVoltOrange
                                        else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                            )
                        }
                    }
                }
            }
        }

        // Floating Action Button to add a new batch
        FloatingActionButton(
            onClick = onOpenNewBatch,
            containerColor = SvVoltOrange,
            contentColor = SvNavy,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("home_add_batch_fab"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_add_batch),
            )
        }
    }

    pendingConfirm?.let { (batch, milestone) ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            title = {
                Text(
                    text = if (isSw) {
                        "Thibitisha Siku ${milestone.dayNumber}"
                    } else {
                        "Confirm Day ${milestone.dayNumber} Done?"
                    },
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (isSw) {
                        "Je, umekamilisha \"${milestone.title}\" kwa kundi ${batch.batchName}? Ukithibitisha, alamu za kila saa zitasimama."
                    } else {
                        "Have you completed \"${milestone.title}\" for ${batch.batchName}? Confirming will silence the repeating hourly alarm.\n\n${milestone.instruction}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmMilestone(batch, milestone.dayNumber, milestone.title)
                        pendingConfirm = null
                    },
                    colors = FarmButtons.positive(),
                    modifier = Modifier.testTag("home_dialog_confirm_milestone"),
                ) {
                    Text(if (isSw) "Ndiyo, Thibitisha" else "Yes, Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text(if (isSw) "Bado" else "Not Yet")
                }
            },
        )
    }
}

@Composable
private fun ActiveBatchCard(
    batch: BatchEntity,
    nowMs: Long,
    isSw: Boolean,
    onClick: () -> Unit,
    onRequestConfirmMilestone: (IncubationMilestone) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val extra = SvTheme.colors
    val schedule = remember(batch.speciesId) { BirdSchedules.byId(batch.speciesId) }
    val dayNum = HatchHelpers.currentDayNumber(batch, nowMs)
    val remaining = HatchHelpers.daysRemaining(batch, nowMs)
    val isLockdown = batch.currentStatus == "LOCKDOWN" || dayNum >= batch.lockdownDay
    val dueImportant = HatchHelpers.dueUnconfirmedImportantMilestones(batch, schedule, nowMs)
    val nextImportant = HatchHelpers.nextImportantMilestone(batch, schedule, nowMs)
    val targetHumidity = if (isLockdown) batch.lockdownHumidityPct else batch.targetHumidityPct

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("home_active_batch_${batch.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = batch.batchName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${batch.speciesName} • ${batch.eggCount} ${if (isSw) "mayai" else "eggs"} • ${batch.machineLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = if (isLockdown) extra.alertContainer else extra.positiveContainer,
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Text(
                        text = when {
                            remaining == 0 -> s.hatchDayToday
                            isLockdown -> if (isSw) "Lockdown • ${remaining}s" else "Lockdown • ${remaining}d"
                            else -> "$remaining ${s.daysLeft}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLockdown) extra.alert else extra.positive,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${s.dayLabel} $dayNum ${s.ofLabel} ${batch.totalDays}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${batch.targetTempC}°C • $targetHumidity% RH",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.accentText,
                    fontWeight = FontWeight.Medium,
                )
            }

            LinearProgressIndicator(
                progress = { HatchHelpers.progressFraction(batch) },
                color = if (isLockdown) extra.alert else SvVoltOrange,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(99.dp)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${s.estHatch}: ${HatchHelpers.expectedHatchDateLabel(batch)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (isSw) "Gusa kufungua" else "Tap to manage",
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.accentText,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (dueImportant.isNotEmpty()) {
                val urgent = dueImportant.first()
                Surface(
                    color = extra.alertContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (isSw) {
                                "ALAMU • Siku ${urgent.dayNumber}: ${urgent.title}"
                            } else {
                                "ALARM ACTIVE • Day ${urgent.dayNumber}: ${urgent.title}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = extra.alert,
                            fontWeight = FontWeight.Bold,
                        )
                        Button(
                            onClick = { onRequestConfirmMilestone(urgent) },
                            colors = FarmButtons.danger(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_confirm_milestone_${batch.id}"),
                        ) {
                            Text(
                                text = if (isSw) "Thibitisha & Zima Alamu" else "Confirm & Stop Alarm",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            } else if (nextImportant != null) {
                val remainingMs = HatchHelpers.milestoneTriggerTimeMs(batch, nextImportant.dayNumber) - nowMs
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "D${nextImportant.dayNumber}: ${nextImportant.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = HatchHelpers.formatCountdown(remainingMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceShowcaseCard(
    item: ServiceShowcaseItem,
) {
    val extra = SvTheme.colors
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = item.onClick)
            .testTag(item.tag),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(item.accent),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = item.kicker,
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.accentText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = item.actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = extra.accentText,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 16.dp),
            )
        }
    }
}
