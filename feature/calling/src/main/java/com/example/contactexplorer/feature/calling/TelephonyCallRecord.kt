/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import com.example.contactexplorer.data.Contact
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Standard telephony call direction & outcome states.
 */
enum class TelephonyCallType(val label: String) {
    INCOMING("Incoming"),
    OUTGOING("Outgoing"),
    MISSED("Missed"),
    REJECTED("Rejected"),
    BLOCKED("Blocked"),
    VOICEMAIL("Voicemail"),
    UNKNOWN("Unknown")
}

/**
 * Enterprise Telephony Call Record representing a call log entry from Android's CallLog provider.
 */
data class TelephonyCallRecord(
    val id: Long,
    val number: String,
    val cachedName: String? = null,
    val type: TelephonyCallType,
    val timestamp: Long,
    val durationSeconds: Long,
    val matchedContact: Contact? = null,
    val isRead: Boolean = true
) {
    val displayName: String
        get() = matchedContact?.name
            ?: cachedName?.takeIf { it.isNotBlank() }
            ?: number.ifBlank { "Unknown Caller" }

    val isSavedContact: Boolean
        get() = matchedContact != null

    val isMissedOrRejected: Boolean
        get() = type == TelephonyCallType.MISSED || type == TelephonyCallType.REJECTED

    val formattedDuration: String
        get() {
            if (isMissedOrRejected) return "Missed call"
            if (durationSeconds <= 0) return "0s"
            val mins = durationSeconds / 60
            val secs = durationSeconds % 60
            return when {
                mins > 0 && secs > 0 -> "${mins}m ${secs}s"
                mins > 0 -> "${mins}m"
                else -> "${secs}s"
            }
        }

    val formattedTimestamp: String
        get() {
            if (timestamp <= 0L) return ""
            val now = Calendar.getInstance()
            val callTime = Calendar.getInstance().apply { timeInMillis = timestamp }

            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            val formattedTime = timeFormat.format(Date(timestamp))

            return when {
                now.get(Calendar.YEAR) == callTime.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == callTime.get(Calendar.DAY_OF_YEAR) -> {
                    "Today, $formattedTime"
                }
                now.get(Calendar.YEAR) == callTime.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) - callTime.get(Calendar.DAY_OF_YEAR) == 1 -> {
                    "Yesterday, $formattedTime"
                }
                now.get(Calendar.YEAR) == callTime.get(Calendar.YEAR) -> {
                    val monthDayFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                    monthDayFormat.format(Date(timestamp))
                }
                else -> {
                    val fullDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                    fullDateFormat.format(Date(timestamp))
                }
            }
        }
}
