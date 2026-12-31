/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Information regarding a held secondary call.
 */
data class HeldCallState(
    val phoneNumber: String,
    val callerName: String,
    val durationSeconds: Long = 0L,
    val contactId: String? = null
)

/**
 * Snapshot data class representing the state of an active or incoming phone call.
 */
data class ActiveCallState(
    val phoneNumber: String = "",
    val callerName: String = "",
    val state: Int = Call.STATE_DISCONNECTED,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isOnHold: Boolean = false,
    val durationSeconds: Long = 0L,
    val isIncoming: Boolean = false,
    val dtmfDigits: String = "",
    val heldCall: HeldCallState? = null,
    val isConference: Boolean = false,
    val conferenceCount: Int = 0,
    val contactId: String? = null,
    val connectedAtMillis: Long? = null
) {
    val isActive: Boolean get() = state == Call.STATE_ACTIVE
    val isRinging: Boolean get() = state == Call.STATE_RINGING
    val isDialing: Boolean get() = state == Call.STATE_DIALING || state == Call.STATE_CONNECTING
    val isConnected: Boolean get() = state != Call.STATE_DISCONNECTED && state != Call.STATE_NEW
    val hasHeldCall: Boolean get() = heldCall != null

    val stateLabel: String get() = when {
        isConference -> "Conference Call ($conferenceCount lines)"
        state == Call.STATE_RINGING -> "Incoming Call…"
        state == Call.STATE_DIALING -> "Calling…"
        state == Call.STATE_CONNECTING -> "Connecting…"
        state == Call.STATE_ACTIVE -> formattedDuration
        state == Call.STATE_HOLDING -> "On Hold"
        state == Call.STATE_DISCONNECTED -> "Call Ended"
        else -> "Call In Progress"
    }

    val formattedDuration: String get() {
        val minutes = durationSeconds / 60
        val seconds = durationSeconds % 60
        return if (minutes >= 60) {
            val hours = minutes / 60
            val remMinutes = minutes % 60
            String.format(Locale.US, "%02d:%02d:%02d", hours, remMinutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}

/**
 * Enterprise Telephony Call State Manager.
 * Orchestrates telephony call lifecycle events, audio routing, hold/mute states, and DTMF tones.
 */
object CallStateManager {

    private val scope = CoroutineScope(Dispatchers.Default)
    private var timerJob: Job? = null
    private var inCallServiceRef: InCallService? = null
    private var activeCall: Call? = null
    private var heldCallRef: Call? = null
    private var isSimulation: Boolean = false

    val isSimulationMode: Boolean get() = isSimulation

    private val _callState = MutableStateFlow<ActiveCallState?>(null)
    val callState: StateFlow<ActiveCallState?> = _callState.asStateFlow()

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, newState: Int) {
            updateFromCall(call, newState)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            val current = _callState.value ?: return
            val number = details.handle?.schemeSpecificPart ?: current.phoneNumber
            _callState.value = current.copy(phoneNumber = number)
        }
    }

    fun setInCallService(service: InCallService?) {
        inCallServiceRef = service
    }

    fun onCallAdded(
        call: Call,
        resolvedCallerName: String? = null,
        resolvedContactId: String? = null
    ) {
        val rawNumber = call.details?.handle?.schemeSpecificPart.orEmpty()
        val displayName = resolvedCallerName ?: call.details?.callerDisplayName ?: rawNumber
        val isIncoming = call.state == Call.STATE_RINGING

        // If there is already an active call, shift the previous call to held state
        if (activeCall != null && activeCall != call) {
            heldCallRef = activeCall
            val heldRaw = heldCallRef?.details?.handle?.schemeSpecificPart.orEmpty()
            val heldName = _callState.value?.callerName ?: heldRaw
            val heldContactId = _callState.value?.contactId

            activeCall = call
            call.registerCallback(callCallback)

            _callState.value = _callState.value?.copy(
                phoneNumber = rawNumber,
                callerName = displayName,
                contactId = resolvedContactId,
                state = call.state,
                isIncoming = isIncoming,
                heldCall = HeldCallState(
                    phoneNumber = heldRaw,
                    callerName = heldName,
                    durationSeconds = _callState.value?.durationSeconds ?: 0L,
                    contactId = heldContactId
                )
            )
            return
        }

        activeCall?.unregisterCallback(callCallback)
        activeCall = call
        heldCallRef = null
        isSimulation = false
        call.registerCallback(callCallback)

        _callState.value = ActiveCallState(
            phoneNumber = rawNumber,
            callerName = displayName,
            contactId = resolvedContactId,
            state = call.state,
            isIncoming = isIncoming,
            connectedAtMillis = if (call.state == Call.STATE_ACTIVE) System.currentTimeMillis() else null
        )

        if (call.state == Call.STATE_ACTIVE) {
            startDurationTimer()
        }
    }

    fun onCallRemoved(call: Call) {
        if (activeCall == call) {
            call.unregisterCallback(callCallback)
            if (heldCallRef != null) {
                // Resume held secondary call
                activeCall = heldCallRef
                heldCallRef = null
                activeCall?.unhold()
                val resumedNum = activeCall?.details?.handle?.schemeSpecificPart.orEmpty()
                val heldInfo = _callState.value?.heldCall
                _callState.value = _callState.value?.copy(
                    phoneNumber = resumedNum,
                    callerName = heldInfo?.callerName ?: resumedNum,
                    contactId = heldInfo?.contactId,
                    state = Call.STATE_ACTIVE,
                    isOnHold = false,
                    heldCall = null
                )
            } else {
                activeCall = null
                stopDurationTimer()
                if (!CallRecordingEngine.isIdle) {
                    CallRecordingEngine.requestStop()
                }
                _callState.value = _callState.value?.copy(state = Call.STATE_DISCONNECTED)

                scope.launch {
                    delay(1500)
                    if (activeCall == null && !isSimulation) {
                        _callState.value = null
                    }
                }
            }
        } else if (heldCallRef == call) {
            heldCallRef?.unregisterCallback(callCallback)
            heldCallRef = null
            _callState.value = _callState.value?.copy(heldCall = null)
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        val current = _callState.value ?: return
        val isSpeaker = (audioState.route == CallAudioState.ROUTE_SPEAKER)
        _callState.value = current.copy(
            isMuted = audioState.isMuted,
            isSpeakerOn = isSpeaker
        )
    }

    private fun updateFromCall(call: Call, newState: Int) {
        val current = _callState.value ?: return
        val isOnHold = (newState == Call.STATE_HOLDING)
        val connectedAt = when {
            newState == Call.STATE_ACTIVE -> current.connectedAtMillis ?: System.currentTimeMillis()
            newState == Call.STATE_DISCONNECTED -> null
            else -> current.connectedAtMillis
        }
        _callState.value = current.copy(
            state = newState,
            isOnHold = isOnHold,
            connectedAtMillis = connectedAt
        )

        if (newState == Call.STATE_ACTIVE && timerJob == null) {
            startDurationTimer()
        } else if (newState == Call.STATE_DISCONNECTED) {
            stopDurationTimer()
            if (heldCallRef == null && !CallRecordingEngine.isIdle) {
                CallRecordingEngine.requestStop()
            }
            scope.launch {
                delay(1500)
                if (activeCall == null && !isSimulation) {
                    _callState.value = null
                }
            }
        }
    }

    private fun startDurationTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(1000)
                _callState.value = _callState.value?.let { current ->
                    if (current.state == Call.STATE_ACTIVE) {
                        current.copy(durationSeconds = current.durationSeconds + 1)
                    } else current
                }
            }
        }
    }

    private fun stopDurationTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    // --- In-Call Action Dispatchers ---

    fun toggleMute() {
        val current = _callState.value ?: return
        val newMute = !current.isMuted
        inCallServiceRef?.setMuted(newMute)
        _callState.value = current.copy(isMuted = newMute)
    }

    fun setSpeaker(enabled: Boolean) {
        val current = _callState.value ?: return
        val targetRoute = if (enabled) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        inCallServiceRef?.setAudioRoute(targetRoute)
        _callState.value = current.copy(isSpeakerOn = enabled)
    }

    fun toggleSpeaker() {
        val current = _callState.value ?: return
        setSpeaker(!current.isSpeakerOn)
    }

    fun toggleHold() {
        val current = _callState.value ?: return
        val call = activeCall
        if (call != null) {
            if (call.state == Call.STATE_HOLDING) {
                call.unhold()
            } else {
                call.hold()
            }
        } else if (isSimulation) {
            _callState.value = current.copy(
                isOnHold = !current.isOnHold,
                state = if (current.isOnHold) Call.STATE_ACTIVE else Call.STATE_HOLDING
            )
        }
    }

    fun sendDtmf(digit: Char) {
        activeCall?.playDtmfTone(digit)
        scope.launch {
            delay(150)
            activeCall?.stopDtmfTone()
        }
        val current = _callState.value ?: return
        _callState.value = current.copy(dtmfDigits = current.dtmfDigits + digit)
    }

    fun answer() {
        activeCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
        val current = _callState.value ?: return
        _callState.value = current.copy(
            state = Call.STATE_ACTIVE,
            isIncoming = false,
            connectedAtMillis = current.connectedAtMillis ?: System.currentTimeMillis()
        )
        startDurationTimer()
    }

    fun reject(rejectWithMessage: Boolean = false, message: String? = null) {
        activeCall?.reject(rejectWithMessage, message)
        stopDurationTimer()
        _callState.value = _callState.value?.copy(state = Call.STATE_DISCONNECTED)
        scope.launch {
            delay(1200)
            _callState.value = null
        }
    }

    fun disconnect() {
        if (!CallRecordingEngine.isIdle) {
            CallRecordingEngine.requestStop()
        }
        activeCall?.disconnect()
        heldCallRef?.disconnect()
        heldCallRef = null
        stopDurationTimer()
        _callState.value = _callState.value?.copy(state = Call.STATE_DISCONNECTED)
        scope.launch {
            delay(1200)
            _callState.value = null
        }
    }

    // --- Conference & Multi-Party Methods ---

    fun mergeCalls() {
        val primary = activeCall
        val secondary = heldCallRef
        if (primary != null && secondary != null) {
            primary.conference(secondary)
            _callState.value = _callState.value?.copy(
                isConference = true,
                conferenceCount = 2,
                callerName = "Conference Call (2 lines)",
                heldCall = null
            )
        } else if (isSimulation) {
            val current = _callState.value ?: return
            val held = current.heldCall
            val primaryNum = current.phoneNumber
            val heldNum = held?.phoneNumber.orEmpty()
            _callState.value = current.copy(
                isConference = true,
                conferenceCount = 2,
                callerName = "Conference Call (2 lines)",
                phoneNumber = if (heldNum.isNotBlank()) "$primaryNum, $heldNum" else primaryNum,
                heldCall = null
            )
        }
    }

    fun swapCalls() {
        val primary = activeCall
        val secondary = heldCallRef
        if (primary != null && secondary != null) {
            primary.hold()
            secondary.unhold()
            activeCall = secondary
            heldCallRef = primary

            val newActiveNumber = secondary.details?.handle?.schemeSpecificPart.orEmpty()
            val newHeldNumber = primary.details?.handle?.schemeSpecificPart.orEmpty()
            val current = _callState.value ?: return
            val currentHeld = current.heldCall

            _callState.value = current.copy(
                phoneNumber = newActiveNumber,
                callerName = currentHeld?.callerName ?: newActiveNumber,
                contactId = currentHeld?.contactId,
                state = Call.STATE_ACTIVE,
                isOnHold = false,
                heldCall = HeldCallState(
                    phoneNumber = newHeldNumber,
                    callerName = current.callerName,
                    durationSeconds = current.durationSeconds,
                    contactId = current.contactId
                )
            )
        } else if (isSimulation) {
            val current = _callState.value ?: return
            val held = current.heldCall ?: return
            _callState.value = current.copy(
                phoneNumber = held.phoneNumber,
                callerName = held.callerName,
                contactId = held.contactId,
                heldCall = HeldCallState(
                    phoneNumber = current.phoneNumber,
                    callerName = current.callerName,
                    durationSeconds = current.durationSeconds,
                    contactId = current.contactId
                )
            )
        }
    }

    // --- Simulation Support for Testing ---

    fun simulateAddSecondCall(name: String, number: String) {
        val current = _callState.value ?: return
        _callState.value = current.copy(
            heldCall = HeldCallState(
                phoneNumber = current.phoneNumber,
                callerName = current.callerName,
                durationSeconds = current.durationSeconds
            ),
            phoneNumber = number,
            callerName = name,
            state = Call.STATE_ACTIVE,
            durationSeconds = 0L,
            isIncoming = false,
            isConference = false,
            connectedAtMillis = System.currentTimeMillis()
        )
    }

    fun simulateTestCall(name: String, number: String, isIncoming: Boolean = false) {
        isSimulation = true
        activeCall = null
        stopDurationTimer()

        _callState.value = ActiveCallState(
            phoneNumber = number,
            callerName = name,
            state = if (isIncoming) Call.STATE_RINGING else Call.STATE_DIALING,
            isIncoming = isIncoming
        )

        if (!isIncoming) {
            scope.launch {
                delay(2000)
                if (isSimulation && _callState.value?.state == Call.STATE_DIALING) {
                    _callState.value = _callState.value?.copy(
                        state = Call.STATE_ACTIVE,
                        connectedAtMillis = System.currentTimeMillis()
                    )
                    startDurationTimer()
                }
            }
        }
    }

    fun endSimulation() {
        isSimulation = false
        disconnect()
    }
}
