/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.telecom

import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.data.ContactEvent
import com.example.contactexplorer.data.ContactsRepository
import com.example.contactexplorer.data.ExplorerDatabase
import com.example.contactexplorer.feature.calling.BlockedNumberRepository
import com.example.contactexplorer.feature.calling.CallRecordingEngine
import com.example.contactexplorer.feature.calling.CallStateManager
import com.example.contactexplorer.feature.calling.PhoneNumberMatcher
import com.example.contactexplorer.ui.calling.InCallActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Enterprise Android Telecom InCallService.
 * Bound by the Android OS Telecom framework when Contact Explorer is the default phone app.
 */
class ExplorerInCallService : InCallService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var contactsRepository: ContactsRepository? = null

    override fun onCreate() {
        super.onCreate()
        CallStateManager.setInCallService(this)
        contactsRepository = ContactsRepository(applicationContext)

        serviceScope.launch {
            combine(
                CallStateManager.callState,
                CallRecordingEngine.recordingState
            ) { callState, recordingState ->
                // Ignore per-second duration ticks since SystemUI chronometer ticks natively.
                callState?.copy(durationSeconds = 0L) to recordingState
            }
                .distinctUntilChanged()
                .collect { (normalizedState, recordingState) ->
                    ActiveCallNotificationManager.update(
                        context = applicationContext,
                        callState = if (normalizedState == null) null else CallStateManager.callState.value,
                        recordingState = recordingState
                    )
                }
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallStateManager.setInCallService(this)

        serviceScope.launch {
            val rawNumber = call.details?.handle?.schemeSpecificPart.orEmpty()

            // Enterprise Spam Filter: Automatically reject blocked incoming callers
            if (call.state == Call.STATE_RINGING && rawNumber.isNotBlank()) {
                val blockedRepo = BlockedNumberRepository(applicationContext)
                if (blockedRepo.isBlocked(rawNumber)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        call.reject(Call.REJECT_REASON_DECLINED)
                    } else {
                        call.reject(false, null)
                    }
                    runCatching {
                        ExplorerDatabase.get(applicationContext).explorerDao().addEvent(
                            ContactEvent(
                                contactId = null,
                                contactName = rawNumber,
                                action = "SPAM_CALL_BLOCKED",
                                details = "Auto-rejected incoming call from blocked number: $rawNumber",
                                occurredAt = System.currentTimeMillis()
                            )
                        )
                    }
                    return@launch
                }
            }

            val resolvedContact = resolveCaller(rawNumber)
            CallStateManager.onCallAdded(
                call = call,
                resolvedCallerName = resolvedContact?.name,
                resolvedContactId = resolvedContact?.id
            )

            // Launch the In-Call Screen Activity
            val intent = Intent(this@ExplorerInCallService, InCallActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallStateManager.onCallRemoved(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        audioState?.let { CallStateManager.onAudioStateChanged(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        ActiveCallNotificationManager.cancel(applicationContext)
        CallStateManager.setInCallService(null)
        serviceScope.cancel()
    }

    private suspend fun resolveCaller(phoneNumber: String): Contact? {
        if (phoneNumber.isBlank()) return null
        return runCatching {
            contactsRepository?.loadContacts()?.firstOrNull { contact ->
                PhoneNumberMatcher.matches(phoneNumber, contact.primaryPhone) ||
                    contact.phones.any { p -> PhoneNumberMatcher.matches(phoneNumber, p.value) }
            }
        }.getOrNull()
    }
}
