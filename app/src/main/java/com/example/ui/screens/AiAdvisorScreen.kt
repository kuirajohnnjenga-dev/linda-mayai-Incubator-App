package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ServiceCategory
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvNavy
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltOrange
import com.example.viewmodel.AiAdvisorStatus
import com.example.viewmodel.AiAdvisorUiState
import com.example.viewmodel.AiChatMessage

@Composable
fun AiAdvisorScreen(
    uiState: AiAdvisorUiState,
    initialPrompt: String = "",
    activeBatchCount: Int,
    catalogCount: Int,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenOrderCategory: (ServiceCategory) -> Unit,
    onOpenRepair: () -> Unit,
) {
    val s = LocalAppStrings.current
    val extra = SvTheme.colors
    val isSw = s.lang == AppLanguage.SW

    var draft by remember(initialPrompt) { mutableStateOf(initialPrompt) }
    val listState = rememberLazyListState()
    val isBusy = uiState.status is AiAdvisorStatus.Loading || uiState.status is AiAdvisorStatus.Streaming

    val quickPrompts = remember(isSw) {
        if (isSw) {
            listOf(
                "Vipimo bora vya joto na unyevu kwa Kenbro",
                "Nipendekezee vipuri vya kuboresha unyevu",
                "Nifanye nini umeme wa KPLC ukikatika?",
                "Kwa nini vifaranga vinakufa siku ya 18?",
            )
        } else {
            listOf(
                "Best temp & humidity settings for my active batch",
                "Recommend spare parts for low humidity",
                "How to prepare for a KPLC power outage",
                "Why are embryos dying around lockdown Day 18?",
            )
        }
    }

    LaunchedEffect(uiState.messages.size, uiState.status) {
        val totalItems = uiState.messages.size + if (uiState.status is AiAdvisorStatus.Streaming) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            // Context strip
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = SvVoltOrange,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isSw) {
                                "Makundi $activeBatchCount • Bidhaa $catalogCount zimeunganishwa"
                            } else {
                                "$activeBatchCount active batch(es) • $catalogCount live products linked"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("ai_clear_chat_button"),
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = if (isSw) "Futa mazungumzo" else "Clear chat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Messages list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (uiState.messages.isEmpty() && uiState.status is AiAdvisorStatus.Idle) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = if (isSw) "Msaidizi wa AI wa Linda Mayai" else "Linda Mayai AI Hatch Advisor",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (isSw) {
                                        "Uliza kuhusu joto, unyevu, siku ya candling, matatizo ya mashine, maandalizi ya KPLC, au mapendekezo ya vipuri na mayai."
                                    } else {
                                        "Ask for tailored incubator settings, breed schedules, troubleshooting, KPLC power-cut plans, or spare parts & egg recommendations from the live SV catalog."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onOpenOrderCategory(ServiceCategory.SPARE_PART) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Text(if (isSw) "Vipuri" else "Spare Parts")
                                    }
                                    OutlinedButton(
                                        onClick = onOpenRepair,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Text(if (isSw) "Ukarabati" else "Ask Repair")
                                    }
                                }
                            }
                        }
                    }
                }

                items(uiState.messages, key = { it.id }) { msg ->
                    AiMessageBubble(message = msg)
                }

                if (uiState.status is AiAdvisorStatus.Streaming) {
                    item {
                        AiMessageBubble(
                            message = AiChatMessage(isUser = false, text = uiState.status.partialText),
                        )
                    }
                }

                if (uiState.status is AiAdvisorStatus.Loading) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SvVoltOrange)
                                Text(
                                    text = if (isSw) "Inafikiria ushauri bora..." else "Thinking through your hatchery question...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Quick suggested prompts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickPrompts.forEach { prompt ->
                    FilterChip(
                        selected = false,
                        onClick = { onSendMessage(prompt) },
                        enabled = !isBusy,
                        label = { Text(prompt, maxLines = 1) },
                        colors = FarmButtons.filterChipColors(),
                    )
                }
            }

            // Composer bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(if (isSw) "Uliza swali kuhusu mayai au mashine..." else "Ask about settings, faults, or products...")
                    },
                    maxLines = 4,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input"),
                )
                Button(
                    onClick = {
                        val toSend = draft
                        draft = ""
                        onSendMessage(toSend)
                    },
                    enabled = draft.isNotBlank() && !isBusy,
                    colors = FarmButtons.primary(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("ai_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = if (isSw) "Tuma" else "Send",
                        tint = SvNavy,
                    )
                }
            }

            if (uiState.status is AiAdvisorStatus.Error) {
                Text(
                    text = if (isSw) {
                        "Hakikisha intaneti inafanya kazi na Firebase AI Logic imewashwa."
                    } else {
                        "AI service requires active internet and Firebase AI Logic enabled on the project."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.alert,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun AiMessageBubble(message: AiChatMessage) {
    val extra = SvTheme.colors
    val align = if (message.isUser) Alignment.End else Alignment.Start
    val containerColor = when {
        message.isUser -> SvNavy
        message.isError -> extra.alertContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when {
        message.isUser -> androidx.compose.ui.graphics.Color.White
        message.isError -> extra.onAlertContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (align == Alignment.End) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp,
            ),
            tonalElevation = if (message.isUser) 0.dp else 1.dp,
            modifier = Modifier.widthIn(max = 560.dp),
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}
