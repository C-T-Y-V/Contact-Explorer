/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.ui.calling

import android.Manifest
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapCalls
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.contactexplorer.feature.appearance.explorerColors
import com.example.contactexplorer.feature.calling.ActiveCallState
import com.example.contactexplorer.feature.calling.BlockedNumberRepository
import com.example.contactexplorer.feature.calling.CallNoteRepository
import com.example.contactexplorer.feature.calling.CallRecordingEngine
import com.example.contactexplorer.feature.calling.CallReminderRepository
import com.example.contactexplorer.feature.calling.CallStateManager
import com.example.contactexplorer.feature.calling.CallingDispatcher
import com.example.contactexplorer.feature.calling.RecordingEvent
import com.example.contactexplorer.feature.calling.RecordingState
import com.example.contactexplorer.feature.calling.SpamDetectionEngine
import com.example.contactexplorer.feature.calling.SpamVerdict
import com.example.contactexplorer.permissions.ContactPermissions
import com.example.contactexplorer.telecom.ActiveCallNotificationManager
import com.example.contactexplorer.telecom.CallRecordingService
import com.example.contactexplorer.ui.components.RecordingLabelDialog
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Enterprise Audio Generator for in-call DTMF tones.
 */
private object InCallDtmfPlayer {
    private var toneGenerator: ToneGenerator? = null

    fun play(char: Char) {
        runCatching {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 70)
            }
            val tone = when (char) {
                '1' -> ToneGenerator.TONE_DTMF_1
                '2' -> ToneGenerator.TONE_DTMF_2
                '3' -> ToneGenerator.TONE_DTMF_3
                '4' -> ToneGenerator.TONE_DTMF_4
                '5' -> ToneGenerator.TONE_DTMF_5
                '6' -> ToneGenerator.TONE_DTMF_6
                '7' -> ToneGenerator.TONE_DTMF_7
                '8' -> ToneGenerator.TONE_DTMF_8
                '9' -> ToneGenerator.TONE_DTMF_9
                '0' -> ToneGenerator.TONE_DTMF_0
                '*' -> ToneGenerator.TONE_DTMF_S
                '#' -> ToneGenerator.TONE_DTMF_P
                else -> null
            }
            tone?.let { toneGenerator?.startTone(it, 120) }
        }
    }

    fun release() {
        runCatching {
            toneGenerator?.release()
            toneGenerator = null
        }
    }
}

/**
 * Enterprise In-Call Screen.
 * Full-screen interface for ongoing and incoming phone calls with complete telephony controls.
 */
