package com.example.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight in-memory ring buffer recording recent Django HTTP calls (including failures)
 * for the in-app **API Diagnostics & Temp URL** inspector.
 *
 * Security: Never stores Authorization headers, request bodies, or OTP/PIN secrets.
 */
data class ApiLogEntry(
    val id: Long,
    val timestampMs: Long,
    val method: String,
    val endpoint: String,
    val fullUrl: String,
    val statusCode: Int?, // null for network/DNS/TLS/timeout exception
    val latencyMs: Long,
    val isError: Boolean,
    val detail: String,
) {
    fun formattedTime(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(timestampMs))

    fun statusBadge(): String = statusCode?.toString() ?: "ERR"

    fun toShareableLine(): String =
        "[${formattedTime()}] ${statusBadge()} $method $endpoint (${latencyMs}ms) — $detail"
}

object ApiDebugLog {
    private const val MAX_ENTRIES = 60
    private val nextId = AtomicLong(1L)
    private val _entries = MutableStateFlow<List<ApiLogEntry>>(emptyList())
    val entries: StateFlow<List<ApiLogEntry>> = _entries.asStateFlow()

    @Synchronized
    fun record(
        method: String,
        fullUrl: String,
        statusCode: Int?,
        latencyMs: Long,
        detail: String,
    ) {
        val isError = statusCode == null || statusCode >= 400
        val endpoint = extractEndpointPath(fullUrl)
        val sanitizedDetail = detail
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(220)
            .ifBlank {
                when (statusCode) {
                    null -> "Network / timeout error"
                    in 200..299 -> "OK"
                    401 -> "Unauthorized — missing or expired Bearer token"
                    403 -> "Forbidden — permission denied"
                    404 -> "Not found — check trailing slash or hatch/urls.py"
                    in 500..599 -> "Server error — check Django console logs"
                    else -> "HTTP $statusCode"
                }
            }
        val entry = ApiLogEntry(
            id = nextId.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            method = method.uppercase(Locale.US),
            endpoint = endpoint,
            fullUrl = fullUrl,
            statusCode = statusCode,
            latencyMs = latencyMs,
            isError = isError,
            detail = sanitizedDetail,
        )
        _entries.value = (listOf(entry) + _entries.value).take(MAX_ENTRIES)
    }

    @Synchronized
    fun clear() {
        _entries.value = emptyList()
    }

    fun exportText(onlyErrors: Boolean): String {
        val filtered = if (onlyErrors) _entries.value.filter { it.isError } else _entries.value
        if (filtered.isEmpty()) return "No API log entries recorded."
        return filtered.joinToString("\n") { it.toShareableLine() }
    }

    private fun extractEndpointPath(fullUrl: String): String {
        val idx = fullUrl.indexOf("/api/")
        return if (idx >= 0) fullUrl.substring(idx) else fullUrl
    }
}
