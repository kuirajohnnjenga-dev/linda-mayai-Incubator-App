package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvNavy
import com.example.ui.theme.SvNavyDarkest
import com.example.ui.theme.SvVoltGold
import com.example.ui.theme.SvVoltOrange
import kotlinx.coroutines.delay

private data class IntroChapter(
    val imageRes: Int,
    val kickerEn: String,
    val kickerSw: String,
    val titleEn: String,
    val titleSw: String,
    val subtitleEn: String,
    val subtitleSw: String,
    val highlightChipEn: String,
    val highlightChipSw: String,
    val panRight: Boolean = true,
)

private const val CHAPTER_DURATION_MS = 4200L

private val INTRO_CHAPTERS = listOf(
    IntroChapter(
        imageRes = R.drawable.img_farm_hero,
        kickerEn = "MEET YOUR SMART HATCHERY",
        kickerSw = "KARIBU KWENYE MASHINE YAKO",
        titleEn = "Linda Mayai\nIncubator App",
        titleSw = "Linda Mayai\nIncubator App",
        subtitleEn = "Built offline-first for Kenyan farmers so every batch hatches strong — even without internet.",
        subtitleSw = "Inafanya kazi hata bila mtandao ili kila kundi la mayai liangue vizuri.",
        highlightChipEn = "Developed by Eng John Kuira, VoltGo Team",
        highlightChipSw = "Imetengenezwa na Eng John Kuira, VoltGo Team",
        panRight = true,
    ),
    IntroChapter(
        imageRes = R.drawable.img_incubator_machine,
        kickerEn = "TIMERS & REPEATING ALARMS",
        kickerSw = "MUDA NA ALAMU ZA MARA KWA MARA",
        titleEn = "Never Miss\nImportant Days",
        titleSw = "Usikose Siku\nMuhimu Kamwe",
        subtitleEn = "Live countdown timers and repeating alarms for candling, stop turning, and hatch day — ringing until you confirm.",
        subtitleSw = "Vipima muda na alamu za mara kwa mara za candling, kuacha kugeuza na kuangua hadi uthibitishe.",
        highlightChipEn = "Kenbro • Kuroiler • KARI • Duck • Quail",
        highlightChipSw = "Kenbro • Kuroiler • KARI • Bata • Kware",
        panRight = false,
    ),
    IntroChapter(
        imageRes = R.drawable.img_candling_training,
        kickerEn = "POWER & AI HATCH ADVISOR",
        kickerSw = "UMEME NA MSAIDIZI WA AI",
        titleEn = "Smart Advice\nWhen You Need It",
        titleSw = "Ushauri wa Haraka\nWakati Wowote",
        subtitleEn = "Get AI incubation settings, troubleshooting, spare part picks, and KPLC outage preparation tailored to your region.",
        subtitleSw = "Pata ushauri wa AI wa joto, unyevu, vipuri na maandalizi ya kukatika kwa umeme wa KPLC.",
        highlightChipEn = "AI Recommendations + KPLC Alerts",
        highlightChipSw = "Ushauri wa AI + Taarifa za KPLC",
        panRight = true,
    ),
    IntroChapter(
        imageRes = R.drawable.img_chicks_hatching,
        kickerEn = "REPAIRS, SPARES & MARKET",
        kickerSw = "UKARABATI, VIPURI NA SOKO",
        titleEn = "Grow Your Farm\nWith VoltGo Support",
        titleSw = "Kua na Shamba Lako\nPamoja na VoltGo",
        subtitleEn = "Request fast repairs with photo or video, order genuine spare parts and eggs, and sell chicks through VoltGo Market.",
        subtitleSw = "Omba ukarabati kwa picha au video, agiza vipuri halisi, na uuze vifaranga kwenye Soko la VoltGo.",
        highlightChipEn = "Eng John Kuira • VoltGo Team",
        highlightChipSw = "Eng John Kuira • VoltGo Team",
        panRight = false,
    ),
)