@Composable
fun InCallScreen(
    onFinishActivity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val callState by CallStateManager.callState.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val callNoteRepository = remember { CallNoteRepository(context) }
    val blockedNumberRepository = remember { BlockedNumberRepository(context) }
    val callReminderRepository = remember { CallReminderRepository(context) }

    val recordingState by CallRecordingEngine.recordingState.collectAsState()
    val recordingDuration by CallRecordingEngine.durationSeconds.collectAsState()
    val recordingLabel by CallRecordingEngine.activeLabel.collectAsState()

    var showKeypad by rememberSaveable { mutableStateOf(false) }
    var showQuickSmsDialog by rememberSaveable { mutableStateOf(false) }
    var showAddCallDialog by rememberSaveable { mutableStateOf(false) }
    var showNoteSheet by rememberSaveable { mutableStateOf(false) }
    var showBlockConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showRecordingLabelDialog by rememberSaveable { mutableStateOf(false) }
    var speakerAutoEnabledForRecording by rememberSaveable { mutableStateOf(false) }

    // Auto-finish activity when call disconnects
    LaunchedEffect(callState) {
        if (callState == null) {
            ActiveCallNotificationManager.cancel(context)
            onFinishActivity()
        }
    }

    // Keep preview notification synced when testing via Simulate Test Call (no InCallService bound)
    val notifStateKey = callState?.copy(durationSeconds = 0L)
    LaunchedEffect(notifStateKey, recordingState) {
        if (CallStateManager.isSimulationMode) {
            ActiveCallNotificationManager.update(context, callState, recordingState)
        }
    }

    val state = callState ?: ActiveCallState(
        phoneNumber = "",
        callerName = "Call Ended",
        state = android.telecom.Call.STATE_DISCONNECTED
    )

    val startRecordingSession: (Boolean) -> Unit = { allowSimFallback ->
        val started = CallRecordingService.start(
            context = context,
            phoneNumber = state.phoneNumber,
            callerName = state.callerName,
            contactId = state.contactId,
            allowSimulation = allowSimFallback
        )
        if (started) {
            if (!state.isSpeakerOn && CallRecordingEngine.isAutoSpeakerOnRecord(context)) {
                CallStateManager.setSpeaker(true)
                speakerAutoEnabledForRecording = true
                Toast.makeText(context, "Recording started (Auto-Speaker ON)", Toast.LENGTH_SHORT).show()
            } else {
                speakerAutoEnabledForRecording = false
                Toast.makeText(context, "Call recording started", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val stopRecordingSession: () -> Unit = {
        CallRecordingService.stop(context)
        if (speakerAutoEnabledForRecording) {
            CallStateManager.setSpeaker(false)
            speakerAutoEnabledForRecording = false
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecordingSession(CallStateManager.isSimulationMode)
        } else if (CallStateManager.isSimulationMode) {
            startRecordingSession(true)
            Toast.makeText(context, "Mic permission denied — preview simulation active", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Microphone permission is required to record calls", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        CallRecordingEngine.events.collect { event ->
            when (event) {
                is RecordingEvent.Error -> Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                is RecordingEvent.Saved -> Unit
            }
        }
    }

    LaunchedEffect(recordingState) {
        if (recordingState == RecordingState.IDLE && speakerAutoEnabledForRecording) {
            CallStateManager.setSpeaker(false)
            speakerAutoEnabledForRecording = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            InCallDtmfPlayer.release()
        }
    }

    val spamVerdict = remember(state.phoneNumber, state.callerName) {
        if (state.phoneNumber.isBlank()) null
        else {
            val isSaved = state.callerName.isNotBlank() && state.callerName != state.phoneNumber
            SpamDetectionEngine.evaluate(state.phoneNumber, isSavedContact = isSaved)
        }
    }

    // Quick Decline SMS Dialog
    if (showQuickSmsDialog) {
        QuickDeclineSmsDialog(
            phoneNumber = state.phoneNumber,
            onDismiss = { showQuickSmsDialog = false },
            onSendAndReject = { msg ->
                showQuickSmsDialog = false
                CallStateManager.reject(rejectWithMessage = true, message = msg)
                CallingDispatcher.launchSmsAction(context, state.phoneNumber)
            }
        )
    }

    // Add Call / Conference Dialog
    if (showAddCallDialog) {
        AddCallDialog(
            onDismiss = { showAddCallDialog = false },
            onDialNumber = { number ->
                showAddCallDialog = false
                CallStateManager.simulateAddSecondCall("Conference Line", number)
                Toast.makeText(context, "Adding second line: $number", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // In-Call Quick Notes & Follow-Up Sheet
    if (showNoteSheet) {
        InCallNoteSheet(
            callerName = state.callerName.ifBlank { state.phoneNumber },
            phoneNumber = state.phoneNumber,
            callDuration = state.durationSeconds,
            onDismiss = { showNoteSheet = false },
            onSaveNote = { text, tag, reminderMinutes ->
                showNoteSheet = false
                scope.launch {
                    callNoteRepository.saveNote(
                        phoneNumber = state.phoneNumber,
                        contactName = state.callerName,
                        noteText = text,
                        tag = tag,
                        callDuration = state.durationSeconds
                    )
                    if (reminderMinutes != null && reminderMinutes > 0) {
                        callReminderRepository.scheduleQuick(
                            phoneNumber = state.phoneNumber,
                            contactName = state.callerName,
                            minutesFromNow = reminderMinutes,
                            note = text
                        )
                        Toast.makeText(context, "Call note & reminder saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Call note saved to contact timeline", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    // Block Caller Confirmation Dialog
    if (showBlockConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showBlockConfirmDialog = false },
            title = { Text("Block ${state.phoneNumber.ifBlank { state.callerName }}?") },
            text = { Text("The call will be disconnected immediately and all future calls from this number will be auto-rejected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockConfirmDialog = false
                        scope.launch {
                            blockedNumberRepository.blockNumber(
                                number = state.phoneNumber,
                                label = state.callerName,
                                reason = "Blocked during call"
                            )
                            CallStateManager.disconnect()
                            Toast.makeText(context, "Blocked and disconnected", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Block & End Call", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showRecordingLabelDialog) {
        RecordingLabelDialog(
            initialLabel = recordingLabel,
            onDismiss = { showRecordingLabelDialog = false },
            onSave = { newLabel ->
                CallRecordingEngine.updateMetadata(label = newLabel)
                showRecordingLabelDialog = false
            }
        )
    }

    val theater = rememberTheaterPalette()

    // Live elapsed stopwatch driven from connectedAtMillis so returning from background never drifts.
    var liveElapsedSeconds by remember(state.connectedAtMillis, state.state) {
        val initial = if (state.isActive && state.connectedAtMillis != null) {
            ((System.currentTimeMillis() - state.connectedAtMillis!!) / 1000L).coerceAtLeast(0L)
        } else {
            state.durationSeconds
        }
        mutableLongStateOf(initial)
    }
    LaunchedEffect(state.isActive, state.connectedAtMillis) {
        if (state.isActive) {
            val base = state.connectedAtMillis
                ?: (System.currentTimeMillis() - state.durationSeconds * 1000L)
            while (true) {
                liveElapsedSeconds = ((System.currentTimeMillis() - base) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }
    val liveDurationText = remember(liveElapsedSeconds) {
        val mins = liveElapsedSeconds / 60
        val secs = liveElapsedSeconds % 60
        if (mins >= 60) {
            String.format(Locale.US, "%02d:%02d:%02d", mins / 60, mins % 60, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
    val displayCallStatus = if (state.isActive && !state.isConference) liveDurationText else state.stateLabel

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        theater.bgStart,
                        theater.bgMid,
                        theater.bgEnd,
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // --- TOP BAR: ENCRYPTION, STATUS & BLOCK ACTION ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = theater.card,
                        border = BorderStroke(1.dp, theater.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = theater.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "ENCRYPTED CALL",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = theater.textSecondary,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    if (state.phoneNumber.isNotBlank() && !state.isRinging) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = theater.ruby.copy(alpha = 0.16f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showBlockConfirmDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Block,
                                    contentDescription = "Block caller",
                                    tint = theater.ruby,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Block",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = theater.ruby
                                )
                            }
                        }
                    }

                    // Glowing Live Recording Badge
                    if (recordingState != RecordingState.IDLE) {
                        val isPaused = recordingState == RecordingState.PAUSED
                        val badgeColor = if (isPaused) theater.saffron else theater.ruby
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = badgeColor.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, badgeColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(badgeColor, CircleShape)
                                )
                                val mins = recordingDuration / 60
                                val secs = recordingDuration % 60
                                val prefix = if (isPaused) "PAUSED" else "REC"
                                Text(
                                    text = String.format(Locale.US, "$prefix %02d:%02d", mins, secs),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // --- CENTER: CALLER INFO, HELD CALL BANNER, OR IN-CALL KEYPAD ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (showKeypad) {
                    InCallKeypadView(
                        dtmfDigits = state.dtmfDigits,
                        onDigitClick = { digit ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            InCallDtmfPlayer.play(digit)
                            CallStateManager.sendDtmf(digit)
                        },
                        onCloseKeypad = { showKeypad = false }
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Multi-Party: Secondary Held Call Banner
                        state.heldCall?.let { held ->
                            HeldCallBanner(
                                heldName = held.callerName,
                                heldNumber = held.phoneNumber,
                                onSwap = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    CallStateManager.swapCalls()
                                },
                                onMerge = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    CallStateManager.mergeCalls()
                                }
                            )
                            Spacer(Modifier.height(16.dp))
                        }

                        CallerInfoView(
                            callerName = state.callerName.ifBlank { "Unknown Caller" },
                            phoneNumber = state.phoneNumber,
                            callStatusLabel = displayCallStatus,
                            isCallActive = state.isActive,
                            isOnHold = state.isOnHold,
                            spamVerdict = spamVerdict
                        )
                    }
                }
            }

            // --- BOTTOM CONTROLS ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.isRinging) {
                    // Incoming Call Controls (Answer / Reject / Quick SMS)
                    IncomingCallControls(
                        onAnswer = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            CallStateManager.answer()
                        },
                        onReject = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            CallStateManager.reject()
                        },
                        onQuickSms = {
                            showQuickSmsDialog = true
                        }
                    )
                } else {
                    AnimatedVisibility(
                        visible = recordingState != RecordingState.IDLE,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        ActiveInCallRecordingBar(
                            recordingState = recordingState,
                            durationSeconds = recordingDuration,
                            label = recordingLabel,
                            isSpeakerOn = state.isSpeakerOn,
                            onPauseResume = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (recordingState == RecordingState.PAUSED) {
                                    CallRecordingService.resume(context)
                                } else {
                                    CallRecordingService.pause(context)
                                }
                            },
                            onStop = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                stopRecordingSession()
                            },
                            onEditLabel = {
                                showRecordingLabelDialog = true
                            },
                            onEnableSpeaker = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                speakerAutoEnabledForRecording = false
                                CallStateManager.toggleSpeaker()
                            }
                        )
                    }

                    // Ongoing Call Control Grid (Mute, Keypad, Speaker, Record, Hold, Note, Merge/Add)
                    CallActionGrid(
                        isMuted = state.isMuted,
                        isSpeakerOn = state.isSpeakerOn,
                        isOnHold = state.isOnHold,
                        isKeypadOpen = showKeypad,
                        isRecording = recordingState != RecordingState.IDLE,
                        hasHeldCall = state.hasHeldCall,
                        isConference = state.isConference,
                        onToggleMute = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            CallStateManager.toggleMute()
                        },
                        onToggleSpeaker = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            speakerAutoEnabledForRecording = false
                            CallStateManager.toggleSpeaker()
                        },
                        onToggleHold = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            CallStateManager.toggleHold()
                        },
                        onToggleKeypad = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showKeypad = !showKeypad
                        },
                        onToggleRecord = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (recordingState == RecordingState.IDLE) {
                                val perms = ContactPermissions(context)
                                if (perms.canRecordAudio()) {
                                    startRecordingSession(CallStateManager.isSimulationMode)
                                } else {
                                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            } else {
                                stopRecordingSession()
                            }
                        },
                        onOpenNotes = {
                            showNoteSheet = true
                        },
                        onAddCall = {
                            showAddCallDialog = true
                        },
                        onMergeCalls = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            CallStateManager.mergeCalls()
                        }
                    )

                    Spacer(Modifier.height(28.dp))

                    // Prominent End Call Button
                    EndCallButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            CallStateManager.disconnect()
                        }
                    )
                }

                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

private data class TheaterPalette(
    val bgStart: Color,
    val bgMid: Color,
    val bgEnd: Color,
    val card: Color,
    val cardBorder: Color,
    val accent: Color,
    val emerald: Color,
    val ruby: Color,
    val saffron: Color,
    val jade: Color,
    val textPrimary: Color,
    val textSecondary: Color,
)

@Composable
private fun rememberTheaterPalette(): TheaterPalette {
    val semantics = MaterialTheme.explorerColors
    val primary = MaterialTheme.colorScheme.primary
    val royalAccent = if (primary.luminance() > 0.25f) primary else Color(0xFFD9B25F)
    return TheaterPalette(
        bgStart = semantics.glassDarkStart,
        bgMid = semantics.glassDarkMid,
        bgEnd = semantics.glassDarkEnd,
        card = semantics.glassCard,
        cardBorder = semantics.glassBorder,
        accent = royalAccent,
        emerald = Color(0xFF2FA36B),
        ruby = Color(0xFFE85D6E),
        saffron = Color(0xFFE7A947),
        jade = Color(0xFF4CB5A5),
        textPrimary = Color(0xFFF3EFE6),
        textSecondary = Color(0xFFAEB5C2),
    )
}

@Composable
private fun CallerInfoView(
    callerName: String,
    phoneNumber: String,
    callStatusLabel: String,
    isCallActive: Boolean,
    isOnHold: Boolean,
    spamVerdict: SpamVerdict? = null
) {
    val theater = rememberTheaterPalette()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Live call stopwatch / status pill directly above the caller avatar
        val statusColor = when {
            isOnHold -> theater.saffron
            isCallActive -> theater.jade
            else -> theater.accent
        }
        Surface(
            shape = CircleShape,
            color = statusColor.copy(alpha = if (isCallActive) 0.16f else 0.10f),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
            modifier = Modifier.padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "Call timer",
                    tint = statusColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = callStatusLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    letterSpacing = 0.8.sp
                )
            }
        }

        // Large Contact Avatar with Glow
        Surface(
            shape = CircleShape,
            color = theater.card,
            border = BorderStroke(2.dp, if (isOnHold) theater.saffron else theater.accent.copy(alpha = 0.55f)),
            shadowElevation = 8.dp,
            modifier = Modifier.size(108.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = callerName.firstOrNull()?.uppercase() ?: "?",
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isOnHold) theater.saffron else theater.accent
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = callerName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = theater.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (phoneNumber.isNotBlank() && phoneNumber != callerName) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = phoneNumber,
                style = MaterialTheme.typography.titleMedium,
                color = theater.textSecondary,
                textAlign = TextAlign.Center
            )
        }

        if (spamVerdict != null && spamVerdict.isSpamLikely) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = CircleShape,
                color = theater.ruby.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, theater.ruby)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = theater.ruby,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = spamVerdict.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = theater.ruby
                    )
                }
            }
        }
    }
}

