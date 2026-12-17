/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.ui.calling

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.contactexplorer.feature.appearance.ThemePreferences
import com.example.contactexplorer.feature.calling.CallRecordingEngine
import com.example.contactexplorer.feature.calling.RecordingEvent
import com.example.contactexplorer.feature.calling.RecordingState
import com.example.contactexplorer.permissions.ContactPermissions
import com.example.contactexplorer.telecom.CallRecordingService
import com.example.contactexplorer.ui.theme.ContactExplorerTheme
import java.util.Locale

/**
 * Compact Activity launched from the Quick Settings Tile or Recordings screen to capture
 * on-demand call or voice-memo recordings even when Contact Explorer is not the default dialer.
 */
class QuickRecordActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialPhone = intent.getStringExtra(EXTRA_PHONE_NUMBER).orEmpty()
        val initialName = intent.getStringExtra(EXTRA_CALLER_NAME).orEmpty()
        val initialContactId = intent.getStringExtra(EXTRA_CONTACT_ID)
        val initialLabel = intent.getStringExtra(EXTRA_LABEL).orEmpty()
        val autoStart = intent.getBooleanExtra(EXTRA_AUTO_START, false)

        val activeTheme = ThemePreferences(this).themeMode.value
        setContent {
            ContactExplorerTheme(themeMode = activeTheme) {
                QuickRecordScreen(
                    initialPhone = initialPhone,
                    initialName = initialName,
                    initialContactId = initialContactId,
                    initialLabel = initialLabel,
                    autoStart = autoStart,
                    onClose = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_PHONE_NUMBER = "extra_phone_number"
        const val EXTRA_CALLER_NAME = "extra_caller_name"
        const val EXTRA_CONTACT_ID = "extra_contact_id"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_AUTO_START = "extra_auto_start"

        fun createIntent(
            context: Context,
            phoneNumber: String = "",
            callerName: String = "",
            contactId: String? = null,
            label: String = "",
            autoStart: Boolean = true
        ): Intent {
            return Intent(context, QuickRecordActivity::class.java).apply {
                putExtra(EXTRA_PHONE_NUMBER, phoneNumber)
                putExtra(EXTRA_CALLER_NAME, callerName)
                putExtra(EXTRA_CONTACT_ID, contactId)
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_AUTO_START, autoStart)
            }
        }
    }
}

@Composable
private fun QuickRecordScreen(
    initialPhone: String,
    initialName: String,
    initialContactId: String?,
    initialLabel: String,
    autoStart: Boolean,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val recordingState by CallRecordingEngine.recordingState.collectAsState()
    val durationSeconds by CallRecordingEngine.durationSeconds.collectAsState()
    val activeLabel by CallRecordingEngine.activeLabel.collectAsState()

    var labelInput by rememberSaveable { mutableStateOf(initialLabel.ifBlank { activeLabel }) }
    var callerInput by rememberSaveable { mutableStateOf(initialName) }
    var hasTriggeredAutoStart by rememberSaveable { mutableStateOf(false) }

    val presets = listOf("Tablets / Rx", "Doctor Advice", "Instructions", "Important", "Follow-up")

    val beginRecording: () -> Unit = {
        CallRecordingService.start(
            context = context,
            phoneNumber = initialPhone,
            callerName = callerInput.ifBlank { "Quick Call Recording" },
            contactId = initialContactId,
            label = labelInput
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginRecording()
        } else {
            Toast.makeText(context, "Microphone permission required to record audio", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(autoStart) {
        if (autoStart && !hasTriggeredAutoStart && recordingState == RecordingState.IDLE) {
            hasTriggeredAutoStart = true
            if (ContactPermissions(context).canRecordAudio()) {
                beginRecording()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(Unit) {
        CallRecordingEngine.events.collect { event ->
            when (event) {
                is RecordingEvent.Saved -> onClose()
                is RecordingEvent.Error -> Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    val isPaused = recordingState == RecordingState.PAUSED
    val isIdle = recordingState == RecordingState.IDLE
    val accent = when (recordingState) {
        RecordingState.RECORDING -> Color(0xFFEF4444)
        RecordingState.PAUSED -> Color(0xFFFBBF24)
        RecordingState.IDLE -> Color(0xFF38BDF8)
    }

    val mins = durationSeconds / 60
    val secs = durationSeconds % 60
    val formattedTimer = String.format(Locale.US, "%02d:%02d", mins, secs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF020617))
                )
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Quick Call Recorder",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (recordingState) {
                                RecordingState.IDLE -> "Ready to capture"
                                RecordingState.RECORDING -> "Recording in background"
                                RecordingState.PAUSED -> "Recording paused"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = accent
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Minimize")
                    }
                }

                // Live Timer Display
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent,
                            modifier = Modifier.size(10.dp)
                        ) {}
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = formattedTimer,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }

                OutlinedTextField(
                    value = callerInput,
                    onValueChange = {
                        callerInput = it
                        if (!isIdle) CallRecordingEngine.updateMetadata(callerName = it)
                    },
                    label = { Text("Caller / Contact name (optional)") },
                    placeholder = { Text("e.g., Dr. Sharma") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = labelInput,
                    onValueChange = {
                        labelInput = it
                        if (!isIdle) CallRecordingEngine.updateMetadata(label = it)
                    },
                    label = { Text("Label / Topic (optional)") },
                    placeholder = { Text("e.g., Tablets & dosage") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { preset ->
                        FilterChip(
                            selected = labelInput == preset,
                            onClick = {
                                labelInput = preset
                                if (!isIdle) CallRecordingEngine.updateMetadata(label = preset)
                            },
                            label = { Text(preset, fontSize = 11.sp) }
                        )
                    }
                }

                Text(
                    text = "Tip: During a call via another dialer on Android 10+, put the call on Speaker so the other person's voice captures clearly.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(2.dp))

                if (isIdle) {
                    Button(
                        onClick = {
                            if (ContactPermissions(context).canRecordAudio()) {
                                beginRecording()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Start Recording", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isPaused) {
                                    CallRecordingService.resume(context)
                                } else {
                                    CallRecordingService.pause(context)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isPaused) "Resume" else "Pause")
                        }

                        Button(
                            onClick = { CallRecordingService.stop(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Stop & Save", fontWeight = FontWeight.Bold)
                        }
                    }

                    TextButton(
                        onClick = onClose,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Keep recording in background")
                    }
                }
            }
        }
    }
}
