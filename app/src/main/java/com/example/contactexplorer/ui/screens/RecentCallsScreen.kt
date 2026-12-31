/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Voicemail
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.feature.appearance.avatarColorsFor
import com.example.contactexplorer.feature.appearance.explorerColors
import com.example.contactexplorer.feature.calling.BlockedNumberRepository
import com.example.contactexplorer.feature.calling.CallAudioPlayer
import com.example.contactexplorer.feature.calling.CallNoteRepository
import com.example.contactexplorer.feature.calling.CallRecordingRepository
import com.example.contactexplorer.feature.calling.CallReminderRepository
import com.example.contactexplorer.feature.calling.PhoneNumberMatcher
import com.example.contactexplorer.feature.calling.SpamDetectionEngine
import com.example.contactexplorer.feature.calling.TelephonyCallRecord
import com.example.contactexplorer.feature.calling.TelephonyCallType
import com.example.contactexplorer.ui.components.EmptyState
import kotlinx.coroutines.launch

private enum class CallFilter(val label: String) {
    ALL("All"),
    MISSED("Missed"),
    INCOMING("Incoming"),
    OUTGOING("Outgoing")
}

/**
 * Enterprise Telephony Call History Screen.
 * Displays device-level incoming, outgoing, and missed call logs with caller matching,
 * detailed duration/timestamps, and instant telephony actions.
 */
