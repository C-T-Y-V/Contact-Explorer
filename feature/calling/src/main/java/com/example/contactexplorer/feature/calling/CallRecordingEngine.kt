/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.content.Context
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.edit
import com.example.contactexplorer.data.CallRecording
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Recording status enum for telephony audio capture.
 */
enum class RecordingState {
    IDLE,
    RECORDING,
    PAUSED
}

/**
 * Audio capture strategy for call/memo recording.
 * Defaults to [AUTO_NO_AEC] so recording avoids VoIP echo cancellation filtering out speaker audio.
 */
enum class RecordingAudioSourcePreference(
    val id: String,
    val title: String,
    val subtitle: String
) {
    AUTO_NO_AEC(
        id = "auto_no_aec",
        title = "Auto (Echo Cancel Off)",
        subtitle = "Uses Voice Recognition / Mic first so speaker audio is not filtered out."
    ),
    VOICE_RECOGNITION(
        id = "voice_recognition",
        title = "Voice Recognition",
        subtitle = "Disables call echo cancellation while keeping clear speech gain."
    ),
    MIC(
        id = "mic",
        title = "Standard Microphone",
        subtitle = "Direct mic capture without VoIP echo suppression."
    ),
    UNPROCESSED(
        id = "unprocessed",
        title = "Raw Unprocessed",
        subtitle = "Zero DSP filtering (best raw capture if supported; may be quieter)."
    ),
    SYSTEM_VOICE_CALL(
        id = "system_voice_call",
        title = "Direct Line / Rooted (VOICE_CALL)",
        subtitle = "Captures earpiece & mic directly when root/system privileges permit; falls back cleanly on stock Android."
    ),
    VOICE_COMMUNICATION(
        id = "voice_communication",
        title = "Voice Communication (AEC)",
        subtitle = "Standard VoIP mic path with echo cancellation enabled."
    );

    companion object {
        fun fromId(id: String?): RecordingAudioSourcePreference =
            entries.firstOrNull { it.id == id } ?: AUTO_NO_AEC
    }
}

/**
 * Result returned when attempting to start an audio recording session.
 */
sealed class RecordingStartResult {
    data class Started(
        val audioSourceLabel: String,
        val isSimulated: Boolean = false
    ) : RecordingStartResult()

    data object AlreadyRecording : RecordingStartResult()

    data class Failed(val reason: String) : RecordingStartResult()
}

/**
 * Events emitted by the recording engine / service for UI feedback.
 */
sealed class RecordingEvent {
    data class Saved(val recording: CallRecording) : RecordingEvent()
    data class Error(val message: String) : RecordingEvent()
}

/**
 * Enterprise Call Recording Engine.
 * Captures in-call or quick-memo audio with AAC/MPEG_4 encoding, multi-source fallback,
 * safe MediaRecorder lifecycle management, and explicit simulation support for tests.
 */
object CallRecordingEngine {

    const val SIMULATED_HEADER = "CTYV_SIMULATED_AUDIO_RECORDING"
    private const val PREFS_NAME = "call_recording_prefs"
    private const val KEY_AUDIO_SOURCE_PREF = "audio_source_pref"
    private const val KEY_AUTO_SPEAKER_ON_RECORD = "auto_speaker_on_record"

    private val scope = CoroutineScope(Dispatchers.Default)
    private var timerJob: Job? = null
    private var mediaRecorder: MediaRecorder? = null

    private var currentFile: File? = null
    private var currentPhoneNumber: String = ""
    private var currentCallerName: String = ""
    private var currentContactId: String? = null
    private var currentLabel: String = ""
    private var currentAudioSource: String = ""
    private var startTimeMillis: Long = 0L
    private var isSimulated: Boolean = false

    private val _recordingState = MutableStateFlow(RecordingState.IDLE)
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _durationSeconds = MutableStateFlow(0L)
    val durationSeconds: StateFlow<Long> = _durationSeconds.asStateFlow()

