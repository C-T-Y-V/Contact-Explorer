/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import android.telecom.Call
import com.example.contactexplorer.feature.calling.ActiveCallState
import com.example.contactexplorer.feature.calling.CallStateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallStateManagerTest {

    @Test
    fun `formattedDuration formats minutes and seconds correctly`() {
        val state1 = ActiveCallState(durationSeconds = 45)
        assertEquals("00:45", state1.formattedDuration)

        val state2 = ActiveCallState(durationSeconds = 125)
        assertEquals("02:05", state2.formattedDuration)

        val state3 = ActiveCallState(durationSeconds = 3665)
        assertEquals("01:01:05", state3.formattedDuration)
    }

    @Test
    fun `stateLabel reflects call states accurately`() {
        val dialing = ActiveCallState(state = Call.STATE_DIALING)
        assertEquals("Calling…", dialing.stateLabel)

        val ringing = ActiveCallState(state = Call.STATE_RINGING)
        assertEquals("Incoming Call…", ringing.stateLabel)

        val active = ActiveCallState(state = Call.STATE_ACTIVE, durationSeconds = 10)
        assertEquals("00:10", active.stateLabel)

        val hold = ActiveCallState(state = Call.STATE_HOLDING)
        assertEquals("On Hold", hold.stateLabel)

        val disconnected = ActiveCallState(state = Call.STATE_DISCONNECTED)
        assertEquals("Call Ended", disconnected.stateLabel)
    }

    @Test
    fun `simulateTestCall initiates dialing state and caller info`() {
        CallStateManager.simulateTestCall("CTYV Architect", "+91 99999 88888", isIncoming = false)
        val state = CallStateManager.callState.value
        assertNotNull(state)
        assertEquals("CTYV Architect", state?.callerName)
        assertEquals("+91 99999 88888", state?.phoneNumber)
        assertEquals(Call.STATE_DIALING, state?.state)
        assertFalse(state?.isIncoming ?: true)

        // Test mute toggle
        CallStateManager.toggleMute()
        assertTrue(CallStateManager.callState.value?.isMuted == true)

        // Test speaker toggle
        CallStateManager.toggleSpeaker()
        assertTrue(CallStateManager.callState.value?.isSpeakerOn == true)

        // End simulation
        CallStateManager.endSimulation()
    }

    @Test
    fun `simulateAddSecondCall, swapCalls, and mergeCalls manage multi-party conference`() {
        CallStateManager.simulateTestCall("Primary Caller", "+15551111111", isIncoming = false)
        
        // Add second call
        CallStateManager.simulateAddSecondCall("Secondary Line", "+15552222222")
        val twoCalls = CallStateManager.callState.value
        assertNotNull(twoCalls)
        assertEquals("Secondary Line", twoCalls?.callerName)
        assertEquals("+15552222222", twoCalls?.phoneNumber)
        assertNotNull(twoCalls?.heldCall)
        assertEquals("Primary Caller", twoCalls?.heldCall?.callerName)
        assertEquals("+15551111111", twoCalls?.heldCall?.phoneNumber)
        assertTrue(twoCalls?.hasHeldCall == true)

        // Swap calls
        CallStateManager.swapCalls()
        val swapped = CallStateManager.callState.value
        assertEquals("Primary Caller", swapped?.callerName)
        assertEquals("+15551111111", swapped?.phoneNumber)
        assertEquals("Secondary Line", swapped?.heldCall?.callerName)
        assertEquals("+15552222222", swapped?.heldCall?.phoneNumber)

        // Merge calls into conference
        CallStateManager.mergeCalls()
        val merged = CallStateManager.callState.value
        assertNotNull(merged)
        assertTrue(merged?.isConference == true)
        assertEquals(2, merged?.conferenceCount)
        assertEquals("Conference Call (2 lines)", merged?.stateLabel)
        assertFalse(merged?.hasHeldCall ?: true)
        assertNotNull(merged?.connectedAtMillis)

        // Clean up
        CallStateManager.endSimulation()
    }

    @Test
    fun `connectedAtMillis is null while ringing or dialing and set on answer`() {
        CallStateManager.simulateTestCall("Incoming Caller", "+91 98765 00001", isIncoming = true)
        val ringing = CallStateManager.callState.value
        assertEquals(null, ringing?.connectedAtMillis)

        CallStateManager.answer()
        val active = CallStateManager.callState.value
        assertNotNull(active?.connectedAtMillis)
        assertTrue(active?.isActive == true)

        CallStateManager.endSimulation()
    }
}
