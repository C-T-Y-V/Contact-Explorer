/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.telecom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.contactexplorer.feature.calling.CallRecordingEngine
import com.example.contactexplorer.feature.calling.CallStateManager
import com.example.contactexplorer.ui.calling.InCallActivity

/**
 * Handles inline notification actions (Answer, Decline, Mute, Hang Up) for active calls.
 */
class CallNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_ANSWER -> {
                CallStateManager.answer()
                val openCall = Intent(context, InCallActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                context.startActivity(openCall)
            }
            ACTION_DECLINE -> CallStateManager.reject()
            ACTION_TOGGLE_MUTE -> CallStateManager.toggleMute()
            ACTION_HANG_UP -> CallStateManager.disconnect()
            else -> return
        }

        ActiveCallNotificationManager.update(
            context = context,
            callState = CallStateManager.callState.value,
            recordingState = CallRecordingEngine.recordingState.value
        )
    }

    companion object {
        const val ACTION_ANSWER = "com.example.contactexplorer.action.CALL_ANSWER"
        const val ACTION_DECLINE = "com.example.contactexplorer.action.CALL_DECLINE"
        const val ACTION_TOGGLE_MUTE = "com.example.contactexplorer.action.CALL_TOGGLE_MUTE"
        const val ACTION_HANG_UP = "com.example.contactexplorer.action.CALL_HANG_UP"
    }
}