    private val _activeAudioSource = MutableStateFlow("")
    val activeAudioSource: StateFlow<String> = _activeAudioSource.asStateFlow()

    private val _activeLabel = MutableStateFlow("")
    val activeLabel: StateFlow<String> = _activeLabel.asStateFlow()

    private val _events = MutableSharedFlow<RecordingEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<RecordingEvent> = _events.asSharedFlow()

    /**
     * Optional listener invoked whenever a call recording finishes and is ready to be saved.
     */
    var onRecordingFinished: ((CallRecording) -> Unit)? = null

    /**
     * Optional hook set by a Foreground Service so external call-disconnect events
     * stop and persist via the service rather than tearing down state directly.
     */
    var externalStopHandler: (() -> Unit)? = null

    val isRecording: Boolean get() = _recordingState.value == RecordingState.RECORDING
    val isPaused: Boolean get() = _recordingState.value == RecordingState.PAUSED
    val isIdle: Boolean get() = _recordingState.value == RecordingState.IDLE

    val currentTargetName: String
        get() = currentCallerName.ifBlank { currentPhoneNumber.ifBlank { "Call Memo" } }

    val formattedDuration: String
        get() {
            val total = _durationSeconds.value
            val minutes = total / 60
            val seconds = total % 60
            return String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }

    fun emitSaved(recording: CallRecording) {
        _events.tryEmit(RecordingEvent.Saved(recording))
    }

    fun emitError(message: String) {
        _events.tryEmit(RecordingEvent.Error(message))
    }

    fun updateMetadata(
        label: String? = null,
        callerName: String? = null,
        phoneNumber: String? = null,
        contactId: String? = null
    ) {
        label?.let {
            currentLabel = it.trim()
            _activeLabel.value = currentLabel
        }
        callerName?.let { currentCallerName = it.trim() }
        phoneNumber?.let { currentPhoneNumber = it.trim() }
        contactId?.let { currentContactId = it }
    }

    fun getSourcePreference(context: Context): RecordingAudioSourcePreference {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return RecordingAudioSourcePreference.fromId(prefs.getString(KEY_AUDIO_SOURCE_PREF, null))
    }

