/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Enterprise Speed Dial Repository.
 * Manages rapid-dial mappings for keys 1 through 9.
 * Slot 1 is universally assigned to Voicemail.
 * Slots 2-9 are configurable by the user and persisted in SharedPreferences.
 */
class SpeedDialRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _speedDials = MutableStateFlow<Map<Int, SpeedDialEntry>>(emptyMap())
    val speedDials: StateFlow<Map<Int, SpeedDialEntry>> = _speedDials.asStateFlow()

    init {
        loadSpeedDials()
    }

    /**
     * Loads current speed dial state from persistent storage into the reactive StateFlow.
     */
    fun loadSpeedDials(): Map<Int, SpeedDialEntry> {
        val result = mutableMapOf<Int, SpeedDialEntry>()

        // Slot 1: Voicemail
        val customVoicemail = prefs.getString(KEY_VOICEMAIL_OVERRIDE, "") ?: ""
        val carrierVoicemail = getCarrierVoicemailNumber()
        val voicemailNum = customVoicemail.ifBlank { carrierVoicemail ?: "voicemail:" }
        result[1] = SpeedDialEntry(
            digit = 1,
            contactId = null,
            contactName = "Voicemail",
            phoneNumber = voicemailNum,
            isVoicemail = true
        )

        // Slots 2 through 9: User-assigned speed dials
        for (digit in 2..9) {
            val raw = prefs.getString(keyForDigit(digit), null)
            if (!raw.isNullOrBlank()) {
                runCatching {
                    val obj = JSONObject(raw)
                    result[digit] = SpeedDialEntry(
                        digit = digit,
                        contactId = obj.optString("contactId").takeIf { it.isNotBlank() },
                        contactName = obj.optString("contactName", ""),
                        phoneNumber = obj.optString("phoneNumber", ""),
                        isVoicemail = false
                    )
                }
            }
        }

        _speedDials.value = result
        return result
    }

    /**
     * Attempts to query carrier voicemail number from Android TelephonyManager safely.
     * READ_PHONE_STATE is intentionally omitted from the manifest (least-privilege design),
     * falling back to custom override or "voicemail:" URI when not granted.
     */
    @SuppressLint("MissingPermission")
    fun getCarrierVoicemailNumber(): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        return runCatching {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            tm?.voiceMailNumber?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    /**
     * Retrieves any user-configured custom voicemail number.
     */
    fun getCustomVoicemailNumber(): String {
        return prefs.getString(KEY_VOICEMAIL_OVERRIDE, "") ?: ""
    }

    /**
     * Customizes the Voicemail number (slot 1).
     */
    fun setCustomVoicemailNumber(number: String) {
        val clean = number.trim()
        if (clean.isBlank()) {
            prefs.edit().remove(KEY_VOICEMAIL_OVERRIDE).apply()
        } else {
            prefs.edit().putString(KEY_VOICEMAIL_OVERRIDE, clean).apply()
        }
        loadSpeedDials()
    }

    /**
     * Assigns a contact and phone number to a speed dial slot (2..9).
     */
    fun assignSpeedDial(
        digit: Int,
        contactId: String?,
        contactName: String,
        phoneNumber: String
    ): Boolean {
        if (digit !in 2..9) return false
        val cleanPhone = phoneNumber.trim()
        if (cleanPhone.isBlank()) return false

        val obj = JSONObject().apply {
            put("contactId", contactId ?: "")
            put("contactName", contactName.trim())
            put("phoneNumber", cleanPhone)
        }
        prefs.edit().putString(keyForDigit(digit), obj.toString()).apply()
        loadSpeedDials()
        return true
    }

    /**
     * Unassigns an existing speed dial slot (2..9).
     */
    fun removeSpeedDial(digit: Int): Boolean {
        if (digit !in 2..9) return false
        prefs.edit().remove(keyForDigit(digit)).apply()
        loadSpeedDials()
        return true
    }

    /**
     * Clears all user-assigned speed dials (slots 2..9).
     */
    fun clearAllSpeedDials() {
        val editor = prefs.edit()
        for (digit in 2..9) {
            editor.remove(keyForDigit(digit))
        }
        editor.apply()
        loadSpeedDials()
    }

    /**
     * Finds the speed dial slot assigned to a specific contact ID, if any.
     */
    fun findSlotForContact(contactId: String): Int? {
        if (contactId.isBlank()) return null
        return _speedDials.value.entries.firstOrNull { it.value.contactId == contactId }?.key
    }

    private fun keyForDigit(digit: Int): String = "speed_dial_slot_$digit"

    companion object {
        private const val PREFS_NAME = "contact_explorer_speed_dial_prefs"
        private const val KEY_VOICEMAIL_OVERRIDE = "voicemail_number_override"
    }
}
