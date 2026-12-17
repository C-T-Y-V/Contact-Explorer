/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.content.Context
import com.example.contactexplorer.data.CallNote
import com.example.contactexplorer.data.ExplorerDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Enterprise Call Notes Repository.
 * Manages scratchpad notes and logs created during or after telephony calls.
 */
class CallNoteRepository(context: Context) {

    private val dao = ExplorerDatabase.get(context).explorerDao()

    val allNotes: Flow<List<CallNote>> = dao.observeCallNotes()

    fun observeNotesForNumber(phoneNumber: String): Flow<List<CallNote>> {
        return dao.observeNotesForNumber(phoneNumber.trim())
    }

    fun observeNotesForContact(contactId: String): Flow<List<CallNote>> {
        return dao.observeNotesForContact(contactId)
    }

    suspend fun saveNote(
        contactId: String? = null,
        phoneNumber: String,
        contactName: String,
        noteText: String,
        tag: String = "General",
        callDuration: Long = 0L
    ): Long = withContext(Dispatchers.IO) {
        val note = CallNote(
            contactId = contactId,
            phoneNumber = phoneNumber.trim(),
            contactName = contactName.trim(),
            noteText = noteText.trim(),
            tag = tag.trim().ifBlank { "General" },
            createdAt = System.currentTimeMillis(),
            callDuration = callDuration
        )
        dao.saveCallNote(note)
    }

    suspend fun deleteNote(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteCallNote(id)
    }
}
