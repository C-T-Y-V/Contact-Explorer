/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.telecom

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.contactexplorer.feature.calling.CallRecordingEngine
import com.example.contactexplorer.feature.calling.RecordingState
import com.example.contactexplorer.ui.calling.QuickRecordActivity

/**
 * Android Quick Settings Tile ("Record Call") allowing 1-tap recording access from the
 * notification shade during any call, even when Contact Explorer is not the default dialer.
 */
class CallRecordTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        if (!CallRecordingEngine.isIdle) {
            CallRecordingService.stop(this)
            refreshTile(forceIdle = true)
            return
        }

        val intent = Intent(this, QuickRecordActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(QuickRecordActivity.EXTRA_AUTO_START, true)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                301,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            @SuppressLint("StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }

    private fun refreshTile(forceIdle: Boolean = false) {
        val tile = qsTile ?: return
        val recState = if (forceIdle) RecordingState.IDLE else CallRecordingEngine.recordingState.value
        when (recState) {
            RecordingState.IDLE -> {
                tile.state = Tile.STATE_INACTIVE
                tile.label = "Record Call"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Tap to start"
                }
            }
            RecordingState.RECORDING -> {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "REC ${CallRecordingEngine.formattedDuration}"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Tap to stop & save"
                }
            }
            RecordingState.PAUSED -> {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "Paused ${CallRecordingEngine.formattedDuration}"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Tap to stop & save"
                }
            }
        }
        tile.updateTile()
    }
}
