/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import com.example.contactexplorer.data.CallRecording
import com.example.contactexplorer.feature.calling.AudioPlaybackState
import com.example.contactexplorer.feature.calling.CallAudioPlayer
import com.example.contactexplorer.feature.calling.CallRecordingEngine
import com.example.contactexplorer.feature.calling.CallStateManager
import com.example.contactexplorer.feature.calling.PhoneNumberMatcher
import com.example.contactexplorer.feature.calling.RecordingAudioSourcePreference
import com.example.contactexplorer.feature.calling.RecordingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallRecordingTest {

    @Test
    fun `CallRecording entity formats duration and file size properly`() {
        val recording = CallRecording(
            id = 42L,
            contactId = "ct-123",
            phoneNumber = "+91 98765 43210",
            contactName = "Priyanshu Sharma",
            filePath = "/data/user/0/com.example.contactexplorer/files/call_recordings/rec_42.m4a",
            durationSeconds = 125L, // 2 mins 5 secs
            fileSizeBytes = 1048576L * 2, // 2.0 MB
            recordedAt = 1700000000000L,
            label = "Tablets / Rx",
            audioSource = "VOICE_COMMUNICATION"
        )

        assertEquals("02:05", recording.durationFormatted)
        assertEquals("2.0 MB", recording.fileSizeFormatted)
        assertEquals(42L, recording.id)
        assertEquals("Priyanshu Sharma", recording.contactName)
        assertEquals("+91 98765 43210", recording.phoneNumber)
        assertEquals("Tablets / Rx", recording.label)
        assertEquals("VOICE_COMMUNICATION", recording.audioSource)
    }

    @Test
    fun `CallRecording formats small file sizes in KB and Bytes`() {
        val byteRec = CallRecording(
            phoneNumber = "+15551234567",
            filePath = "/fake/path",
            durationSeconds = 10L,
            fileSizeBytes = 512L
        )
        assertEquals("512 B", byteRec.fileSizeFormatted)

        val kbRec = CallRecording(
            phoneNumber = "+15551234567",
            filePath = "/fake/path",
            durationSeconds = 30L,
            fileSizeBytes = 153600L // 150 KB
        )
        assertEquals("150.0 KB", kbRec.fileSizeFormatted)
    }

    @Test
    fun `CallRecordingEngine state transitions, metadata, and simulation work accurately`() {
        var callbackReceived: CallRecording? = null
        CallRecordingEngine.onRecordingFinished = { rec ->
            callbackReceived = rec
        }

        // Initially Idle
        assertTrue(CallRecordingEngine.isIdle)
        assertFalse(CallRecordingEngine.isRecording)
        assertEquals(RecordingState.IDLE, CallRecordingEngine.recordingState.value)

        // Start Simulated Recording with contactId and label
        CallRecordingEngine.simulateStart(
            name = "Dr. Sharma",
            number = "+91 98765 43210",
            contactId = "ct-doc-1",
            label = "Initial"
        )
        assertTrue(CallRecordingEngine.isRecording)
        assertFalse(CallRecordingEngine.isIdle)
        assertEquals(RecordingState.RECORDING, CallRecordingEngine.recordingState.value)

        // Update metadata mid-recording
        CallRecordingEngine.updateMetadata(label = "Tablets / Rx")
        assertEquals("Tablets / Rx", CallRecordingEngine.activeLabel.value)

        // Increment duration
        CallRecordingEngine.simulateIncrementDuration(75) // 1 min 15 sec
        assertEquals(75L, CallRecordingEngine.durationSeconds.value)
        assertEquals("01:15", CallRecordingEngine.formattedDuration)

        // Pause
        CallRecordingEngine.pauseRecording()
        assertTrue(CallRecordingEngine.isPaused)
        assertFalse(CallRecordingEngine.isRecording)
        assertEquals(RecordingState.PAUSED, CallRecordingEngine.recordingState.value)

        // Resume
        CallRecordingEngine.resumeRecording()
        assertTrue(CallRecordingEngine.isRecording)
        assertFalse(CallRecordingEngine.isPaused)
        assertEquals(RecordingState.RECORDING, CallRecordingEngine.recordingState.value)

        // Stop
        val result = CallRecordingEngine.stopRecording()
        assertNotNull(result)
        assertEquals("+91 98765 43210", result?.phoneNumber)
        assertEquals("Dr. Sharma", result?.contactName)
        assertEquals("ct-doc-1", result?.contactId)
        assertEquals("Tablets / Rx", result?.label)
        assertEquals(75L, result?.durationSeconds)

        // Verify callback
        assertNotNull(callbackReceived)
        assertEquals("+91 98765 43210", callbackReceived?.phoneNumber)

        // Cleaned up state
        assertTrue(CallRecordingEngine.isIdle)
        assertFalse(CallRecordingEngine.isRecording)
        assertEquals(0L, CallRecordingEngine.durationSeconds.value)
        assertEquals("", CallRecordingEngine.activeLabel.value)

        // Cleanup listener
        CallRecordingEngine.onRecordingFinished = null
    }

    @Test
    fun `CallStateManager disconnect stops paused recording as well`() {
        var stoppedRec: CallRecording? = null
        CallRecordingEngine.onRecordingFinished = { stoppedRec = it }

        CallStateManager.simulateTestCall("Dr. Verma", "+919988776655")
        CallRecordingEngine.simulateStart("Dr. Verma", "+919988776655", contactId = "doc-9")
        CallRecordingEngine.pauseRecording()
        assertTrue(CallRecordingEngine.isPaused)

        CallStateManager.endSimulation()

        assertTrue(CallRecordingEngine.isIdle)
        assertNotNull(stoppedRec)
        assertEquals("doc-9", stoppedRec?.contactId)
        assertNull(CallRecordingEngine.stopRecording())

        CallRecordingEngine.onRecordingFinished = null
    }

    @Test
    fun `AudioPlaybackState computes progress, time strings, and error state accurately`() {
        val stateZero = AudioPlaybackState(
            isPlaying = false,
            currentPositionMs = 0,
            totalDurationMs = 0
        )
        assertEquals(0f, stateZero.progress, 0.001f)
        assertEquals("00:00", stateZero.formattedCurrent)
        assertEquals("00:00", stateZero.formattedTotal)
        assertNull(stateZero.errorMessage)

        val stateHalf = AudioPlaybackState(
            isPlaying = true,
            currentPositionMs = 30000,
            totalDurationMs = 60000,
            activeFilePath = "/audio/test.m4a"
        )
        assertEquals(0.5f, stateHalf.progress, 0.001f)
        assertEquals("00:30", stateHalf.formattedCurrent)
        assertEquals("01:00", stateHalf.formattedTotal)

        val statePast = AudioPlaybackState(
            isPlaying = true,
            currentPositionMs = 75000,
            totalDurationMs = 60000
        )
        assertEquals(1.0f, statePast.progress, 0.001f)
        assertEquals("01:15", statePast.formattedCurrent)

        val stateErr = AudioPlaybackState(errorMessage = "Audio file missing or empty.")
        assertEquals("Audio file missing or empty.", stateErr.errorMessage)
        assertEquals("1.0x", stateErr.formattedSpeed)
        assertEquals("1.5x", AudioPlaybackState(playbackSpeed = 1.5f).formattedSpeed)
        assertEquals("1.25x", AudioPlaybackState(playbackSpeed = 1.25f).formattedSpeed)

        CallAudioPlayer.release()
        assertEquals(1.0f, CallAudioPlayer.playbackState.value.playbackSpeed, 0.001f)
        assertEquals(1.25f, CallAudioPlayer.cyclePlaybackSpeed(), 0.001f)
        assertEquals(1.5f, CallAudioPlayer.cyclePlaybackSpeed(), 0.001f)
        assertEquals(2.0f, CallAudioPlayer.cyclePlaybackSpeed(), 0.001f)
        assertEquals(0.75f, CallAudioPlayer.cyclePlaybackSpeed(), 0.001f)
        assertEquals(1.0f, CallAudioPlayer.cyclePlaybackSpeed(), 0.001f)
        CallAudioPlayer.release()
    }

    @Test
    fun `Recording search filter matches contact name, number, and label`() {
        val list = listOf(
            CallRecording(id = 1L, contactName = "Alice Smith", phoneNumber = "+15551112222", filePath = "/p1", label = "Prescription"),
            CallRecording(id = 2L, contactName = "Bob Jones", phoneNumber = "+919876543210", filePath = "/p2", label = "Tablets dosage"),
            CallRecording(id = 3L, contactName = "Unknown Caller", phoneNumber = "5559998888", filePath = "/p3")
        )

        val queryLabel = "tablets"
        val filteredLabel = list.filter {
            it.contactName.contains(queryLabel, ignoreCase = true) ||
                it.phoneNumber.contains(queryLabel) ||
                it.label.contains(queryLabel, ignoreCase = true)
        }
        assertEquals(1, filteredLabel.size)
        assertEquals("Bob Jones", filteredLabel.first().contactName)

        val queryNumber = "555111"
        val filteredNumber = list.filter {
            it.contactName.contains(queryNumber, ignoreCase = true) ||
                it.phoneNumber.contains(queryNumber) ||
                it.label.contains(queryNumber, ignoreCase = true)
        }
        assertEquals(1, filteredNumber.size)
        assertEquals("Alice Smith", filteredNumber.first().contactName)
    }

    @Test
    fun `PhoneNumberMatcher handles formatted country codes and short numbers accurately`() {
        assertTrue(PhoneNumberMatcher.matches("+91 98765 43210", "9876543210"))
        assertTrue(PhoneNumberMatcher.matches("09876543210", "+91-98765-43210"))
        assertTrue(PhoneNumberMatcher.matches("011 23456789", "+91 11 23456789"))
        assertTrue(PhoneNumberMatcher.matches("100", "100"))
        assertFalse(PhoneNumberMatcher.matches("100", "91100"))
        assertFalse(PhoneNumberMatcher.matches("", "9876543210"))
        assertFalse(PhoneNumberMatcher.matches("+91 98765 43210", "+91 98765 00000"))
    }

    @Test
    fun `buildAudioSourceCandidates bypasses echo-cancelling VOICE_COMMUNICATION by default`() {
        val autoWithUnprocessed = CallRecordingEngine.buildAudioSourceCandidates(
            preference = RecordingAudioSourcePreference.AUTO_NO_AEC,
            supportsUnprocessed = true
        ).map { it.second }
        assertEquals(
            listOf("VOICE_RECOGNITION", "MIC", "UNPROCESSED", "VOICE_COMMUNICATION"),
            autoWithUnprocessed
        )

        val autoWithoutUnprocessed = CallRecordingEngine.buildAudioSourceCandidates(
            preference = RecordingAudioSourcePreference.AUTO_NO_AEC,
            supportsUnprocessed = false
        ).map { it.second }
        assertEquals(
            listOf("VOICE_RECOGNITION", "MIC", "VOICE_COMMUNICATION"),
            autoWithoutUnprocessed
        )

        val rawUnprocessedFirst = CallRecordingEngine.buildAudioSourceCandidates(
            preference = RecordingAudioSourcePreference.UNPROCESSED,
            supportsUnprocessed = true
        ).map { it.second }
        assertEquals("UNPROCESSED", rawUnprocessedFirst.first())
        assertEquals(4, rawUnprocessedFirst.size)

        val micFirst = CallRecordingEngine.buildAudioSourceCandidates(
            preference = RecordingAudioSourcePreference.MIC,
            supportsUnprocessed = false
        ).map { it.second }
        assertEquals(listOf("MIC", "VOICE_RECOGNITION", "VOICE_COMMUNICATION"), micFirst)

        val voiceCallFirst = CallRecordingEngine.buildAudioSourceCandidates(
            preference = RecordingAudioSourcePreference.SYSTEM_VOICE_CALL,
            supportsUnprocessed = false
        ).map { it.second }
        assertEquals(
            listOf("VOICE_CALL", "VOICE_RECOGNITION", "MIC", "VOICE_COMMUNICATION"),
            voiceCallFirst
        )
    }
}
