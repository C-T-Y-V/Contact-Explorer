/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.telecom

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.contactexplorer.MainActivity
import com.example.contactexplorer.R
import com.example.contactexplorer.feature.calling.CallRecordingEngine
import com.example.contactexplorer.feature.calling.CallRecordingRepository
import com.example.contactexplorer.feature.calling.CallStateManager
import com.example.contactexplorer.feature.calling.RecordingStartResult
import com.example.contactexplorer.feature.calling.RecordingState
import com.example.contactexplorer.ui.calling.InCallActivity
import com.example.contactexplorer.ui.calling.QuickRecordActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Foreground microphone service that keeps call/memo recording alive when the screen locks
 * or the user switches apps, and persists finished recordings to Room independently of UI lifecycle.
 */
class CallRecordingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerObserverJob: Job? = null
    private var isStopping = false
    private var speakerAutoEnabledByService = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart(intent)
            ACTION_PAUSE -> {
                CallRecordingEngine.pauseRecording()
                updateNotificationIfPermitted()
            }
            ACTION_RESUME -> {
                CallRecordingEngine.resumeRecording()
                updateNotificationIfPermitted()
            }
            ACTION_STOP -> stopAndPersist()
        }
        return START_NOT_STICKY
    }

    private fun handleStart(intent: Intent) {
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            CallRecordingEngine.emitError("Microphone permission required for recording.")
            stopSelf()
            return
        }

        val phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()
        val callerName = intent.getStringExtra(EXTRA_CALLER_NAME).orEmpty()
        val contactId = intent.getStringExtra(EXTRA_CONTACT_ID)
        val label = intent.getStringExtra(EXTRA_LABEL).orEmpty()
        val allowSimulation = intent.getBooleanExtra(EXTRA_ALLOW_SIMULATION, false)

        val initialNotification = buildNotification(
            targetTitle = callerName.ifBlank { phoneNumber.ifBlank { "Call Memo" } },
            state = RecordingState.RECORDING,
            durationSeconds = 0L
        )
        startForegroundCompat(initialNotification)

        val result = CallRecordingEngine.startRecordingDetailed(
            context = applicationContext,
            phoneNumber = phoneNumber,
            callerName = callerName,
            contactId = contactId,
            label = label,
            allowSimulation = allowSimulation
        )

        when (result) {
            is RecordingStartResult.Started -> {
                isStopping = false
                CallRecordingEngine.externalStopHandler = {
                    stopAndPersist()
                }
                val activeCall = CallStateManager.callState.value
                if (activeCall != null && !activeCall.isSpeakerOn && CallRecordingEngine.isAutoSpeakerOnRecord(applicationContext)) {
                    CallStateManager.setSpeaker(true)
                    speakerAutoEnabledByService = true
                }
                startObservingState()
            }
            is RecordingStartResult.AlreadyRecording -> {
                startObservingState()
            }
            is RecordingStartResult.Failed -> {
                CallRecordingEngine.externalStopHandler = null
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun startObservingState() {
        tickerObserverJob?.cancel()
        tickerObserverJob = serviceScope.launch {
            combine(
                CallRecordingEngine.recordingState,
                CallRecordingEngine.durationSeconds
            ) { state, duration -> state to duration }
                .collect { (state, duration) ->
                    if (state != RecordingState.IDLE && !isStopping) {
                        updateNotificationIfPermitted(state, duration)
                    }
                }
        }
    }

    private fun stopAndPersist() {
        if (isStopping) return
        isStopping = true
        tickerObserverJob?.cancel()
        CallRecordingEngine.externalStopHandler = null

        val recording = CallRecordingEngine.stopRecording()
        if (speakerAutoEnabledByService) {
            CallStateManager.setSpeaker(false)
            speakerAutoEnabledByService = false
        }
        if (recording == null) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        serviceScope.launch {
            withContext(NonCancellable + Dispatchers.IO) {
                runCatching {
                    CallRecordingRepository(applicationContext).insertRecording(recording)
                }.onSuccess { rowId ->
                    val saved = recording.copy(id = rowId)
                    CallRecordingEngine.emitSaved(saved)
                }.onFailure { err ->
                    CallRecordingEngine.emitError("Failed to save recording: ${err.localizedMessage}")
                }
            }
            Toast.makeText(
                applicationContext,
                "Recording saved (${recording.durationFormatted})",
                Toast.LENGTH_SHORT
            ).show()
            ServiceCompat.stopForeground(this@CallRecordingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun updateNotificationIfPermitted(
        state: RecordingState = CallRecordingEngine.recordingState.value,
        durationSeconds: Long = CallRecordingEngine.durationSeconds.value
    ) {
        val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!canPost) return

        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(
            NOTIFICATION_ID,
            buildNotification(
                targetTitle = CallRecordingEngine.currentTargetName,
                state = state,
                durationSeconds = durationSeconds
            )
        )
    }

    private fun buildNotification(
        targetTitle: String,
        state: RecordingState,
        durationSeconds: Long
    ): Notification {
        val mins = durationSeconds / 60
        val secs = durationSeconds % 60
        val timeText = String.format(Locale.US, "%02d:%02d", mins, secs)
        val statusText = if (state == RecordingState.PAUSED) {
            "Paused • $timeText"
        } else {
            "Recording • $timeText"
        }

        val contentIntent = PendingIntent.getActivity(
            this,
            100,
            when {
                CallStateManager.callState.value != null ->
                    Intent(this, InCallActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                else ->
                    Intent(this, QuickRecordActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = Intent(this, CallRecordingService::class.java).apply {
            action = if (state == RecordingState.PAUSED) ACTION_RESUME else ACTION_PAUSE
        }
        val togglePending = PendingIntent.getService(
            this,
            101,
            toggleIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, CallRecordingService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Call Recording: $targetTitle")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(contentIntent)
            .addAction(
                0,
                if (state == RecordingState.PAUSED) "Resume" else "Pause",
                togglePending
            )
            .addAction(0, "Stop & Save", stopPending)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Call Recording",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Active call recording status and controls"
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    override fun onDestroy() {
        tickerObserverJob?.cancel()
        if (!CallRecordingEngine.isIdle && !isStopping) {
            CallRecordingEngine.externalStopHandler = null
            val rec = CallRecordingEngine.stopRecording()
            if (rec != null) {
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    runCatching { CallRecordingRepository(applicationContext).insertRecording(rec) }
                }
            }
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "call_recording_channel"
        const val NOTIFICATION_ID = 4091

        const val ACTION_START = "com.example.contactexplorer.action.RECORD_START"
        const val ACTION_PAUSE = "com.example.contactexplorer.action.RECORD_PAUSE"
        const val ACTION_RESUME = "com.example.contactexplorer.action.RECORD_RESUME"
        const val ACTION_STOP = "com.example.contactexplorer.action.RECORD_STOP"

        const val EXTRA_PHONE_NUMBER = "extra_phone_number"
        const val EXTRA_CALLER_NAME = "extra_caller_name"
        const val EXTRA_CONTACT_ID = "extra_contact_id"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_ALLOW_SIMULATION = "extra_allow_simulation"

        fun start(
            context: Context,
            phoneNumber: String,
            callerName: String = "",
            contactId: String? = null,
            label: String = "",
            allowSimulation: Boolean = false
        ): Boolean {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasMic) {
                if (allowSimulation) {
                    return CallRecordingEngine.startRecording(
                        context = context,
                        phoneNumber = phoneNumber,
                        callerName = callerName,
                        contactId = contactId,
                        label = label,
                        allowSimulation = true
                    )
                }
                CallRecordingEngine.emitError("Microphone permission required for recording.")
                return false
            }

            val intent = Intent(context, CallRecordingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PHONE_NUMBER, phoneNumber)
                putExtra(EXTRA_CALLER_NAME, callerName)
                putExtra(EXTRA_CONTACT_ID, contactId)
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_ALLOW_SIMULATION, allowSimulation)
            }
            ContextCompat.startForegroundService(context, intent)
            return true
        }

        fun pause(context: Context) {
            if (CallRecordingEngine.externalStopHandler != null) {
                context.startService(Intent(context, CallRecordingService::class.java).apply {
                    action = ACTION_PAUSE
                })
            } else {
                CallRecordingEngine.pauseRecording()
            }
        }

        fun resume(context: Context) {
            if (CallRecordingEngine.externalStopHandler != null) {
                context.startService(Intent(context, CallRecordingService::class.java).apply {
                    action = ACTION_RESUME
                })
            } else {
                CallRecordingEngine.resumeRecording()
            }
        }

        fun stop(context: Context) {
            if (CallRecordingEngine.externalStopHandler != null) {
                context.startService(Intent(context, CallRecordingService::class.java).apply {
                    action = ACTION_STOP
                })
            } else {
                val rec = CallRecordingEngine.stopRecording()
                if (rec != null) {
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        runCatching {
                            val id = CallRecordingRepository(context.applicationContext).insertRecording(rec)
                            CallRecordingEngine.emitSaved(rec.copy(id = id))
                        }
                    }
                }
            }
        }
    }
}