    fun setSourcePreference(context: Context, preference: RecordingAudioSourcePreference) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_AUDIO_SOURCE_PREF, preference.id) }
    }

    fun isAutoSpeakerOnRecord(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_SPEAKER_ON_RECORD, false)
    }

    fun setAutoSpeakerOnRecord(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_AUTO_SPEAKER_ON_RECORD, enabled) }
    }

    fun buildAudioSourceCandidates(
        preference: RecordingAudioSourcePreference,
        supportsUnprocessed: Boolean
    ): List<Pair<Int, String>> {
        val voiceRec = MediaRecorder.AudioSource.VOICE_RECOGNITION to "VOICE_RECOGNITION"
        val mic = MediaRecorder.AudioSource.MIC to "MIC"
        val unprocessed = MediaRecorder.AudioSource.UNPROCESSED to "UNPROCESSED"
        val voiceCall = MediaRecorder.AudioSource.VOICE_CALL to "VOICE_CALL"
        val voiceComm = MediaRecorder.AudioSource.VOICE_COMMUNICATION to "VOICE_COMMUNICATION"

        val baseNoAec = buildList {
            add(voiceRec)
            add(mic)
            if (supportsUnprocessed) add(unprocessed)
            add(voiceComm)
        }

        val primary = when (preference) {
            RecordingAudioSourcePreference.AUTO_NO_AEC -> return baseNoAec
            RecordingAudioSourcePreference.VOICE_RECOGNITION -> voiceRec
            RecordingAudioSourcePreference.MIC -> mic
            RecordingAudioSourcePreference.UNPROCESSED -> unprocessed
            RecordingAudioSourcePreference.SYSTEM_VOICE_CALL -> voiceCall
            RecordingAudioSourcePreference.VOICE_COMMUNICATION -> voiceComm
        }

        return (listOf(primary) + baseNoAec).distinctBy { it.first }
    }

    /**
     * Starts recording the ongoing call audio.
     */
    fun startRecording(
        context: Context,
        phoneNumber: String,
        callerName: String = "",
        contactId: String? = null,
        label: String = "",
        allowSimulation: Boolean = false
    ): Boolean {
        return startRecordingDetailed(
            context = context,
            phoneNumber = phoneNumber,
            callerName = callerName,
            contactId = contactId,
            label = label,
            allowSimulation = allowSimulation
        ) is RecordingStartResult.Started
    }

    /**
     * Starts recording and returns a detailed result distinguishing hardware failures from success.
     */
    @Synchronized
    fun startRecordingDetailed(
        context: Context,
        phoneNumber: String,
        callerName: String = "",
        contactId: String? = null,
        label: String = "",
        allowSimulation: Boolean = false
    ): RecordingStartResult {
        if (_recordingState.value != RecordingState.IDLE) {
            return RecordingStartResult.AlreadyRecording
        }

        currentPhoneNumber = phoneNumber.trim()
        currentCallerName = callerName.trim()
        currentContactId = contactId
        currentLabel = label.trim()
        _activeLabel.value = currentLabel
        startTimeMillis = System.currentTimeMillis()
        _durationSeconds.value = 0L

        val outputDir = File(context.filesDir, "call_recordings").apply { mkdirs() }
        val cleanNumber = currentPhoneNumber.filter { it.isDigit() }.ifBlank { "memo" }
        val file = File(outputDir, "REC_${cleanNumber}_${System.currentTimeMillis()}.m4a")
        currentFile = file

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val supportsUnprocessed = audioManager
            ?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)
            ?.equals("true", ignoreCase = true) == true
        val preference = getSourcePreference(context)
        val sourceCandidates = buildAudioSourceCandidates(preference, supportsUnprocessed)

        var lastErrorMessage: String? = null
        var startedSource: String? = null

        for ((audioSource, sourceName) in sourceCandidates) {
            var candidateRecorder: MediaRecorder? = null
            try {
                candidateRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                candidateRecorder.apply {
                    setAudioSource(audioSource)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(96000)
                    setAudioSamplingRate(44100)
                    setOutputFile(file.absolutePath)
                    prepare()
                    start()
                }
                mediaRecorder = candidateRecorder
                startedSource = sourceName
                isSimulated = false
                break
            } catch (e: Throwable) {
                lastErrorMessage = e.localizedMessage ?: e.javaClass.simpleName
                runCatching { candidateRecorder?.reset() }
                runCatching { candidateRecorder?.release() }
                runCatching { if (file.exists()) file.delete() }
            }
        }

        if (startedSource != null) {
            currentAudioSource = startedSource
            _activeAudioSource.value = startedSource
            _recordingState.value = RecordingState.RECORDING
            startTimer()
            return RecordingStartResult.Started(startedSource, isSimulated = false)
        }

        if (allowSimulation) {
            isSimulated = true
            currentAudioSource = "SIMULATED"
            _activeAudioSource.value = "SIMULATED"
            runCatching {
                FileOutputStream(file).use { fos ->
                    fos.write(SIMULATED_HEADER.toByteArray())
                }
            }
            _recordingState.value = RecordingState.RECORDING
            startTimer()
            return RecordingStartResult.Started("SIMULATED", isSimulated = true)
        }

        resetInternalState()
        val reason = lastErrorMessage ?: "Audio capture unavailable on this device"
        emitError("Could not start recording: $reason")
        return RecordingStartResult.Failed(reason)
    }

    @Synchronized
    fun pauseRecording() {
        if (_recordingState.value != RecordingState.RECORDING) return
        if (!isSimulated) {
            runCatching { mediaRecorder?.pause() }
        }
        _recordingState.value = RecordingState.PAUSED
        stopTimer()
    }

    @Synchronized
    fun resumeRecording() {
        if (_recordingState.value != RecordingState.PAUSED) return
        if (!isSimulated) {
            runCatching { mediaRecorder?.resume() }
        }
        _recordingState.value = RecordingState.RECORDING
        startTimer()
    }

    /**
     * Stops active recording (or delegates to the active foreground service if registered).
     */
    fun requestStop() {
        val handler = externalStopHandler
        if (handler != null) {
            handler.invoke()
        } else {
            stopRecording()
        }
    }

    /**
     * Stops the active call recording, flushes the audio file, and returns the CallRecording metadata model.
     */
    @Synchronized
    fun stopRecording(): CallRecording? {
        if (_recordingState.value == RecordingState.IDLE) return null

        stopTimer()

        val recorder = mediaRecorder
        mediaRecorder = null

        var stopSucceeded = isSimulated
        if (recorder != null) {
            try {
                if (_recordingState.value == RecordingState.PAUSED) {
                    runCatching { recorder.resume() }
                }
                recorder.stop()
                stopSucceeded = true
            } catch (_: Throwable) {
                stopSucceeded = false
            } finally {
                runCatching { recorder.reset() }
                runCatching { recorder.release() }
            }
        }

        val file = currentFile
        val duration = _durationSeconds.value
        val fileSize = file?.length() ?: 0L

        val recording = when {
            !stopSucceeded && !isSimulated -> {
                runCatching { file?.delete() }
                emitError("Recording discarded (too short or audio capture interrupted)")
                null
            }
            file != null && file.exists() && (fileSize > 0L || isSimulated) -> {
                val effectiveDuration = if (isSimulated) duration else duration.coerceAtLeast(1L)
                CallRecording(
                    contactId = currentContactId,
                    phoneNumber = currentPhoneNumber,
                    contactName = currentCallerName.ifBlank { currentPhoneNumber.ifBlank { "Quick Memo" } },
                    filePath = file.absolutePath,
                    durationSeconds = effectiveDuration,
                    fileSizeBytes = fileSize,
                    recordedAt = startTimeMillis,
                    label = currentLabel,
                    audioSource = currentAudioSource
                )
            }
            isSimulated && (currentPhoneNumber.isNotBlank() || currentCallerName.isNotBlank()) -> {
                CallRecording(
                    contactId = currentContactId,
                    phoneNumber = currentPhoneNumber,
                    contactName = currentCallerName.ifBlank { currentPhoneNumber },
                    filePath = "/simulated/recording_${System.currentTimeMillis()}.m4a",
                    durationSeconds = duration,
                    fileSizeBytes = 1024L * duration.coerceAtLeast(1L),
                    recordedAt = startTimeMillis,
                    label = currentLabel,
                    audioSource = currentAudioSource.ifBlank { "SIMULATED" }
                )
            }
            else -> {
                runCatching { file?.delete() }
                null
            }
        }

        resetInternalState()

        recording?.let { rec ->
            onRecordingFinished?.invoke(rec)
        }

        return recording
    }

    private fun resetInternalState() {
        _recordingState.value = RecordingState.IDLE
        _durationSeconds.value = 0L
        _activeAudioSource.value = ""
        _activeLabel.value = ""
        currentFile = null
        currentPhoneNumber = ""
        currentCallerName = ""
        currentContactId = null
        currentLabel = ""
        currentAudioSource = ""
        isSimulated = false
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(1000)
                if (_recordingState.value == RecordingState.RECORDING) {
                    _durationSeconds.value += 1
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    // --- Simulation Support for Unit Testing ---

    fun simulateStart(name: String, number: String, contactId: String? = null, label: String = "") {
        currentPhoneNumber = number
        currentCallerName = name
        currentContactId = contactId
        currentLabel = label
        currentAudioSource = "SIMULATED"
        _activeAudioSource.value = "SIMULATED"
        _activeLabel.value = label
        startTimeMillis = System.currentTimeMillis()
        _durationSeconds.value = 0L
        isSimulated = true
        _recordingState.value = RecordingState.RECORDING
        startTimer()
    }

    fun simulateIncrementDuration(seconds: Long) {
        _durationSeconds.value += seconds
    }
}