@Composable
private fun CallActionGrid(
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    isOnHold: Boolean,
    isKeypadOpen: Boolean,
    isRecording: Boolean,
    hasHeldCall: Boolean,
    isConference: Boolean,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onToggleKeypad: () -> Unit,
    onToggleRecord: () -> Unit,
    onOpenNotes: () -> Unit,
    onAddCall: () -> Unit,
    onMergeCalls: () -> Unit
) {
    val theater = rememberTheaterPalette()
    Column(
        modifier = Modifier.fillMaxWidth(0.92f),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Row 1: Mute | Keypad | Speaker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CallControlButton(
                icon = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                label = if (isMuted) "Unmute" else "Mute",
                isActive = isMuted,
                onClick = onToggleMute,
                activeColor = theater.ruby
            )

            CallControlButton(
                icon = Icons.Default.Dialpad,
                label = "Keypad",
                isActive = isKeypadOpen,
                onClick = onToggleKeypad,
                activeColor = theater.accent
            )

            CallControlButton(
                icon = if (isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeDown,
                label = if (isSpeakerOn) "Speaker On" else "Speaker",
                isActive = isSpeakerOn,
                onClick = onToggleSpeaker,
                activeColor = theater.emerald
            )
        }

        // Row 2: Record | Hold | Add/Merge Call
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CallControlButton(
                icon = if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                label = if (isRecording) "Stop REC" else "Record",
                isActive = isRecording,
                onClick = onToggleRecord,
                activeColor = theater.ruby,
                idleIconTint = theater.ruby
            )

            CallControlButton(
                icon = if (isOnHold) Icons.Default.PlayArrow else Icons.Default.Pause,
                label = if (isOnHold) "Resume" else "Hold",
                isActive = isOnHold,
                onClick = onToggleHold,
                activeColor = theater.saffron
            )

            if (hasHeldCall) {
                CallControlButton(
                    icon = Icons.AutoMirrored.Filled.CallMerge,
                    label = "Merge",
                    isActive = true,
                    onClick = onMergeCalls,
                    activeColor = theater.jade
                )
            } else {
                CallControlButton(
                    icon = Icons.Default.PersonAdd,
                    label = if (isConference) "Add More" else "Add Call",
                    isActive = false,
                    onClick = onAddCall,
                    activeColor = theater.accent
                )
            }
        }

        // Row 3: Call Notes Quick Action
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = theater.card,
                border = BorderStroke(1.dp, theater.cardBorder),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenNotes)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = theater.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Call Note",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = theater.textPrimary
                    )
                }
            }
        }
    }
}