@Composable
fun RecentCallsScreen(
    callLogs: List<TelephonyCallRecord>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onCallNumber: (String) -> Unit,
    onSendSms: (String) -> Unit,
    onCreateContact: (String) -> Unit,
    onAddToExistingContact: (String) -> Unit,
    onOpenContactDetails: (String) -> Unit,
    onDeleteCallLog: (Long) -> Unit,
    onClearAllLogs: () -> Unit,
    onOpenBlockedNumbers: () -> Unit = {},
    onOpenRecordings: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedFilter by rememberSaveable { mutableStateOf(CallFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedCallId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var noteTargetRecord by remember { mutableStateOf<TelephonyCallRecord?>(null) }
    var reminderTargetRecord by remember { mutableStateOf<TelephonyCallRecord?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val blockedRepo = remember { BlockedNumberRepository(context) }
    val callNoteRepo = remember { CallNoteRepository(context) }
    val callReminderRepo = remember { CallReminderRepository(context) }
    val callRecordingRepo = remember { CallRecordingRepository(context) }

    val blockedNumbers by blockedRepo.blockedNumbers.collectAsState(initial = emptyList())
    val recordings by callRecordingRepo.allRecordings.collectAsState(initial = emptyList())
    val playbackState by CallAudioPlayer.playbackState.collectAsState()
    val blockedNormalizedSet = remember(blockedNumbers) {
        blockedNumbers.map { it.normalizedNumber }.toSet()
    }

    LaunchedEffect(playbackState.errorMessage) {
        playbackState.errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            CallAudioPlayer.clearError()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            CallAudioPlayer.stop()
        }
    }

    if (!hasPermission) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(
                title = "Telephony Call History",
                message = "Allow Call Log access to view incoming, outgoing, and missed calls directly inside Contact Explorer.",
                action = onRequestPermission,
                actionLabel = "Grant Call Log Access"
            )
        }
        return
    }

    val filteredLogs = remember(callLogs, selectedFilter, searchQuery) {
        val base = when (selectedFilter) {
            CallFilter.ALL -> callLogs
            CallFilter.MISSED -> callLogs.filter { it.isMissedOrRejected }
            CallFilter.INCOMING -> callLogs.filter { it.type == TelephonyCallType.INCOMING }
            CallFilter.OUTGOING -> callLogs.filter { it.type == TelephonyCallType.OUTGOING }
        }
        if (searchQuery.isBlank()) {
            base
        } else {
            val q = searchQuery.trim()
            val qDigits = PhoneNumberMatcher.digitsOnly(q)
            base.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.number.contains(q, ignoreCase = true) ||
                    (qDigits.isNotEmpty() && PhoneNumberMatcher.digitsOnly(it.number).contains(qDigits))
            }
        }.distinctBy { it.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Search & Filter Header
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search call history…") },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(CallFilter.entries.toList()) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) }
                )
            }
            item {
                AssistChip(
                    onClick = onOpenRecordings,
                    label = { Text("Recordings") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.explorerColors.recRuby
                        )
                    }
                )
            }
            item {
                AssistChip(
                    onClick = onOpenAnalytics,
                    label = { Text("Analytics") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Analytics,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
        }

        noteTargetRecord?.let { target ->
            QuickCallNoteDialog(
                target = target,
                onDismiss = { noteTargetRecord = null },
                onSave = { text, tag ->
                    scope.launch {
                        callNoteRepo.saveNote(
                            contactId = target.matchedContact?.id,
                            phoneNumber = target.number,
                            contactName = target.displayName,
                            noteText = text,
                            tag = tag,
                            callDuration = target.durationSeconds
                        )
                        Toast.makeText(context, "Call note saved to timeline", Toast.LENGTH_SHORT).show()
                    }
                    noteTargetRecord = null
                }
            )
        }

        reminderTargetRecord?.let { target ->
            QuickFollowUpReminderDialog(
                target = target,
                onDismiss = { reminderTargetRecord = null },
                onSave = { minutes, note ->
                    scope.launch {
                        callReminderRepo.scheduleQuick(
                            phoneNumber = target.number,
                            contactName = target.displayName,
                            contactId = target.matchedContact?.id,
                            minutesFromNow = minutes.toInt(),
                            note = note
                        )
                        Toast.makeText(context, "Follow-up reminder scheduled", Toast.LENGTH_SHORT).show()
                        reminderTargetRecord = null
                    }
                }
            )
        }

        if (filteredLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    title = if (searchQuery.isBlank()) "No ${selectedFilter.label.lowercase()} calls" else "No matching call records",
                    message = if (searchQuery.isBlank()) "Recent phone calls will appear here automatically." else "Try searching with a different name or number."
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(filteredLogs, key = { it.id }) { record ->
                    val isExpanded = expandedCallId == record.id
                    val cleanNum = remember(record.number) { blockedRepo.normalize(record.number) }
                    val isBlocked = cleanNum.isNotBlank() && (
                        cleanNum in blockedNormalizedSet ||
                        blockedNumbers.any { b ->
                            val bDig = b.number.filter { it.isDigit() }
                            val rDig = record.number.filter { it.isDigit() }
                            bDig.isNotEmpty() && rDig.isNotEmpty() && (rDig.endsWith(bDig) || bDig.endsWith(rDig))
                        }
                    )
                    val matchingRecording = remember(recordings, record.number, record.timestamp, record.durationSeconds) {
                        val callStart = record.timestamp - 15_000L
                        val callEnd = record.timestamp + (record.durationSeconds * 1000L) + 30_000L
                        recordings.firstOrNull { rec ->
                            PhoneNumberMatcher.matches(rec.phoneNumber, record.number) &&
                                rec.recordedAt in callStart..callEnd
                        }
                    }
                    val hasCallerRecordings = remember(recordings, record.number, matchingRecording) {
                        matchingRecording != null || recordings.any { PhoneNumberMatcher.matches(it.phoneNumber, record.number) }
                    }
                    val isPlayingMatchedRecording = matchingRecording != null &&
                        playbackState.activeFilePath == matchingRecording.filePath &&
                        playbackState.isPlaying

                    CallLogCard(
                        record = record,
                        isExpanded = isExpanded,
                        isBlocked = isBlocked,
                        hasMatchedRecording = matchingRecording != null,
                        hasCallerRecordings = hasCallerRecordings,
                        isPlayingRecording = isPlayingMatchedRecording,
                        onClick = {
                            expandedCallId = if (isExpanded) null else record.id
                        },
                        onCall = { onCallNumber(record.number) },
                        onSendSms = { onSendSms(record.number) },
                        onCreateContact = { onCreateContact(record.number) },
                        onAddToExisting = { onAddToExistingContact(record.number) },
                        onOpenContact = {
                            record.matchedContact?.let { onOpenContactDetails(it.id) }
                        },
                        onCopyNumber = {
                            clipboardManager.setText(AnnotatedString(record.number))
                            Toast.makeText(context, "Number copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        onDelete = {
                            onDeleteCallLog(record.id)
                            if (isExpanded) expandedCallId = null
                        },
                        onToggleBlock = {
                            if (isBlocked) {
                                scope.launch {
                                    blockedRepo.unblockNumber(record.number)
                                    Toast.makeText(context, "Unblocked ${record.displayName}", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                scope.launch {
                                    blockedRepo.blockNumber(record.number, record.displayName, "Blocked from call history")
                                    Toast.makeText(context, "Blocked ${record.displayName}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onAddNote = {
                            noteTargetRecord = record
                        },
                        onScheduleReminder = {
                            reminderTargetRecord = record
                        },
                        onPlayOrOpenRecording = {
                            if (matchingRecording != null) {
                                CallAudioPlayer.play(matchingRecording.filePath)
                            } else {
                                onOpenRecordings()
                            }
                        }
                    )
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear all call history?") },
            text = { Text("This will permanently remove all call records from your device's call log.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllLogs()
                        showClearConfirmDialog = false
                    }
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CallLogCard(
    record: TelephonyCallRecord,
    isExpanded: Boolean,
    isBlocked: Boolean = false,
    hasMatchedRecording: Boolean = false,
    hasCallerRecordings: Boolean = false,
    isPlayingRecording: Boolean = false,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onSendSms: () -> Unit,
    onCreateContact: () -> Unit,
    onAddToExisting: () -> Unit,
    onOpenContact: () -> Unit,
    onCopyNumber: () -> Unit,
    onDelete: () -> Unit,
    onToggleBlock: () -> Unit = {},
    onAddNote: () -> Unit = {},
    onScheduleReminder: () -> Unit = {},
    onPlayOrOpenRecording: () -> Unit = {}
) {
    val spamVerdict = remember(record.number, record.isSavedContact, isBlocked) {
        SpamDetectionEngine.evaluate(record.number, isSavedContact = record.isSavedContact, isUserBlocked = isBlocked)
    }

    val emerald = MaterialTheme.explorerColors.callEmerald
    val ruby = MaterialTheme.explorerColors.recRuby
    val (avatarBg, avatarFg) = MaterialTheme.explorerColors.avatarColorsFor(record.displayName)

    val callColor = when (record.type) {
        TelephonyCallType.INCOMING -> emerald
        TelephonyCallType.OUTGOING -> MaterialTheme.colorScheme.primary
        TelephonyCallType.MISSED, TelephonyCallType.REJECTED -> ruby
        TelephonyCallType.BLOCKED -> ruby
        TelephonyCallType.VOICEMAIL -> MaterialTheme.colorScheme.secondary
        TelephonyCallType.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val callIcon = when (record.type) {
        TelephonyCallType.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
        TelephonyCallType.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
        TelephonyCallType.MISSED, TelephonyCallType.REJECTED -> Icons.AutoMirrored.Filled.CallMissed
        TelephonyCallType.VOICEMAIL -> Icons.Default.Voicemail
        else -> Icons.Default.Phone
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Caller Avatar & Direction Badge
                Box(modifier = Modifier.size(48.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (record.isSavedContact) avatarBg else MaterialTheme.colorScheme.surfaceContainerHighest,
                        border = BorderStroke(1.dp, (if (record.isSavedContact) avatarFg else MaterialTheme.colorScheme.outline).copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (record.isSavedContact) {
                                Text(
                                    text = record.displayName.firstOrNull()?.uppercase() ?: "?",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = avatarFg
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Direction Badge Overlay
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = callIcon,
                                contentDescription = record.type.label,
                                tint = callColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Caller Details
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = record.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (record.isMissedOrRejected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (record.isMissedOrRejected && !record.isSavedContact) ruby else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${record.type.label} · ${record.formattedDuration}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (record.isMissedOrRejected) ruby else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )

                        if (isBlocked) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ruby.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Blocked",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ruby,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        } else if (spamVerdict.isSpamLikely) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ruby.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = ruby,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = spamVerdict.badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ruby,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        if (hasMatchedRecording) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isPlayingRecording) ruby.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (isPlayingRecording) "PLAYING" else "REC",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPlayingRecording) ruby else MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    if (record.isSavedContact && record.number.isNotBlank()) {
                        Text(
                            text = record.number,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }

                // Timestamp & Call Button
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = record.formattedTimestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )

                    IconButton(
                        onClick = onCall,
                        modifier = Modifier
                            .size(38.dp)
                            .background(emerald.copy(alpha = 0.15f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Call ${record.displayName}",
                            tint = emerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Expanded Quick Action Drawer
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            AssistChip(
                                onClick = onCall,
                                label = { Text("Call") },
                                leadingIcon = { Icon(Icons.Default.Call, null, modifier = Modifier.size(14.dp)) }
                            )
                        }

                        item {
                            AssistChip(
                                onClick = onSendSms,
                                label = { Text("SMS") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Message, null, modifier = Modifier.size(14.dp)) }
                            )
                        }

                        if (record.isSavedContact) {
                            item {
                                AssistChip(
                                    onClick = onOpenContact,
                                    label = { Text("View contact") },
                                    leadingIcon = { Icon(Icons.Default.Person, null, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        } else {
                            item {
                                AssistChip(
                                    onClick = onCreateContact,
                                    label = { Text("Create contact") },
                                    leadingIcon = { Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(14.dp)) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }

                            item {
                                AssistChip(
                                    onClick = onAddToExisting,
                                    label = { Text("Add to existing") },
                                    leadingIcon = { Icon(Icons.Default.GroupAdd, null, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }

                        item {
                            AssistChip(
                                onClick = onCopyNumber,
                                label = { Text("Copy") },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(14.dp)) }
                            )
                        }

                        item {
                            AssistChip(
                                onClick = onToggleBlock,
                                label = { Text(if (isBlocked) "Unblock" else "Block") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Block,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (isBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    labelColor = if (isBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            )
                        }

                        item {
                            AssistChip(
                                onClick = onAddNote,
                                label = { Text("Call note") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.EditNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                        }

                        item {
                            AssistChip(
                                onClick = onScheduleReminder,
                                label = { Text("Follow-up") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Alarm,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                        }

                        if (hasCallerRecordings) {
                            item {
                                AssistChip(
                                    onClick = onPlayOrOpenRecording,
                                    label = {
                                        Text(
                                            when {
                                                hasMatchedRecording && isPlayingRecording -> "Pause REC"
                                                hasMatchedRecording -> "Play REC"
                                                else -> "Recordings"
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when {
                                                hasMatchedRecording && isPlayingRecording -> Icons.Default.Pause
                                                hasMatchedRecording -> Icons.Default.PlayArrow
                                                else -> Icons.Default.GraphicEq
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                )
                            }
                        }

                        item {
                            AssistChip(
                                onClick = onDelete,
                                label = { Text("Delete log") },
                                leadingIcon = { Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error) },
                                colors = AssistChipDefaults.assistChipColors(
                                    labelColor = MaterialTheme.colorScheme.error
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCallNoteDialog(
    target: TelephonyCallRecord,
    onDismiss: () -> Unit,
    onSave: (text: String, tag: String) -> Unit
) {
    var noteText by rememberSaveable { mutableStateOf("") }
    var selectedTag by rememberSaveable { mutableStateOf("General") }
    val tags = listOf("General", "Follow-up", "Meeting", "Urgent", "Quote")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Call Note", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Add note for ${target.displayName} (${target.number}):",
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
                    placeholder = { Text("Notes from call or action items…") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (noteText.isNotBlank()) {
                        onSave(noteText, selectedTag)
                    }
                },
                enabled = noteText.isNotBlank()
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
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
private fun QuickFollowUpReminderDialog(
    target: TelephonyCallRecord,
    onDismiss: () -> Unit,
    onSave: (minutesAhead: Long, note: String) -> Unit
) {
    var selectedMinutes by rememberSaveable { mutableStateOf(60L) }
    var noteText by rememberSaveable { mutableStateOf("") }

    val options = listOf(
        15L to "15 mins",
        60L to "1 hour",
        180L to "3 hours",
        1440L to "Tomorrow"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Schedule Follow-Up", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Remind to call ${target.displayName} (${target.number}):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "When:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(options) { (minutes, label) ->
                        FilterChip(
                            selected = selectedMinutes == minutes,
                            onClick = { selectedMinutes = minutes },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Reason or agenda (optional)…") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedMinutes, noteText)
                }
            ) {
                Text("Set Reminder", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
