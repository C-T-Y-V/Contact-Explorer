/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

/**
 * Enterprise Speed Dial slot model.
 *
 * @param digit Key digit on the dialpad (1 to 9). Digit 1 is universally reserved for Voicemail.
 * @param contactId ID of the contact in the address book (if known).
 * @param contactName Display name of the contact.
 * @param phoneNumber Phone number to dial.
 * @param isVoicemail Flag indicating whether this slot is carrier voicemail (slot 1).
 */
data class SpeedDialEntry(
    val digit: Int,
    val contactId: String? = null,
    val contactName: String = "",
    val phoneNumber: String = "",
    val isVoicemail: Boolean = (digit == 1)
) {
    val isAssigned: Boolean get() = isVoicemail || phoneNumber.isNotBlank()
    val displayName: String get() = if (isVoicemail) "Voicemail" else contactName.ifBlank { phoneNumber }
    val displaySubtitle: String get() = if (isVoicemail) {
        if (phoneNumber == "voicemail:") "Carrier Voicemail" else phoneNumber
    } else {
        phoneNumber
    }
}