@Composable
fun IntroVideoScreen(
    onFinished: () -> Unit,
    onExistingUserLogin: (() -> Unit)? = null,
    onToggleLanguage: (() -> Unit)? = null,
) {
    val s = LocalAppStrings.current
    val isSw = s.lang == AppLanguage.SW

    var chapterIndex by remember { mutableIntStateOf(0) }
    var chapterProgress by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(true) }
    var isCompleted by remember { mutableStateOf(false) }

    val chapter = INTRO_CHAPTERS[chapterIndex]

    // Auto-advancing reel timeline (smooth ~30fps ticker)
    LaunchedEffect(chapterIndex, isPlaying, isCompleted) {
        if (!isPlaying || isCompleted) return@LaunchedEffect
        val tickMs = 32L
        val step = tickMs.toFloat() / CHAPTER_DURATION_MS.toFloat()
        while (isPlaying && chapterProgress < 1f) {
            delay(tickMs)
            chapterProgress = (chapterProgress + step).coerceAtMost(1f)
        }
        if (chapterProgress >= 1f) {
            if (chapterIndex < INTRO_CHAPTERS.lastIndex) {
                chapterIndex += 1
                chapterProgress = 0f
            } else {
                isCompleted = true
                isPlaying = false
            }
        }
    }

    // Subtle Ken Burns motion synced with chapter progress
    val zoom by animateFloatAsState(
        targetValue = 1.04f + (chapterProgress * 0.12f),
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "ken_burns_zoom",
    )
    val panX = if (chapter.panRight) {
        -24f + (chapterProgress * 48f)
    } else {
        24f - (chapterProgress * 48f)
    }

    // Subtle pulsing ring around logo on finale
    val pulseTransition = rememberInfiniteTransition(label = "logo_pulse")
    val logoGlow by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "logo_glow",
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(chapter.imageRes)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SvNavyDarkest),
    ) {
        // Cinematic moving visual frame
        AnimatedContent(
            targetState = chapter,
            transitionSpec = { fadeIn(tween(520)) togetherWith fadeOut(tween(420)) },
            label = "intro_chapter_image",
        ) { active ->
            AsyncImage(
                model = active.imageRes,
                contentDescription = if (isSw) active.titleSw else active.titleEn,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = panX
                    },
            )
        }

        // Rich VoltGo Navy cinematic gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to SvNavyDarkest.copy(alpha = 0.80f),
                        0.38f to SvNavy.copy(alpha = 0.34f),
                        0.68f to SvNavy.copy(alpha = 0.78f),
                        1f to SvNavyDarkest.copy(alpha = 0.96f),
                    )
                ),
        )

        // Invisible left/right tap zones to rewind/advance like a sleek story video
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        isCompleted = false
                        if (chapterIndex > 0) {
                            chapterIndex -= 1
                        }
                        chapterProgress = 0f
                    },
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (chapterIndex < INTRO_CHAPTERS.lastIndex) {
                            chapterIndex += 1
                            chapterProgress = 0f
                            isCompleted = false
                        } else {
                            isCompleted = true
                            isPlaying = false
                            chapterProgress = 1f
                        }
                    },
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Progress timeline segments + brand + controls
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    INTRO_CHAPTERS.forEachIndexed { idx, _ ->
                        val fill = when {
                            idx < chapterIndex -> 1f
                            idx == chapterIndex -> chapterProgress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.White.copy(alpha = 0.25f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fill)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(SvVoltOrange),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .alpha(logoGlow)
                                    .background(SvVoltOrange.copy(alpha = 0.45f)),
                            )
                            Image(
                                painter = painterResource(R.drawable.ic_sv_brand_logo),
                                contentDescription = "Linda Mayai logo",
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape),
                            )
                        }
                        Column {
                            Text(
                                text = "Linda Mayai",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Eng John Kuira • VoltGo Team",
                                style = MaterialTheme.typography.labelSmall,
                                color = SvVoltGold,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (onToggleLanguage != null) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable(onClick = onToggleLanguage)
                                    .testTag("intro_lang_toggle"),
                            ) {
                                Text(
                                    text = if (isSw) "EN" else "SW",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                if (isCompleted) {
                                    chapterIndex = 0
                                    chapterProgress = 0f
                                    isCompleted = false
                                    isPlaying = true
                                } else {
                                    isPlaying = !isPlaying
                                }
                            },
                            modifier = Modifier.testTag("intro_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = when {
                                    isCompleted -> Icons.Rounded.Replay
                                    isPlaying -> Icons.Rounded.Pause
                                    else -> Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (isCompleted) "Replay" else if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                            )
                        }
                        TextButton(
                            onClick = onFinished,
                            modifier = Modifier.testTag("intro_skip_button"),
                        ) {
                            Text(
                                text = if (isSw) "Ruka" else "Skip",
                                color = SvVoltGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Bottom kinetic caption & call-to-action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AnimatedContent(
                    targetState = chapter,
                    transitionSpec = {
                        (fadeIn(tween(420)) + slideInVertically { it / 5 }) togetherWith
                            (fadeOut(tween(260)) + slideOutVertically { -it / 6 })
                    },
                    label = "intro_chapter_copy",
                ) { active ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = SvVoltOrange.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                text = if (isSw) active.kickerSw else active.kickerEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = SvVoltGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                        Text(
                            text = if (isSw) active.titleSw else active.titleEn,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = if (isSw) active.subtitleSw else active.subtitleEn,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.90f),
                        )
                        Spacer(Modifier.height(2.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = if (isSw) active.highlightChipSw else active.highlightChipEn,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onFinished,
                    colors = FarmButtons.primary(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("intro_get_started_button"),
                ) {
                    Text(
                        text = when {
                            isCompleted && isSw -> "Fungua Akaunti Mpya"
                            isCompleted -> "Create New Account"
                            isSw -> "Endelea — Akaunti Mpya"
                            else -> "Get Started — New Account"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (onExistingUserLogin != null) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = onExistingUserLogin,
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.72f)),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.12f),
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("intro_existing_login_button"),
                    ) {
                        Text(
                            text = if (isSw) {
                                "Una akaunti tayari? Ingia kwa OTP"
                            } else {
                                "Existing user? Log In with OTP"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Text(
                    text = if (isSw) {
                        "Imetengenezwa na Eng John Kuira, VoltGo Team • Sura ${chapterIndex + 1}/${INTRO_CHAPTERS.size}"
                    } else {
                        "Developed by Eng John Kuira, VoltGo Team • Scene ${chapterIndex + 1}/${INTRO_CHAPTERS.size}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