/**
 * Enterprise secondary held call banner for Multi-Party conference calls.
 */
@Composable
private fun HeldCallBanner(
    heldName: String,
    heldNumber: String,
    onSwap: () -> Unit,
    onMerge: () -> Unit
) {
    val theater = rememberTheaterPalette()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        colors = CardDefaults.cardColors(containerColor = theater.card),
        border = BorderStroke(1.dp, theater.saffron.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = theater.saffron.copy(alpha = 0.2f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = "On Hold",
                            tint = theater.saffron,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Holding: $heldName",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = theater.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (heldNumber.isNotBlank() && heldNumber != heldName) {
                        Text(
                            text = heldNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = theater.textSecondary
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onSwap,
                    modifier = Modifier
                        .size(36.dp)
                        .background(theater.cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapCalls,
                        contentDescription = "Swap lines",
                        tint = theater.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onMerge,
                    modifier = Modifier
                        .size(36.dp)
                        .background(theater.jade.copy(alpha = 0.24f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallMerge,
                        contentDescription = "Merge into conference",
                        tint = theater.jade,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * In-Call Quick Note taking sheet.
 */
@Composable
private fun InCallNoteSheet(
    callerName: String,
    phoneNumber: String,
    callDuration: Long,
    onDismiss: () -> Unit,
    onSaveNote: (text: String, tag: String, reminderMinutes: Int?) -> Unit
) {
    var noteText by rememberSaveable { mutableStateOf("") }
    var selectedTag by rememberSaveable { mutableStateOf("General") }
    var selectedReminderMinutes by rememberSaveable { mutableStateOf<Int?>(null) }

    val tags = listOf("General", "Follow-up", "Meeting", "Urgent", "Quote", "Task")
    val reminderOptions = listOf(
        "No Reminder" to null,
        "In 15m" to 15,
        "In 1h" to 60,
        "Tomorrow" to 1440
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Call Note & Follow-Up", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Attach notes for $callerName ($phoneNumber):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tags) { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Meeting points, action items, prices…") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    shape = RoundedCornerShape(12.dp)
                )

                Text(
                    text = "Schedule Follow-Up Reminder:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(reminderOptions) { (label, minutes) ->
                        FilterChip(
                            selected = selectedReminderMinutes == minutes,
                            onClick = { selectedReminderMinutes = minutes },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (noteText.isNotBlank()) {
                        onSaveNote(noteText, selectedTag, selectedReminderMinutes)
                    }
                },
                enabled = noteText.isNotBlank()
            ) {
                Text("Save Note", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Dialog to add a secondary party to initiate conference calling.
 */
@Composable
private fun AddCallDialog(
    onDismiss: () -> Unit,
    onDialNumber: (String) -> Unit
) {
    var dialNumber by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Add Call (Conference)", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current line will be placed on hold while the second party is connected.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = dialNumber,
                    onValueChange = { dialNumber = it },
                    label = { Text("Phone number") },
                    placeholder = { Text("+1 (555) 000-0000") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (dialNumber.isNotBlank()) {
                        onDialNumber(dialNumber)
                    }
                },
                enabled = dialNumber.isNotBlank()
            ) {
                Text("Dial & Hold", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun CallControlButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    activeColor: Color = rememberTheaterPalette().accent,
    idleIconTint: Color? = null
) {
    val theater = rememberTheaterPalette()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = if (isActive) activeColor else theater.card,
            contentColor = if (isActive) Color.White else (idleIconTint ?: theater.textPrimary),
            border = BorderStroke(1.dp, if (isActive) activeColor else theater.cardBorder),
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isActive) activeColor else theater.textSecondary
        )
    }
}

@Composable
private fun EndCallButton(onClick: () -> Unit) {
    val theater = rememberTheaterPalette()
    Surface(
        shape = CircleShape,
        color = theater.ruby,
        shadowElevation = 8.dp,
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.CallEnd,
                contentDescription = "End call",
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun IncomingCallControls(
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    onQuickSms: () -> Unit
) {
    val theater = rememberTheaterPalette()
    Column(
        modifier = Modifier.fillMaxWidth(0.88f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Quick SMS Option
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = theater.card,
            border = BorderStroke(1.dp, theater.cardBorder),
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onQuickSms)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Message,
                    contentDescription = null,
                    tint = theater.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Quick Decline Message",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = theater.textPrimary
                )
            }
        }

        // Answer & Reject Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Reject Button
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = theater.ruby,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onReject)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CallEnd,
                            contentDescription = "Decline",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Decline",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = theater.ruby
                )
            }

            // Answer Button
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = theater.emerald,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAnswer)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Answer",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Answer",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = theater.emerald
                )
            }
        }
    }
}

