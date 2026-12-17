/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * State representing audio playback of a call recording.
 */
data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val currentPositionMs: Int = 0,
    val totalDurationMs: Int = 0,
    val activeFilePath: String? = null,
    val errorMessage: String? = null,
    val playbackSpeed: Float = 1.0f
) {
    val progress: Float
        get() = if (totalDurationMs > 0) (currentPositionMs.toFloat() / totalDurationMs).coerceIn(0f, 1f) else 0f

    val formattedCurrent: String
        get() = formatTime(currentPositionMs)

    val formattedTotal: String
        get() = formatTime(totalDurationMs)

    val formattedSpeed: String
        get() = when (playbackSpeed) {
            0.75f -> "0.75x"
            1.0f -> "1.0x"
            1.25f -> "1.25x"
            1.5f -> "1.5x"
            2.0f -> "2.0x"
            else -> String.format(Locale.US, "%.2gx", playbackSpeed)
        }

    private fun formatTime(ms: Int): String {
        val totalSec = ms / 1000
        val seconds = totalSec % 60
        val minutes = totalSec / 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

/**
 * Enterprise Audio Player for Call Recordings.
 * Orchestrates MediaPlayer lifecycle, scrubbing, variable playback speed, duration tracking, and error reporting.
 */
object CallAudioPlayer {

    val SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    private val scope = CoroutineScope(Dispatchers.Default)
    private var progressJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null

    private val _playbackState = MutableStateFlow(AudioPlaybackState())
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    fun play(filePath: String) {
        val speed = _playbackState.value.playbackSpeed
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            stop()
            _playbackState.value = AudioPlaybackState(
                errorMessage = "Audio file missing or empty.",
                playbackSpeed = speed
            )
            return
        }

        if (isSimulatedPlaceholder(file)) {
            stop()
            _playbackState.value = AudioPlaybackState(
                errorMessage = "Preview test recording has no playable audio.",
                playbackSpeed = speed
            )
            return
        }

        // If already loaded for this file, toggle pause/resume
        if (_playbackState.value.activeFilePath == filePath && mediaPlayer != null) {
            if (_playbackState.value.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }

        stop()

        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = false,
                        currentPositionMs = 0
                    )
                    stopProgressTracking()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    _playbackState.value = AudioPlaybackState(
                        errorMessage = "Playback failed for this recording.",
                        playbackSpeed = speed
                    )
                    true
                }
                start()
                if (speed != 1.0f) {
                    runCatching { playbackParams = playbackParams.setSpeed(speed) }
                }
            }
            mediaPlayer = player

            _playbackState.value = AudioPlaybackState(
                isPlaying = true,
                currentPositionMs = 0,
                totalDurationMs = player.duration.coerceAtLeast(0),
                activeFilePath = filePath,
                errorMessage = null,
                playbackSpeed = speed
            )
            startProgressTracking()
        }.onFailure { error ->
            runCatching { mediaPlayer?.release() }
            mediaPlayer = null
            _playbackState.value = AudioPlaybackState(
                errorMessage = "Cannot play recording: ${error.localizedMessage ?: "Unsupported format"}",
                playbackSpeed = speed
            )
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.5f)
        val currentlyPlaying = _playbackState.value.isPlaying
        _playbackState.value = _playbackState.value.copy(playbackSpeed = safeSpeed)
        // Only apply directly to MediaPlayer while actively playing so paused tracks don't auto-start.
        if (currentlyPlaying) {
            runCatching {
                mediaPlayer?.let { mp ->
                    mp.playbackParams = mp.playbackParams.setSpeed(safeSpeed)
                }
            }
        }
    }

    fun cyclePlaybackSpeed(): Float {
        val current = _playbackState.value.playbackSpeed
        val idx = SPEED_OPTIONS.indexOfFirst { kotlin.math.abs(it - current) < 0.02f }
        val next = if (idx < 0) 1.25f else SPEED_OPTIONS[(idx + 1) % SPEED_OPTIONS.size]
        setPlaybackSpeed(next)
        return next
    }

    private fun isSimulatedPlaceholder(file: File): Boolean {
        val headerBytes = CallRecordingEngine.SIMULATED_HEADER.toByteArray()
        if (file.length() > headerBytes.size + 64) return false
        return runCatching {
            file.inputStream().use { input ->
                val buffer = ByteArray(headerBytes.size)
                val read = input.read(buffer)
                read == headerBytes.size && buffer.contentEquals(headerBytes)
            }
        }.getOrDefault(false)
    }

    fun clearError() {
        if (_playbackState.value.errorMessage != null) {
            _playbackState.value = _playbackState.value.copy(errorMessage = null)
        }
    }

    fun pause() {
        runCatching { mediaPlayer?.pause() }
        _playbackState.value = _playbackState.value.copy(isPlaying = false)
        stopProgressTracking()
    }

    fun resume() {
        val speed = _playbackState.value.playbackSpeed
        runCatching {
            mediaPlayer?.let { mp ->
                mp.start()
                if (speed != 1.0f) {
                    runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                }
            }
        }
        _playbackState.value = _playbackState.value.copy(isPlaying = true)
        startProgressTracking()
    }

    fun seekTo(positionMs: Int) {
        val safePos = positionMs.coerceIn(0, _playbackState.value.totalDurationMs)
        runCatching { mediaPlayer?.seekTo(safePos) }
        _playbackState.value = _playbackState.value.copy(currentPositionMs = safePos)
    }

    fun seekToFraction(fraction: Float) {
        val targetMs = (fraction.coerceIn(0f, 1f) * _playbackState.value.totalDurationMs).toInt()
        seekTo(targetMs)
    }

    fun stop() {
        val speed = _playbackState.value.playbackSpeed
        stopProgressTracking()
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _playbackState.value = AudioPlaybackState(playbackSpeed = speed)
    }

    fun release() {
        stop()
        _playbackState.value = AudioPlaybackState()
    }

    private fun startProgressTracking() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                delay(250)
                if (_playbackState.value.isPlaying) {
                    val currentPos = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)
                    val total = _playbackState.value.totalDurationMs
                    if (total > 0 && currentPos >= total) {
                        _playbackState.value = _playbackState.value.copy(isPlaying = false, currentPositionMs = 0)
                        break
                    } else {
                        _playbackState.value = _playbackState.value.copy(currentPositionMs = currentPos)
                    }
                }
            }
        }
    }

    private fun stopProgressTracking() {
        progressJob?.cancel()
        progressJob = null
    }
}
