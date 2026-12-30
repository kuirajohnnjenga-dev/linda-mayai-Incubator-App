package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BatchEntity
import com.example.data.local.CatalogItemEntity
import com.example.data.local.KplcNoticeEntity
import com.example.ui.screens.HatchHelpers
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val TAG = "AiAdvisorViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false,
)

sealed interface AiAdvisorStatus {
    data object Idle : AiAdvisorStatus
    data object Loading : AiAdvisorStatus
    data class Streaming(val partialText: String) : AiAdvisorStatus
    data class Error(val message: String) : AiAdvisorStatus
}

data class AiAdvisorUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val status: AiAdvisorStatus = AiAdvisorStatus.Idle,
)

class AiAdvisorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AiAdvisorUiState())
    val uiState: StateFlow<AiAdvisorUiState> = _uiState.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()

    private fun buildSystemInstruction(
        activeBatches: List<BatchEntity>,
        catalogItems: List<CatalogItemEntity>,
        kplcNotices: List<KplcNoticeEntity>,
        region: String,
        isSwahili: Boolean,
    ): Content = content {
        val batchSummary = if (activeBatches.isEmpty()) {
            "No active incubation batches logged yet."
        } else {
            activeBatches.joinToString("\n") { b ->
                val day = HatchHelpers.currentDayNumber(b)
                val left = HatchHelpers.daysRemaining(b)
                "- ${b.batchName}: ${b.speciesName}, ${b.eggCount} eggs, Machine ${b.machineLabel}, " +
                    "Day $day/${b.totalDays} ($left days left), Target ${b.targetTempC}°C / ${b.targetHumidityPct}% RH " +
                    "(Lockdown Day ${b.lockdownDay}: ${b.lockdownHumidityPct}% RH, confirmed=${b.lockdownConfirmed}). Notes: ${b.notes.ifBlank { "none" }}"
            }
        }
        val catalogSummary = if (catalogItems.isEmpty()) {
            "No catalog prices synced yet from the backend server — advise the farmer to check the Service & Parts tab or contact VoltGo Team for live prices."
        } else {
            catalogItems.filter { it.isActive }.take(25).joinToString("\n") { item ->
                "- [${item.category}] ${item.name} (${item.unitLabel}): KSh ${item.priceKsh} (stock: ${item.stockQty})"
            }
        }
        val powerSummary = if (kplcNotices.isEmpty()) {
            "No KPLC outage notices currently stored for region '$region'."
        } else {
            kplcNotices.take(6).joinToString("\n") { n ->
                "- ${n.county} / ${n.area} on ${n.disruptionDate} (${n.timeWindow}): ${n.adviceNote}"
            }
        }
        val langRule = if (isSwahili) {
            "Reply clearly in simple Kiswahili (farmers in Kenya understand Kiswahili best). Keep technical names like Kenbro, Kuroiler, KPLC, thermostat understandable."
        } else {
            "Reply clearly in simple, practical English suited for Kenyan poultry farmers."
        }
        text(
            """
            You are the AI Hatch Advisor inside the Linda Mayai Incubator App (developed by Eng John Kuira, VoltGo Team / VoltGo Systems).
            Help farmers achieve high hatch rates with:
            1. Accurate temperature, humidity, turning, candling, lockdown, and hatching settings for Kenyan breeds (Kenbro, Kuroiler, KARI/KALRO, Rainbow Rooster, Sasso, Kienyeji, Cobb 500, ISA Brown, Pekin/Muscovy Duck, Turkey, Quail, Guinea Fowl, Goose).
            2. Troubleshooting poor hatch rates, cracked/rotten eggs, temperature drops, power outages, and machine faults.
            3. Product, spare part, fertilized egg, and technician visit recommendations — ONLY quoting prices that appear in the live catalog below (never invent prices!).
            4. Practical KPLC power-backup advice based on the farmer's stored outage notices.

            $langRule
            Keep answers structured with short bullet points and actionable next steps.

            Farmer's Active Batches:
            $batchSummary

            Live SV Catalog (Parts, Eggs, Technician Services):
            $catalogSummary

            Stored KPLC Notices ($region):
            $powerSummary
            """.trimIndent(),
        )
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        instruction: Content,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = instruction,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun sendMessage(
        userText: String,
        activeBatches: List<BatchEntity>,
        catalogItems: List<CatalogItemEntity>,
        kplcNotices: List<KplcNoticeEntity>,
        region: String,
        isSwahili: Boolean,
    ) {
        val cleaned = userText.trim()
        if (cleaned.isEmpty() || _uiState.value.status is AiAdvisorStatus.Loading || _uiState.value.status is AiAdvisorStatus.Streaming) {
            return
        }

        val updatedMessages = _uiState.value.messages + AiChatMessage(isUser = true, text = cleaned)
        _uiState.value = AiAdvisorUiState(messages = updatedMessages, status = AiAdvisorStatus.Loading)

        val instruction = buildSystemInstruction(activeBatches, catalogItems, kplcNotices, region, isSwahili)
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, instruction)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, instruction)

        viewModelScope.launch {
            try {
                val replyText = runWithFallback(primary, fallback) { model ->
                    val chat = model.startChat(history = conversationHistory.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(cleaned).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.value = AiAdvisorUiState(
                                messages = updatedMessages,
                                status = AiAdvisorStatus.Streaming(buffer.toString()),
                            )
                        }
                    }
                    buffer.toString()
                }
                if (replyText.isNotBlank()) {
                    conversationHistory.add(content("user") { text(cleaned) })
                    conversationHistory.add(content("model") { text(replyText) })
                    _uiState.value = AiAdvisorUiState(
                        messages = updatedMessages + AiChatMessage(isUser = false, text = replyText),
                        status = AiAdvisorStatus.Idle,
                    )
                } else {
                    _uiState.value = AiAdvisorUiState(
                        messages = updatedMessages,
                        status = AiAdvisorStatus.Error("AI returned an empty response. Please try again."),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Advisor timed out after fallback", e)
                _uiState.value = AiAdvisorUiState(
                    messages = updatedMessages,
                    status = AiAdvisorStatus.Error("Request timed out. Check your internet connection and try again."),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Advisor call failed", e)
                val raw = e.localizedMessage ?: "AI service error."
                _uiState.value = AiAdvisorUiState(
                    messages = updatedMessages + AiChatMessage(isUser = false, text = raw, isError = true),
                    status = AiAdvisorStatus.Error(raw),
                )
            }
        }
    }

    fun clearChat() {
        conversationHistory.clear()
        _uiState.value = AiAdvisorUiState()
    }
}
