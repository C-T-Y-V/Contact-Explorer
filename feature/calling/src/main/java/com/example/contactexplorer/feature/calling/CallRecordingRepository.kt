/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.content.Context
import android.net.Uri
import com.example.contactexplorer.data.CallRecording
import com.example.contactexplorer.data.ExplorerDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Enterprise Call Recording Repository.
 * Manages database persistence and physical audio file management for telephony recordings.
 */
class CallRecordingRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dao = ExplorerDatabase.get(appContext).explorerDao()

    val allRecordings: Flow<List<CallRecording>> = dao.observeRecordings()

    fun observeRecordingsForNumber(phoneNumber: String): Flow<List<CallRecording>> {
        val clean = phoneNumber.trim()
        return dao.observeRecordings().map { list ->
            list.filter { PhoneNumberMatcher.matches(it.phoneNumber, clean) }
        }
    }

    fun observeRecordingsForContact(contactId: String): Flow<List<CallRecording>> {
        return dao.observeRecordingsForContact(contactId)
    }

    /**
     * Observes recordings linked by [contactId] or matching any of the contact's [phoneNumbers].
     */
    fun observeRecordingsForContactOrNumbers(
        contactId: String,
        phoneNumbers: List<String>
    ): Flow<List<CallRecording>> {
        val cleanNumbers = phoneNumbers.filter { it.isNotBlank() }
        return dao.observeRecordings().map { list ->
            list.filter { rec ->
                rec.contactId == contactId ||
                    (rec.phoneNumber.isNotBlank() && cleanNumbers.any { PhoneNumberMatcher.matches(it, rec.phoneNumber) })
            }
        }
    }

    suspend fun saveRecording(recording: CallRecording): Long = withContext(Dispatchers.IO) {
        dao.saveRecording(recording)
    }

    suspend fun insertRecording(recording: CallRecording): Long = saveRecording(recording)

    suspend fun updateLabel(id: Long, label: String) = withContext(Dispatchers.IO) {
        dao.updateRecordingLabel(id, label.trim())
    }

    suspend fun exportRecordingToUri(filePath: String, destinationUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val source = File(filePath)
        if (!source.exists() || source.length() == 0L) return@withContext false
        runCatching {
            appContext.contentResolver.openOutputStream(destinationUri)?.use { output ->
                source.inputStream().use { input ->
                    input.copyTo(output)
                }
            } ?: return@withContext false
            true
        }.getOrDefault(false)
    }

    suspend fun deleteRecording(id: Long, filePath: String? = null) = withContext(Dispatchers.IO) {
        dao.deleteRecording(id)
        if (!filePath.isNullOrBlank()) {
            runCatching {
                val file = File(filePath)
                if (file.exists()) {
                    file.delete()
                }
            }
        }
    }
}
