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
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.contactexplorer.R
import com.example.contactexplorer.feature.calling.ActiveCallState
import com.example.contactexplorer.feature.calling.CallStateManager
import com.example.contactexplorer.feature.calling.RecordingState
import com.example.contactexplorer.ui.calling.InCallActivity
import com.example.contactexplorer.ui.calling.QuickRecordActivity

/**
 * Manages the persistent ongoing/incoming call notification:
 * - Tap body to return directly to [InCallActivity].
 * - Native SystemUI chronometer stopwatch starting once the call becomes [Call.STATE_ACTIVE].
 * - Direct Record / Stop Rec action button exempted for background microphone FGS start on user tap.
 */
object ActiveCallNotificationManager {

    const val CHANNEL_ID = "ongoing_call_channel"
    const val NOTIFICATION_ID = 4092

    private const val REQ_OPEN_CALL = 200
    private const val REQ_RECORD = 201
    private const val REQ_STOP_RECORD = 202
    private const val REQ_MUTE = 203
    private const val REQ_HANG_UP = 204
    private const val REQ_ANSWER = 205
    private const val REQ_DECLINE = 206

    fun update(
        context: Context,
        callState: ActiveCallState?,
        recordingState: RecordingState,
    ) {
        val appContext = context.applicationContext
        if (callState == null || callState.state == Call.STATE_DISCONNECTED) {
            cancel(appContext)
            return
        }

        if (!canPostNotifications(appContext)) return
        ensureChannel(appContext)

        val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
        val notification = buildNotification(appContext, callState, recordingState)
        runCatching {
            manager.notify(NOTIFICATION_ID, notification)
        }
    }

    fun cancel(context: Context) {
        val manager = context.applicationContext.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            manager.cancel(NOTIFICATION_ID)
        }
    }

    private fun buildNotification(
        context: Context,
        state: ActiveCallState,
        recordingState: RecordingState,
    ): Notification {
        val openCallIntent = Intent(context, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            REQ_OPEN_CALL,
            openCallIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val callerTitle = state.callerName.ifBlank { state.phoneNumber.ifBlank { "Active Call" } }
        val statusText = buildStatusText(state, recordingState)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(callerTitle)
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPending)

        if (state.isActive) {
            val baseMillis = state.connectedAtMillis
                ?: (System.currentTimeMillis() - state.durationSeconds * 1000L)
            builder
                .setShowWhen(true)
                .setWhen(baseMillis)
                .setUsesChronometer(true)
                .setChronometerCountDown(false)
        } else {
            builder
                .setShowWhen(false)
                .setUsesChronometer(false)
        }

        if (state.isRinging) {
            builder
                .setFullScreenIntent(contentPending, true)
                .addAction(
                    0,
                    "Answer",
                    receiverPendingIntent(context, REQ_ANSWER, CallNotificationActionReceiver.ACTION_ANSWER)
                )
                .addAction(
                    0,
                    "Decline",
                    receiverPendingIntent(context, REQ_DECLINE, CallNotificationActionReceiver.ACTION_DECLINE)
                )
        } else {
            builder.addAction(0, recordActionLabel(recordingState), buildRecordActionIntent(context, state, recordingState))
            builder.addAction(
                0,
                if (state.isMuted) "Unmute" else "Mute",
                receiverPendingIntent(context, REQ_MUTE, CallNotificationActionReceiver.ACTION_TOGGLE_MUTE)
            )
            builder.addAction(
                0,
                "End Call",
                receiverPendingIntent(context, REQ_HANG_UP, CallNotificationActionReceiver.ACTION_HANG_UP)
            )
        }

        return builder.build()
    }

    private fun buildStatusText(state: ActiveCallState, recordingState: RecordingState): String {
        val base = when {
            state.isConference -> "Conference (${state.conferenceCount} lines)"
            state.isRinging -> "Incoming call • Tap to open"
            state.isDialing -> "Calling…"
            state.isOnHold -> "On hold"
            state.isActive -> "Ongoing call • Tap to return"
            else -> "Call in progress"
        }
        return when (recordingState) {
            RecordingState.RECORDING -> "$base • Recording"
            RecordingState.PAUSED -> "$base • Rec paused"
            RecordingState.IDLE -> base
        }
    }

    private fun recordActionLabel(recordingState: RecordingState): String =
        if (recordingState == RecordingState.IDLE) "Record" else "Stop Rec"

    private fun buildRecordActionIntent(
        context: Context,
        state: ActiveCallState,
        recordingState: RecordingState,
    ): PendingIntent {
        if (recordingState != RecordingState.IDLE) {
            val stopIntent = Intent(context, CallRecordingService::class.java).apply {
                action = CallRecordingService.ACTION_STOP
            }
            return PendingIntent.getService(
                context,
                REQ_STOP_RECORD,
                stopIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMic) {
            val permIntent = Intent(context, QuickRecordActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(QuickRecordActivity.EXTRA_PHONE_NUMBER, state.phoneNumber)
                putExtra(QuickRecordActivity.EXTRA_CALLER_NAME, state.callerName)
                putExtra(QuickRecordActivity.EXTRA_CONTACT_ID, state.contactId)
                putExtra(QuickRecordActivity.EXTRA_AUTO_START, true)
            }
            return PendingIntent.getActivity(
                context,
                REQ_RECORD,
                permIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        val startIntent = Intent(context, CallRecordingService::class.java).apply {
            action = CallRecordingService.ACTION_START
            putExtra(CallRecordingService.EXTRA_PHONE_NUMBER, state.phoneNumber)
            putExtra(CallRecordingService.EXTRA_CALLER_NAME, state.callerName)
            putExtra(CallRecordingService.EXTRA_CONTACT_ID, state.contactId)
            putExtra(CallRecordingService.EXTRA_ALLOW_SIMULATION, CallStateManager.isSimulationMode)
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(
                context,
                REQ_RECORD,
                startIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        } else {
            PendingIntent.getService(
                context,
                REQ_RECORD,
                startIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }

    private fun receiverPendingIntent(
        context: Context,
        requestCode: Int,
        action: String,
    ): PendingIntent {
        val intent = Intent(context, CallNotificationActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Ongoing Calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Active call stopwatch, return shortcut, and recording controls"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
