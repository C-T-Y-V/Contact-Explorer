/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.contactexplorer.data.CallRecording
import java.io.File

/**
 * Shared FileProvider share helper for saved call recordings.
 */
fun shareCallRecording(context: Context, recording: CallRecording) {
    runCatching {
        val file = File(recording.filePath)
        if (!file.exists() || file.length() == 0L) {
            Toast.makeText(context, "Audio file not found on device", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareTitle = recording.label.ifBlank {
            recording.contactName.ifBlank { recording.phoneNumber.ifBlank { "Call Recording" } }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, shareTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Call Recording"))
    }.onFailure {
        Toast.makeText(context, "Cannot share recording: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}