@Composable
private fun InCallKeypadView(
    dtmfDigits: String,
    onDigitClick: (Char) -> Unit,
    onCloseKeypad: () -> Unit
) {
    val theater = rememberTheaterPalette()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = theater.bgStart.copy(alpha = 0.96f)),
        border = BorderStroke(1.dp, theater.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header with typed DTMF string
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (dtmfDigits.isBlank()) "Dialpad" else dtmfDigits,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = theater.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onCloseKeypad) {
                    Text("Hide", color = theater.textSecondary, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(8.dp))

            val keys = listOf(
                listOf('1', '2', '3'),
                listOf('4', '5', '6'),
                listOf('7', '8', '9'),
                listOf('*', '0', '#')
            )

            for (row in keys) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (digit in row) {
                        Surface(
                            shape = CircleShape,
                            color = theater.card,
                            border = BorderStroke(1.dp, theater.cardBorder),
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .clickable { onDigitClick(digit) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = digit.toString(),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theater.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDeclineSmsDialog(
    phoneNumber: String,
    onDismiss: () -> Unit,
    onSendAndReject: (String) -> Unit
) {
    val templates = listOf(
        "Can't talk right now. What's up?",
        "I'll call you right back.",
        "I'm in a meeting. Will text later.",
        "I'm driving right now."
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send Quick Decline Message") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                templates.forEach { msg ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSendAndReject(msg) }
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ActiveInCallRecordingBar(
    recordingState: RecordingState,
    durationSeconds: Long,
    label: String,
    isSpeakerOn: Boolean,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onEditLabel: () -> Unit,
    onEnableSpeaker: () -> Unit
) {
    val theater = rememberTheaterPalette()
    val isPaused = recordingState == RecordingState.PAUSED
    val accent = if (isPaused) theater.saffron else theater.ruby
    val mins = durationSeconds / 60
    val secs = durationSeconds % 60
    val timeText = String.format(Locale.US, "%02d:%02d", mins, secs)

    Card(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .padding(bottom = 14.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = theater.card),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(accent, CircleShape)
                    )
                    Column {
                        Text(
                            text = if (isPaused) "Paused · $timeText" else "Recording · $timeText",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = if (label.isNotBlank()) "Label: $label" else "Tap label to tag (e.g., Tablets)",
                            style = MaterialTheme.typography.labelSmall,
                            color = theater.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = theater.cardBorder,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEditLabel)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Label recording",
                                tint = theater.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = theater.cardBorder,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onPauseResume)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (isPaused) "Resume recording" else "Pause recording",
                                tint = theater.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = theater.ruby,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onStop)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Stop recording",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (!isSpeakerOn) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(theater.bgStart)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tip: Speaker On helps capture remote voice",
                        style = MaterialTheme.typography.labelSmall,
                        color = theater.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = theater.emerald.copy(alpha = 0.2f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onEnableSpeaker)
                    ) {
                        Text(
                            text = "Speaker On",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = theater.emerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
