package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Retrofit client targeting [BuildConfig.SERVER_BASE_URL] by default, with an optional
 * **temporary runtime override** stored locally in SharedPreferences for testing against
 * rotating dev tunnels without rebuilding the APK. All requests are logged to [ApiDebugLog]
 * (without headers/tokens) so failing APIs can be inspected right inside the app.
 */
class DjangoApiClient(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Volatile
    private var cachedBaseUrl: String = ""

    @Volatile
    private var cachedService: DjangoApiService? = null

    fun getBuildDefaultBaseUrl(): String = normalizeUrl(BuildConfig.SERVER_BASE_URL)

    fun getTemporaryBaseUrlOverride(): String =
        normalizeUrl(prefs.getString(KEY_TEMP_BASE_URL_OVERRIDE, "").orEmpty())

    fun hasTemporaryOverride(): Boolean = getTemporaryBaseUrlOverride().isNotBlank()

    fun getBaseUrl(): String = getTemporaryBaseUrlOverride().ifBlank { getBuildDefaultBaseUrl() }

    /**
     * Temporarily overrides the server base URL for testing (e.g., a new trycloudflare.com tunnel).
     * Passing a blank string clears the override and reverts to [BuildConfig.SERVER_BASE_URL].
     */
    fun setTemporaryBaseUrl(rawUrl: String): String {
        val cleaned = normalizeUrl(rawUrl)
        if (cleaned.isBlank()) {
            prefs.edit().remove(KEY_TEMP_BASE_URL_OVERRIDE).apply()
        } else {
            prefs.edit().putString(KEY_TEMP_BASE_URL_OVERRIDE, cleaned).apply()
        }
        cachedBaseUrl = ""
        cachedService = null
        return getBaseUrl()
    }

    fun clearTemporaryBaseUrl(): String = setTemporaryBaseUrl("")

    fun getNodeId(): String {
        val existing = prefs.getString(KEY_NODE_ID, "")?.trim().orEmpty()
        if (existing.isNotBlank()) return existing
        val generated = "node_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        prefs.edit().putString(KEY_NODE_ID, generated).apply()
        return generated
    }

    fun isConfigured(): Boolean =
        getBaseUrl().startsWith("https://") || getBaseUrl().startsWith("http://")

    fun getAuthToken(): String = prefs.getString(KEY_ACCESS_TOKEN, "")?.trim().orEmpty()

    fun setAuthToken(token: String) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, token.trim()).apply()
    }

    fun getRefreshToken(): String = prefs.getString(KEY_REFRESH_TOKEN, "")?.trim().orEmpty()

    fun setRefreshToken(token: String) {
        prefs.edit().putString(KEY_REFRESH_TOKEN, token.trim()).apply()
    }

    fun getCustomerName(): String = prefs.getString(KEY_CUSTOMER_NAME, "")?.trim().orEmpty()

    fun getCustomerPhone(): String = prefs.getString(KEY_CUSTOMER_PHONE, "")?.trim().orEmpty()

    fun getVerifiedInvoice(): String = prefs.getString(KEY_VERIFIED_INVOICE, "")?.trim().orEmpty()

    fun getVerifiedAtMs(): Long = prefs.getLong(KEY_VERIFIED_AT_MS, 0L)

    fun getExpiresAtMs(): Long = prefs.getLong(KEY_EXPIRES_AT_MS, 0L)

    /**
     * Returns true when a WhatsApp verification token exists and its monthly (30-day)
     * validity window has passed (or when a legacy token has no verification timestamp).
     */
    fun isSessionExpired(): Boolean {
        val token = getAuthToken()
        if (token.isBlank()) return false
        val expiresAt = getExpiresAtMs()
        if (expiresAt <= 0L) return true
        return System.currentTimeMillis() >= expiresAt
    }

    fun getDaysUntilExpiry(): Int {
        val expiresAt = getExpiresAtMs()
        if (expiresAt <= 0L) return 0
        val remainingMs = expiresAt - System.currentTimeMillis()
        if (remainingMs <= 0L) return 0
        return ((remainingMs + MS_PER_DAY - 1L) / MS_PER_DAY).toInt()
    }

    fun saveShopSession(
        accessToken: String,
        refreshToken: String,
        customerName: String,
        customerPhone: String,
        verifiedInvoice: String,
        expiresAtMs: Long = 0L,
        expiresInSeconds: Long = 0L,
    ) {
        val now = System.currentTimeMillis()
        val resolvedExpiry = when {
            expiresAtMs > now -> expiresAtMs
            expiresInSeconds > 0L -> now + (expiresInSeconds * 1000L).coerceAtMost(SESSION_TTL_MS)
            else -> now + SESSION_TTL_MS
        }
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken.trim())
            .putString(KEY_REFRESH_TOKEN, refreshToken.trim())
            .putString(KEY_CUSTOMER_NAME, customerName.trim())
            .putString(KEY_CUSTOMER_PHONE, customerPhone.trim())
            .putString(KEY_VERIFIED_INVOICE, verifiedInvoice.trim())
            .putLong(KEY_VERIFIED_AT_MS, now)
            .putLong(KEY_EXPIRES_AT_MS, resolvedExpiry)
            .apply()
    }

    fun hasShopSession(): Boolean =
        isConfigured() && getAuthToken().isNotBlank() && !isSessionExpired()

    fun clearAuthToken() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_CUSTOMER_NAME)
            .remove(KEY_CUSTOMER_PHONE)
            .remove(KEY_VERIFIED_INVOICE)
            .remove(KEY_VERIFIED_AT_MS)
            .remove(KEY_EXPIRES_AT_MS)
            .apply()
    }

    fun getLastPullIso(): String? = prefs.getString(KEY_LAST_PULL_ISO, null)

    fun setLastPullIso(iso: String) {
        if (iso.isNotBlank()) prefs.edit().putString(KEY_LAST_PULL_ISO, iso).apply()
    }

    /**
     * Safely converts nullable or relative server photo URLs (e.g. null, "null", "/media/x.jpg")
     * into either a valid absolute URL or an empty string.
     */
    fun resolveMediaUrl(raw: String?): String = resolveMediaUrl(getBaseUrl(), raw)

    fun serviceOrNull(): DjangoApiService? {
        val base = getBaseUrl()
        if (base.isBlank() || (!base.startsWith("https://") && !base.startsWith("http://"))) {
            return null
        }
        val existing = cachedService
        if (existing != null && cachedBaseUrl == base) return existing

        val httpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val reqBuilder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("X-Client-Platform", "android")
                val token = getAuthToken()
                if (token.isNotBlank() && !isSessionExpired()) {
                    reqBuilder.header("Authorization", "Bearer $token")
                }
                val request = reqBuilder.build()
                val startNs = System.nanoTime()
                try {
                    val response = chain.proceed(request)
                    val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                    val detail = if (!response.isSuccessful) {
                        runCatching { response.peekBody(512).string() }.getOrDefault("")
                    } else {
                        "OK"
                    }
                    ApiDebugLog.record(
                        method = request.method,
                        fullUrl = request.url.toString(),
                        statusCode = response.code,
                        latencyMs = latencyMs,
                        detail = detail,
                    )
                    response
                } catch (e: Exception) {
                    val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                    ApiDebugLog.record(
                        method = request.method,
                        fullUrl = request.url.toString(),
                        statusCode = null,
                        latencyMs = latencyMs,
                        detail = e.localizedMessage ?: e.javaClass.simpleName,
                    )
                    throw e
                }
            }
            .build()

        return try {
            Retrofit.Builder()
                .baseUrl(base)
                .client(httpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(DjangoApiService::class.java)
                .also {
                    cachedBaseUrl = base
                    cachedService = it
                }
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    companion object {
        val DEFAULT_BASE_URL: String = BuildConfig.SERVER_BASE_URL
        const val MS_PER_DAY = 24L * 60L * 60L * 1000L
        const val SESSION_TTL_MS = 30L * MS_PER_DAY // Monthly re-verification window

        fun resolveMediaUrl(baseUrl: String, raw: String?): String {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isBlank() ||
                cleaned.equals("null", ignoreCase = true) ||
                cleaned.equals("none", ignoreCase = true)
            ) {
                return ""
            }
            if (cleaned.startsWith("http://", ignoreCase = true) ||
                cleaned.startsWith("https://", ignoreCase = true) ||
                cleaned.startsWith("content://", ignoreCase = true) ||
                cleaned.startsWith("file://", ignoreCase = true)
            ) {
                return cleaned
            }
            val base = baseUrl.trimEnd('/')
            return if (base.isBlank()) cleaned else {
                if (cleaned.startsWith("/")) "$base$cleaned" else "$base/$cleaned"
            }
        }

        private const val PREFS_NAME = "sv_django_node_prefs"
        private const val KEY_NODE_ID = "django_node_id"
        private const val KEY_ACCESS_TOKEN = "django_access_token"
        private const val KEY_REFRESH_TOKEN = "django_refresh_token"
        private const val KEY_CUSTOMER_NAME = "django_customer_name"
        private const val KEY_CUSTOMER_PHONE = "django_customer_phone"
        private const val KEY_VERIFIED_INVOICE = "django_verified_invoice"
        private const val KEY_VERIFIED_AT_MS = "django_verified_at_ms"
        private const val KEY_EXPIRES_AT_MS = "django_expires_at_ms"
        private const val KEY_LAST_PULL_ISO = "django_last_pull_iso"
        private const val KEY_TEMP_BASE_URL_OVERRIDE = "django_temp_base_url_override"
    }
}
