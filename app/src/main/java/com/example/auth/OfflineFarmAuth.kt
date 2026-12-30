package com.example.auth

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Local salted SHA-256 Farm Passkey / PIN helper.
 *
 * Allows farmers to:
 * 1) Enter their phone number + 4–6 digit PIN to unlock their saved offline farm batches with ZERO internet.
 * 2) Require their PIN before deleting an incubation batch (prevents accidental deletion!).
 *
 * Note: Cloud sync with Firestore still requires Google Sign-In (or your backend's Firebase Custom Token
 * documented in docs/api-contracts.yaml).
 */
data class OfflineSetupData(
    val setupDone: Boolean,
    val linkedUserId: String,
    val displayName: String,
    val farmName: String,
    val town: String,
    val kplcRegion: String,
    val phone: String,
    val invoiceNumber: String,
    val waterHour: Int,
    val waterMinute: Int,
    val hasPin: Boolean,
)

object OfflineFarmAuth {
    private const val PREFS_NAME = "hatchpulse_offline_auth"
    private const val KEY_SETUP_DONE = "setup_done"
    private const val KEY_USER_ID = "linked_user_id"
    private const val KEY_NAME = "display_name"
    private const val KEY_FARM = "farm_name"
    private const val KEY_TOWN = "town"
    private const val KEY_REGION = "kplc_region"
    private const val KEY_PHONE = "phone"
    private const val KEY_INVOICE = "invoice_number"
    private const val KEY_WATER_HOUR = "water_hour"
    private const val KEY_WATER_MIN = "water_minute"
    private const val KEY_PIN_SALT = "pin_salt"
    private const val KEY_PIN_HASH = "pin_hash"

    fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("254") && digits.length >= 12 -> digits.takeLast(9)
            digits.startsWith("0") && digits.length >= 10 -> digits.drop(1).takeLast(9)
            else -> digits.takeLast(9)
        }
    }

    fun getSetup(context: Context): OfflineSetupData {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return OfflineSetupData(
            setupDone = p.getBoolean(KEY_SETUP_DONE, false),
            linkedUserId = p.getString(KEY_USER_ID, "").orEmpty(),
            displayName = p.getString(KEY_NAME, "").orEmpty(),
            farmName = p.getString(KEY_FARM, "").orEmpty(),
            town = p.getString(KEY_TOWN, "").orEmpty(),
            kplcRegion = p.getString(KEY_REGION, "Nairobi").orEmpty().ifBlank { "Nairobi" },
            phone = p.getString(KEY_PHONE, "").orEmpty(),
            invoiceNumber = p.getString(KEY_INVOICE, "").orEmpty(),
            waterHour = p.getInt(KEY_WATER_HOUR, 8).coerceIn(0, 23),
            waterMinute = p.getInt(KEY_WATER_MIN, 0).coerceIn(0, 59),
            hasPin = !p.getString(KEY_PIN_HASH, null).isNullOrBlank(),
        )
    }

    fun saveOnboardingDetails(
        context: Context,
        displayName: String,
        farmName: String,
        town: String,
        kplcRegion: String,
        phone: String,
        invoiceNumber: String,
        pin: String,
        waterHour: Int,
        waterMinute: Int,
    ) {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = p.edit()
            .putBoolean(KEY_SETUP_DONE, true)
            .putString(KEY_NAME, displayName.trim().take(80))
            .putString(KEY_FARM, farmName.trim().take(80))
            .putString(KEY_TOWN, town.trim().take(60))
            .putString(KEY_REGION, kplcRegion.trim().ifBlank { "Nairobi" })
            .putString(KEY_PHONE, phone.trim().take(24))
            .putString(KEY_INVOICE, invoiceNumber.trim().uppercase().take(40))
            .putInt(KEY_WATER_HOUR, waterHour.coerceIn(0, 23))
            .putInt(KEY_WATER_MIN, waterMinute.coerceIn(0, 59))

        if (pin.length >= 4) {
            val salt = generateSalt()
            val hash = hashPin(pin, salt)
            editor.putString(KEY_PIN_SALT, salt)
            editor.putString(KEY_PIN_HASH, hash)
        }
        editor.apply()
    }

    fun linkSignedInUserId(context: Context, userId: String) {
        if (userId.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_ID, userId)
            .apply()
    }

    fun updatePin(context: Context, newPin: String): Boolean {
        val clean = newPin.trim()
        if (clean.length !in 4..6 || !clean.all { it.isDigit() }) return false
        val salt = generateSalt()
        val hash = hashPin(clean, salt)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .apply()
        return true
    }

    fun hasPin(context: Context): Boolean {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !p.getString(KEY_PIN_HASH, null).isNullOrBlank()
    }

    fun verifyPin(context: Context, pinInput: String): Boolean {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val salt = p.getString(KEY_PIN_SALT, null) ?: return false
        val savedHash = p.getString(KEY_PIN_HASH, null) ?: return false
        return constantTimeEquals(savedHash, hashPin(pinInput.trim(), salt))
    }

    fun verifyPhoneAndPin(context: Context, phoneInput: String, pinInput: String): Boolean {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedPhone = p.getString(KEY_PHONE, "").orEmpty()
        if (savedPhone.isBlank()) return false
        val phoneMatches = normalizePhone(savedPhone) == normalizePhone(phoneInput) &&
            normalizePhone(phoneInput).length >= 9
        return phoneMatches && verifyPin(context, pinInput)
    }

    fun setActiveSession(context: Context, userId: String) {
        if (userId.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_ID, userId)
            .putBoolean("stay_signed_in", true)
            .apply()
    }

    fun clearActiveSession(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("stay_signed_in", false)
            .apply()
    }

    fun getActiveSessionUserId(context: Context): String? {
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!p.getBoolean("stay_signed_in", false)) return null
        return p.getString(KEY_USER_ID, null)?.takeIf { it.isNotBlank() }
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashPin(pin: String, saltBase64: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var current = "$saltBase64:$pin:hatchpulse_v1".toByteArray(Charsets.UTF_8)
        // Multiple rounds for basic local brute-force hardening
        repeat(1000) {
            current = digest.digest(current)
            digest.reset()
        }
        return Base64.encodeToString(current, Base64.NO_WRAP)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
