/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import androidx.core.content.ContextCompat
import com.example.contactexplorer.data.Contact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Enterprise repository managing read/write interactions with Android's system CallLog provider.
 */
class TelephonyCallLogRepository(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    fun hasCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun getCallLogs(
        contacts: List<Contact> = emptyList(),
        limit: Int = 300
    ): List<TelephonyCallRecord> = withContext(Dispatchers.IO) {
        if (!hasCallLogPermission()) return@withContext emptyList()

        // High-speed lookup index for contacts matching by trailing 10 digits
        val contactByDigits = mutableMapOf<String, Contact>()
        for (contact in contacts) {
            val primaryDigits = contact.primaryPhone.filter { it.isDigit() }
            if (primaryDigits.length >= 6) {
                contactByDigits[primaryDigits.takeLast(10)] = contact
            }
            for (p in contact.phones) {
                val pDigits = p.value.filter { it.isDigit() }
                if (pDigits.length >= 6) {
                    contactByDigits[pDigits.takeLast(10)] = contact
                }
            }
        }

        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.IS_READ
        )

        val results = mutableListOf<TelephonyCallRecord>()

        runCatching {
            val cursor: Cursor? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val bundle = Bundle().apply {
                    putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
                    putStringArray(
                        ContentResolver.QUERY_ARG_SORT_COLUMNS,
                        arrayOf(CallLog.Calls.DATE)
                    )
                    putInt(
                        ContentResolver.QUERY_ARG_SORT_DIRECTION,
                        ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
                    )
                }
                resolver.query(CallLog.Calls.CONTENT_URI, projection, bundle, null)
            } else {
                resolver.query(
                    CallLog.Calls.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${CallLog.Calls.DATE} DESC LIMIT $limit"
                )
            }

            cursor?.use { c ->
                val idIdx = c.getColumnIndex(CallLog.Calls._ID)
                val numIdx = c.getColumnIndex(CallLog.Calls.NUMBER)
                val nameIdx = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val typeIdx = c.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = c.getColumnIndex(CallLog.Calls.DATE)
                val durIdx = c.getColumnIndex(CallLog.Calls.DURATION)
                val readIdx = c.getColumnIndex(CallLog.Calls.IS_READ)

                while (c.moveToNext()) {
                    val id = if (idIdx != -1) c.getLong(idIdx) else 0L
                    val rawNumber = if (numIdx != -1) c.getString(numIdx).orEmpty() else ""
                    val cachedName = if (nameIdx != -1) c.getString(nameIdx) else null
                    val rawType = if (typeIdx != -1) c.getInt(typeIdx) else 0
                    val date = if (dateIdx != -1) c.getLong(dateIdx) else 0L
                    val duration = if (durIdx != -1) c.getLong(durIdx) else 0L
                    val isRead = if (readIdx != -1) c.getInt(readIdx) == 1 else true

                    val callType = when (rawType) {
                        CallLog.Calls.INCOMING_TYPE -> TelephonyCallType.INCOMING
                        CallLog.Calls.OUTGOING_TYPE -> TelephonyCallType.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> TelephonyCallType.MISSED
                        CallLog.Calls.VOICEMAIL_TYPE -> TelephonyCallType.VOICEMAIL
                        CallLog.Calls.REJECTED_TYPE -> TelephonyCallType.REJECTED
                        CallLog.Calls.BLOCKED_TYPE -> TelephonyCallType.BLOCKED
                        7 -> TelephonyCallType.INCOMING // ANSWERED_EXTERNALLY_TYPE on API 24+
                        else -> TelephonyCallType.UNKNOWN
                    }

                    val cleanDigits = rawNumber.filter { it.isDigit() }
                    val matchedContact = if (cleanDigits.length >= 6) {
                        contactByDigits[cleanDigits.takeLast(10)]
                    } else null

                    results.add(
                        TelephonyCallRecord(
                            id = id,
                            number = rawNumber,
                            cachedName = cachedName,
                            type = callType,
                            timestamp = date,
                            durationSeconds = duration,
                            matchedContact = matchedContact,
                            isRead = isRead
                        )
                    )
                }
            }
        }

        results
    }

    suspend fun deleteCallLog(callId: Long): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.withAppendedPath(CallLog.Calls.CONTENT_URI, callId.toString())
            resolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun clearAllCallLogs(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            resolver.delete(CallLog.Calls.CONTENT_URI, null, null) > 0
        }.getOrDefault(false)
    }
}
