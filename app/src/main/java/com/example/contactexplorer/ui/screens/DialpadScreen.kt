/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Voicemail
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.feature.appearance.avatarColorsFor
import com.example.contactexplorer.feature.appearance.explorerColors
import com.example.contactexplorer.feature.calling.PhoneNumberMatcher
import com.example.contactexplorer.feature.calling.SpamDetectionEngine
import com.example.contactexplorer.feature.calling.SpeedDialEntry
import com.example.contactexplorer.feature.calling.T9Matcher

/**
 * Enterprise audio feedback generator for DTMF phone tones.
 */
private object DialpadTonePlayer {
    private var toneGenerator: ToneGenerator? = null

    fun play(char: Char) {
        runCatching {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, 65)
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
            tone?.let { toneGenerator?.startTone(it, 100) }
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
 * Enterprise Material 3 Dialpad Screen.
 * Features:
 * - Real-time T9 predictive contact search.
 * - Dynamic Save / Not Save options (Create new contact, Add to existing, Send SMS, Copy).
 * - Full 12-key tactile dialer with long-press '+' support and DTMF tones.
 * - Direct one-tap calling with permission integration.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialpadScreen(
    contacts: List<Contact>,
    speedDials: Map<Int, SpeedDialEntry> = emptyMap(),
    isDefaultDialer: Boolean = false,
    onCallNumber: (String) -> Unit,
    onCreateContact: (String) -> Unit,
    onAddToExistingContact: (String) -> Unit,
    onOpenContactDetails: (String) -> Unit,
    onSendSms: (String) -> Unit,
    onAssignSpeedDial: (digit: Int, contactId: String?, name: String, phone: String) -> Unit = { _, _, _, _ -> },
    onRemoveSpeedDial: (digit: Int) -> Unit = {},
    onSetCustomVoicemail: (String) -> Unit = {},
    onClearAllSpeedDials: () -> Unit = {},
    onRequestDefaultDialer: () -> Unit = {},
    onTestInCallScreen: () -> Unit = {},
    onOpenBlockedNumbers: () -> Unit = {},
    onOpenRecordings: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var typedNumber by rememberSaveable { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val systemClipboard = remember(context) {
        context.getSystemService(ClipboardManager::class.java)
    }

    val pasteFromClipboard: () -> Unit = {
        val rawText = runCatching {
            systemClipboard?.primaryClip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(context)
                ?.toString()
        }.getOrNull().orEmpty()
        val dialable = PhoneNumberMatcher.extractDialableNumber(rawText)
        if (dialable.isNotBlank()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            typedNumber = dialable
            Toast.makeText(context, "Pasted $dialable", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "No phone number found in clipboard", Toast.LENGTH_SHORT).show()
        }
    }

    // Speed Dial Dialog & Sheet States
    var showSpeedDialManagerSheet by rememberSaveable { mutableStateOf(false) }
    var unassignedSlotForPrompt by rememberSaveable { mutableStateOf<Int?>(null) }
    var targetDigitForAssign by rememberSaveable { mutableStateOf<Int?>(null) }
    var showEditVoicemailDialog by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            DialpadTonePlayer.release()
        }
    }

    // T9 Real-time Predictive Matching
    val matchedContacts = remember(typedNumber, contacts) {
        if (typedNumber.isBlank()) emptyList()
        else T9Matcher.search(contacts, typedNumber).distinctBy { it.id }.take(8)
    }

    val exactMatchContact = remember(typedNumber, contacts) {
        val cleanTyped = PhoneNumberMatcher.digitsOnly(typedNumber)
        if (cleanTyped.length >= 4) {
            contacts.firstOrNull { c ->
                PhoneNumberMatcher.matches(typedNumber, c.primaryPhone) ||
                    c.phones.any { PhoneNumberMatcher.matches(typedNumber, it.value) }
            }
        } else null
    }

    val upperScrollState = rememberScrollState()
    val emerald = MaterialTheme.explorerColors.callEmerald
    val onEmerald = MaterialTheme.explorerColors.onCallEmerald

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- BOUNDED UPPER VIEWPORT: Never shifts or overlaps the anchored keypad ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(upperScrollState)
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (typedNumber.isEmpty()) Arrangement.SpaceBetween else Arrangement.Bottom
            ) {
                if (typedNumber.isEmpty()) {
                    // Quick Tools & Setup Strip when idle
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            item {
                                AssistChip(
                                    onClick = pasteFromClipboard,
                                    label = { Text("Paste", fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(Icons.Default.ContentPaste, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = { showSpeedDialManagerSheet = true },
                                    label = { Text("Speed Dial") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Speed, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = onOpenRecordings,
                                    label = { Text("Recordings") },
                                    leadingIcon = {
                                        Icon(Icons.Default.GraphicEq, null, Modifier.size(16.dp), tint = MaterialTheme.explorerColors.recRuby)
                                    }
                                )
                            }
                            item {
                                AssistChip(
                                    onClick = onOpenReminders,
                                    label = { Text("Follow-ups") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Alarm, null, Modifier.size(16.dp), tint = MaterialTheme.explorerColors.holdSaffron)
                                    }
                                )
                            }
                        }

                        if (!isDefaultDialer) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onRequestDefaultDialer() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Call,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Set as Default Phone App",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Enables custom courtyard in-call screen & call controls",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "Enable",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // T9 Matched Contacts Ribbon (stays cleanly above dialed digits)
                    AnimatedVisibility(
                        visible = matchedContacts.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Text(
                                text = "Matches (${matchedContacts.size}) · Tap to fill",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp)
                            ) {
                                items(matchedContacts, key = { it.id }) { contact ->
                                    val (avatarBg, avatarFg) = MaterialTheme.explorerColors.avatarColorsFor(contact.name)
                                    Card(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                val num = contact.primaryPhone.ifBlank { typedNumber }
                                                typedNumber = num
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = avatarBg,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onOpenContactDetails(contact.id) }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = contact.name.firstOrNull()?.uppercase() ?: "?",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = avatarFg
                                                    )
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = contact.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = contact.primaryPhone,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            IconButton(
                                                onClick = { onCallNumber(contact.primaryPhone) },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Call,
                                                    contentDescription = "Call",
                                                    tint = emerald,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Status Banner (Saved vs Unsaved + Spam Threat Detection)
                    val dialpadSpamVerdict = remember(typedNumber, exactMatchContact) {
                        if (typedNumber.length >= 3 && exactMatchContact == null) {
                            SpamDetectionEngine.evaluate(typedNumber, isSavedContact = false, isUserBlocked = false)
                        } else null
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (exactMatchContact != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(
                                    if (exactMatchContact != null) Modifier.clickable { onOpenContactDetails(exactMatchContact.id) }
                                    else Modifier
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (exactMatchContact != null) Icons.Default.Person else Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = if (exactMatchContact != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (exactMatchContact != null) "Saved: ${exactMatchContact.name}" else "Unsaved Number",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (exactMatchContact != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (dialpadSpamVerdict?.isSpamLikely == true) {
                            val ruby = MaterialTheme.explorerColors.recRuby
                            Surface(
                                shape = CircleShape,
                                color = ruby.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ruby.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = ruby,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = dialpadSpamVerdict.badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ruby
                                    )
                                }
                            }
                        }
                    }
                }

                // Dialed Number Display Field (always cleanly visible above divider)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = {
                                if (typedNumber.isEmpty()) pasteFromClipboard()
                            },
                            onLongClick = pasteFromClipboard
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (typedNumber.isEmpty()) {
                        Text(
                            text = "Dial a number or tap to paste…",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    } else {
                        val textSize = when {
                            typedNumber.length <= 9 -> 34.sp
                            typedNumber.length <= 13 -> 26.sp
                            typedNumber.length <= 18 -> 21.sp
                            else -> 17.sp
                        }
                        Text(
                            text = typedNumber,
                            fontSize = textSize,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Quick Actions Row when typing
                AnimatedVisibility(
                    visible = typedNumber.isNotBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        item {
                            AssistChip(
                                onClick = { onCreateContact(typedNumber) },
                                label = { Text("Create contact", fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Default.PersonAdd, null, Modifier.size(16.dp)) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { onAddToExistingContact(typedNumber) },
                                label = { Text("Add to existing") },
                                leadingIcon = { Icon(Icons.Default.GroupAdd, null, Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { onSendSms(typedNumber) },
                                label = { Text("SMS") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Message, null, Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    systemClipboard?.setPrimaryClip(ClipData.newPlainText("Phone number", typedNumber))
                                    Toast.makeText(context, "Number copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                label = { Text("Copy") },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = pasteFromClipboard,
                                label = { Text("Paste") },
                                leadingIcon = { Icon(Icons.Default.ContentPaste, null, Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { typedNumber = "" },
                                label = { Text("Clear") },
                                leadingIcon = { Icon(Icons.Default.Close, null, Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            modifier = Modifier.padding(bottom = 10.dp)
        )

        // --- ANCHORED BOTTOM KEYPAD DECK: Static height, zero jitter ---
        Column(
            modifier = Modifier.fillMaxWidth(0.94f),
            verticalArrangement = Arrangement.spacedBy(9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val rows = remember(speedDials) {
                listOf(
                    listOf(
                        KeypadItem("1", "Voicemail"),
                        KeypadItem("2", "ABC", speedDialLabel = speedDials[2]?.displayName?.takeIf { speedDials[2]?.phoneNumber?.isNotBlank() == true }),
                        KeypadItem("3", "DEF", speedDialLabel = speedDials[3]?.displayName?.takeIf { speedDials[3]?.phoneNumber?.isNotBlank() == true })
                    ),
                    listOf(
                        KeypadItem("4", "GHI", speedDialLabel = speedDials[4]?.displayName?.takeIf { speedDials[4]?.phoneNumber?.isNotBlank() == true }),
                        KeypadItem("5", "JKL", speedDialLabel = speedDials[5]?.displayName?.takeIf { speedDials[5]?.phoneNumber?.isNotBlank() == true }),
                        KeypadItem("6", "MNO", speedDialLabel = speedDials[6]?.displayName?.takeIf { speedDials[6]?.phoneNumber?.isNotBlank() == true })
                    ),
                    listOf(
                        KeypadItem("7", "PQRS", speedDialLabel = speedDials[7]?.displayName?.takeIf { speedDials[7]?.phoneNumber?.isNotBlank() == true }),
                        KeypadItem("8", "TUV", speedDialLabel = speedDials[8]?.displayName?.takeIf { speedDials[8]?.phoneNumber?.isNotBlank() == true }),
                        KeypadItem("9", "WXYZ", speedDialLabel = speedDials[9]?.displayName?.takeIf { speedDials[9]?.phoneNumber?.isNotBlank() == true })
                    ),
                    listOf(
                        KeypadItem("*", ""),
                        KeypadItem("0", "+", hasPlus = true),
                        KeypadItem("#", "")
                    )
                )
            }

            for (row in rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (item in row) {
                        KeypadButton(
                            digit = item.digit,
                            letters = item.letters,
                            speedDialLabel = item.speedDialLabel,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                DialpadTonePlayer.play(item.digit.first())
                                typedNumber += item.digit
                            },
                            onLongClick = when {
                                item.hasPlus -> {
                                    {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        DialpadTonePlayer.play('0')
                                        typedNumber += "+"
                                    }
                                }
                                item.digit == "1" -> {
                                    {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        DialpadTonePlayer.play('1')
                                        val vmEntry = speedDials[1]
                                        val vmNumber = vmEntry?.phoneNumber?.ifBlank { "voicemail:" } ?: "voicemail:"
                                        Toast.makeText(context, "Calling Voicemail...", Toast.LENGTH_SHORT).show()
                                        onCallNumber(vmNumber)
                                    }
                                }
                                item.digit in "2".."9" -> {
                                    val slot = item.digit.toInt()
                                    val entry = speedDials[slot]
                                    {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        DialpadTonePlayer.play(item.digit.first())
                                        if (entry != null && entry.phoneNumber.isNotBlank()) {
                                            Toast.makeText(context, "Speed Dial $slot: Calling ${entry.displayName}...", Toast.LENGTH_SHORT).show()
                                            onCallNumber(entry.phoneNumber)
                                        } else {
                                            unassignedSlotForPrompt = slot
                                        }
                                    }
                                }
                                else -> null
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // --- BOTTOM CALL & BACKSPACE BAR ---
        Row(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (typedNumber.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.size(52.dp)
                ) {
                    IconButton(
                        onClick = { onCreateContact(typedNumber) },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "Save contact",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(52.dp))
            }

            Surface(
                shape = CircleShape,
                color = emerald,
                shadowElevation = 6.dp,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (typedNumber.isNotBlank()) {
                            onCallNumber(typedNumber)
                        } else {
                            Toast.makeText(context, "Type a number to call", Toast.LENGTH_SHORT).show()
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Call",
                        tint = onEmerald,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            if (typedNumber.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    typedNumber = typedNumber.dropLast(1)
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    typedNumber = ""
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Delete digit",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Spacer(Modifier.size(52.dp))
            }
        }

        // --- SPEED DIAL MANAGEMENT BOTTOM SHEET & DIALOGS ---
        if (showSpeedDialManagerSheet) {
            SpeedDialManagerSheet(
                speedDials = speedDials,
                onDismiss = { showSpeedDialManagerSheet = false },
                onCallNumber = { num ->
                    showSpeedDialManagerSheet = false
                    onCallNumber(num)
                },
                onAssignSlot = { digit ->
                    targetDigitForAssign = digit
                },
                onRemoveSlot = { digit ->
                    onRemoveSpeedDial(digit)
                },
                onEditVoicemail = {
                    showEditVoicemailDialog = true
                },
                onClearAll = {
                    onClearAllSpeedDials()
                },
                onTestInCallScreen = {
                    showSpeedDialManagerSheet = false
                    onTestInCallScreen()
                }
            )
        }

        if (unassignedSlotForPrompt != null) {
            UnassignedSpeedDialPromptDialog(
                digit = unassignedSlotForPrompt!!,
                onDismiss = { unassignedSlotForPrompt = null },
                onConfirmAssign = {
                    val d = unassignedSlotForPrompt!!
                    unassignedSlotForPrompt = null
                    targetDigitForAssign = d
                }
            )
        }

        if (targetDigitForAssign != null) {
            SpeedDialContactPickerSheet(
                targetDigit = targetDigitForAssign!!,
                contacts = contacts,
                onDismiss = { targetDigitForAssign = null },
                onSelectContact = { contact, phone ->
                    onAssignSpeedDial(targetDigitForAssign!!, contact.id, contact.name, phone)
                    Toast.makeText(context, "Assigned ${contact.name} to Speed Dial $targetDigitForAssign", Toast.LENGTH_SHORT).show()
                    targetDigitForAssign = null
                }
            )
        }

        if (showEditVoicemailDialog) {
            EditVoicemailDialog(
                currentNumber = speedDials[1]?.phoneNumber ?: "",
                onDismiss = { showEditVoicemailDialog = false },
                onSaveNumber = { newNum ->
                    onSetCustomVoicemail(newNum)
                    showEditVoicemailDialog = false
                }
            )
        }
    }
}

private data class KeypadItem(
    val digit: String,
    val letters: String,
    val hasPlus: Boolean = false,
    val speedDialLabel: String? = null
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadButton(
    digit: String,
    letters: String,
    speedDialLabel: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            val subLabel = when {
                digit == "1" -> "Voicemail"
                speedDialLabel != null -> speedDialLabel
                letters.isNotBlank() -> letters
                else -> ""
            }
            if (subLabel.isNotBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (speedDialLabel != null || digit == "1") 9.sp else 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (speedDialLabel != null || digit == "1") {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    },
                    letterSpacing = if (speedDialLabel != null || digit == "1") 0.sp else 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}
