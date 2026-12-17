/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.content.Context
import com.example.contactexplorer.data.CallReminder
import com.example.contactexplorer.data.ExplorerDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * Enterprise Call Follow-Up & Reminder Repository.
 * Manages scheduling, persistence, and status telemetry for call reminders.
 */
class CallReminderRepository(context: Context) {

    private val dao = ExplorerDatabase.get(context).explorerDao()

    val pendingReminders: Flow<List<CallReminder>> = dao.observePendingReminders()
    val allReminders: Flow<List<CallReminder>> = dao.observeAllReminders()

    fun observeRemindersForNumber(phoneNumber: String): Flow<List<CallReminder>> {
        return dao.observeRemindersForNumber(phoneNumber.trim())
    }

    suspend fun saveReminder(reminder: CallReminder): Long = withContext(Dispatchers.IO) {
        dao.saveReminder(reminder)
    }

    suspend fun scheduleQuick(
        phoneNumber: String,
        contactName: String = "",
        contactId: String? = null,
        minutesFromNow: Int,
        note: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val triggerTime = System.currentTimeMillis() + (minutesFromNow * 60 * 1000L)
        val reminder = CallReminder(
            contactId = contactId,
            phoneNumber = phoneNumber,
            contactName = contactName.ifBlank { phoneNumber },
            reminderTimeMillis = triggerTime,
            note = note.ifBlank { "Follow up call" }
        )
        dao.saveReminder(reminder)
    }

    suspend fun scheduleTomorrowMorning(
        phoneNumber: String,
        contactName: String = "",
        contactId: String? = null,
        note: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val calendar = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val reminder = CallReminder(
            contactId = contactId,
            phoneNumber = phoneNumber,
            contactName = contactName.ifBlank { phoneNumber },
            reminderTimeMillis = calendar.timeInMillis,
            note = note.ifBlank { "Call tomorrow morning" }
        )
        dao.saveReminder(reminder)
    }

    suspend fun markCompleted(id: Long, isCompleted: Boolean = true) = withContext(Dispatchers.IO) {
        dao.setReminderCompleted(id, isCompleted)
    }

    suspend fun deleteReminder(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteReminder(id)
    }
}
