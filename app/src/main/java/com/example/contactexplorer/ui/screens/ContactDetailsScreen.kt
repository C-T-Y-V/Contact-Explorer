/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.contactexplorer.ExplorerViewModel
import com.example.contactexplorer.data.CallRecording
import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.data.LabeledValue
import com.example.contactexplorer.feature.appearance.explorerColors
import com.example.contactexplorer.feature.calling.BlockedNumberRepository
import com.example.contactexplorer.feature.calling.CallAudioPlayer
import com.example.contactexplorer.feature.calling.CallNoteRepository
import com.example.contactexplorer.feature.calling.CallRecordingRepository
import com.example.contactexplorer.feature.groups.GroupPickerDialog
import com.example.contactexplorer.ui.calling.QuickRecordActivity
import com.example.contactexplorer.ui.components.Avatar
import com.example.contactexplorer.ui.components.DetailLine
import com.example.contactexplorer.ui.components.EmptyState
import com.example.contactexplorer.ui.components.RecordingLabelDialog
import com.example.contactexplorer.ui.components.ShareContactDialog
import com.example.contactexplorer.ui.components.shareCallRecording
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DetailsTab(val title: String) {
    OVERVIEW("Overview"),
    RECORDINGS("Recordings"),
    NOTES("Notes"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailsScreen(
    contactId: String,
    vm: ExplorerViewModel,
    onBack: () -> Unit,
    onEditContact: (Contact) -> Unit
) {
    val contact = vm.contacts.find { it.id == contactId }

    LaunchedEffect(contactId) {
        vm.markViewed(contactId)
    }

    if (contact == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Contact Not Found") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Box(Modifier.padding(padding)) {
                EmptyState(
                    title = "Contact Unavailable",
                    message = "This contact may have been deleted or moved.",
                    action = onBack,
                    actionLabel = "Back to list"
                )
            }
        }
        return
    }

    val isFavorite = contact.id in vm.favorites
    val assignedGroups = vm.groups.filter { g ->
        vm.memberships.any { it.contactId == contact.id && it.groupId == g.id }
    }
    val assignedTags = vm.tags.filter { t ->
        vm.tagAssignments.any { it.contactId == contact.id && it.tagId == t.id }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val blockedRepo = remember { BlockedNumberRepository(context) }
    val callNoteRepo = remember { CallNoteRepository(context) }
    val callRecordingRepo = remember { CallRecordingRepository(context) }

    val phones: List<LabeledValue> = remember(contact.phones, contact.primaryPhone) {
        if (contact.phones.isNotEmpty()) {
            contact.phones
        } else if (contact.primaryPhone.isNotBlank()) {
            listOf(LabeledValue(value = contact.primaryPhone, label = "Mobile"))
        } else {
            emptyList()
        }
    }

    val recordingPhoneKeys = remember(phones, contact.primaryPhone) {
        (phones.map { it.value } + contact.primaryPhone).filter { it.isNotBlank() }.distinct()
    }
    val contactRecordings by remember(contact.id, recordingPhoneKeys) {
        callRecordingRepo.observeRecordingsForContactOrNumbers(contact.id, recordingPhoneKeys)
    }.collectAsState(initial = emptyList())
    val audioPlaybackState by CallAudioPlayer.playbackState.collectAsState()

    LaunchedEffect(audioPlaybackState.errorMessage) {
        audioPlaybackState.errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            CallAudioPlayer.clearError()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            CallAudioPlayer.stop()
        }
    }

    val blockedNumbers by blockedRepo.blockedNumbers.collectAsState(initial = emptyList())
    val isContactBlocked = remember(blockedNumbers, contact) {
        val cleanPrimary = blockedRepo.normalize(contact.primaryPhone)
        cleanPrimary.isNotBlank() && (
            blockedNumbers.any { it.normalizedNumber == cleanPrimary } ||
            blockedNumbers.any { b ->
                val bDig = b.number.filter { it.isDigit() }
                val cDig = contact.primaryPhone.filter { it.isDigit() }
                bDig.isNotEmpty() && cDig.isNotEmpty() && (cDig.endsWith(bDig) || bDig.endsWith(cDig))
            }
        )
    }

    val contactNotes by callNoteRepo.observeNotesForContact(contact.id).collectAsState(initial = emptyList())

    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showGroupPicker by rememberSaveable { mutableStateOf(false) }
    var showShareDialog by rememberSaveable { mutableStateOf(false) }
    var showAddNoteDialog by rememberSaveable { mutableStateOf(false) }
    var showBlockConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var recordingToLabel by remember { mutableStateOf<CallRecording?>(null) }

    val emails: List<LabeledValue> = remember(contact.emails, contact.primaryEmail) {
        if (contact.emails.isNotEmpty()) {
            contact.emails
        } else if (contact.primaryEmail.isNotBlank()) {
            listOf(LabeledValue(value = contact.primaryEmail, label = "Email"))
        } else {
            emptyList()
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(DetailsTab.OVERVIEW) }
    val emerald = MaterialTheme.explorerColors.callEmerald
    val ruby = MaterialTheme.explorerColors.recRuby

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                title = { Text(contact.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.toggleFavorite(contact.id) }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showBlockConfirmDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = if (isContactBlocked) "Unblock contact" else "Block contact",
                            tint = if (isContactBlocked) ruby else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showShareDialog = true }) {
                        Icon(Icons.Default.Share, contentDescription = "Share contact")
                    }
                    if (vm.canWriteContacts) {
                        IconButton(onClick = { onEditContact(contact) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit contact")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete contact", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Courtyard Hero Profile & 4-Button Action Dock
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Avatar(contact.name, size = 84.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (contact.company.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = contact.company,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    val primaryPhone = phones.firstOrNull()?.value.orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        if (primaryPhone.isNotBlank()) {
                            ProfileActionDockButton(
                                icon = Icons.Default.Call,
                                label = "Call",
                                containerColor = emerald.copy(alpha = 0.16f),
                                contentColor = emerald,
                                onClick = { vm.launchCall(primaryPhone) }
                            )
                            ProfileActionDockButton(
                                icon = Icons.Default.Message,
                                label = "Message",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                onClick = { vm.launchSms(primaryPhone) }
                            )
                        }
                        ProfileActionDockButton(
                            icon = Icons.Default.Mic,
                            label = "Record",
                            containerColor = ruby.copy(alpha = 0.16f),
                            contentColor = ruby,
                            onClick = {
                                context.startActivity(
                                    QuickRecordActivity.createIntent(
                                        context = context,
                                        phoneNumber = contact.primaryPhone,
                                        callerName = contact.name,
                                        contactId = contact.id,
                                        autoStart = false
                                    )
                                )
                            }
                        )
                        ProfileActionDockButton(
                            icon = Icons.Default.EditNote,
                            label = "Note",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { showAddNoteDialog = true }
                        )
                    }
                }
            }

            // Segmented Tabs: Overview | Recordings | Notes
            DetailsSegmentedTabs(
                selected = selectedTab,
                recordingsCount = contactRecordings.size,
                notesCount = contactNotes.size,
                onSelect = { selectedTab = it }
            )

            when (selectedTab) {
                DetailsTab.OVERVIEW -> {
                    if (phones.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Phone Numbers",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                phones.forEach { p ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                            Text(p.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { vm.launchCall(p.value) }) {
                                            Icon(Icons.Default.Call, "Call ${p.value}", tint = emerald)
                                        }
                                        IconButton(onClick = { vm.launchSms(p.value) }) {
                                            Icon(Icons.Default.Message, "Message ${p.value}", tint = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (emails.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Email Addresses",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                emails.forEach { e ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(e.value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                            Text(e.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { vm.launchEmail(e.value) }) {
                                            Icon(Icons.Default.Email, "Email ${e.value}", tint = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Contact Details",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            DetailLine("Address", contact.address)
                            DetailLine("Company", contact.company)
                            DetailLine("Notes", contact.note)
                            DetailLine("Groups", assignedGroups.joinToString { it.name }.ifBlank { "Ungrouped" })
                            DetailLine("Tags", assignedTags.joinToString { it.name }.ifBlank { "None" })
                        }
                    }

                    OutlinedButton(
                        onClick = { showGroupPicker = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Folder, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Move to group")
                    }
                }

                DetailsTab.RECORDINGS -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Call Recordings (${contactRecordings.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                TextButton(
                                    onClick = {
                                        context.startActivity(
                                            QuickRecordActivity.createIntent(
                                                context = context,
                                                phoneNumber = contact.primaryPhone,
                                                callerName = contact.name,
                                                contactId = contact.id,
                                                autoStart = false
                                            )
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.Mic, null, modifier = Modifier.size(16.dp), tint = ruby)
                                    Spacer(Modifier.width(4.dp))
                                    Text("New Memo", color = ruby)
                                }
                            }

                            if (contactRecordings.isEmpty()) {
                                Text(
                                    text = "No call recordings for this contact yet. Tap Record above or during any call to save audio here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val recDateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
                                contactRecordings.forEach { rec ->
                                    val isCurrentPlaying = audioPlaybackState.activeFilePath == rec.filePath && audioPlaybackState.isPlaying
                                    val isCurrentLoaded = audioPlaybackState.activeFilePath == rec.filePath

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isCurrentLoaded) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isCurrentLoaded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    if (rec.label.isNotBlank()) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.secondaryContainer
                                                        ) {
                                                            Text(
                                                                text = rec.label,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                fontSize = 10.sp
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = recDateFormat.format(Date(rec.recordedAt)),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "${rec.durationFormatted} · ${rec.fileSizeFormatted}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    IconButton(
                                                        onClick = { CallAudioPlayer.play(rec.filePath) },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isCurrentPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                            contentDescription = if (isCurrentPlaying) "Pause" else "Play",
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { recordingToLabel = rec },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Edit,
                                                            contentDescription = "Edit label",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { shareCallRecording(context, rec) },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Share,
                                                            contentDescription = "Share recording",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            scope.launch {
                                                                callRecordingRepo.deleteRecording(rec.id, rec.filePath)
                                                                if (isCurrentLoaded) CallAudioPlayer.stop()
                                                                Toast.makeText(context, "Recording deleted", Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "Delete recording",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            if (isCurrentLoaded) {
                                                Slider(
                                                    value = audioPlaybackState.progress,
                                                    onValueChange = { CallAudioPlayer.seekToFraction(it) },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = audioPlaybackState.formattedCurrent,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { CallAudioPlayer.cyclePlaybackSpeed() }
                                                    ) {
                                                        Text(
                                                            text = "Speed ${audioPlaybackState.formattedSpeed}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = audioPlaybackState.formattedTotal,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DetailsTab.NOTES -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EditNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Call Notes & Transcripts (${contactNotes.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                IconButton(
                                    onClick = { showAddNoteDialog = true },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add note", tint = MaterialTheme.colorScheme.primary)
                                }
                            }

                            if (contactNotes.isEmpty()) {
                                Text(
                                    text = "No notes recorded yet. Quick notes taken during calls or from the Note button above will appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
                                contactNotes.forEach { note ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = note.tag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        fontSize = 10.sp
                                                    )
                                                }

                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = dateFormat.format(Date(note.createdAt)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontSize = 11.sp
                                                    )
                                                    IconButton(
                                                        onClick = { scope.launch { callNoteRepo.deleteNote(note.id) } },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Delete,
                                                            contentDescription = "Delete note",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = note.noteText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    recordingToLabel?.let { target ->
        RecordingLabelDialog(
            initialLabel = target.label,
            onDismiss = { recordingToLabel = null },
            onSave = { newLabel ->
                recordingToLabel = null
                scope.launch {
                    callRecordingRepo.updateLabel(target.id, newLabel)
                    Toast.makeText(context, "Recording label updated", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showBlockConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showBlockConfirmDialog = false },
            title = { Text(if (isContactBlocked) "Unblock ${contact.name}?" else "Block ${contact.name}?") },
            text = {
                Text(
                    if (isContactBlocked) "Calls and messages from this contact will no longer be rejected automatically."
                    else "Calls from this contact will be automatically rejected before ringing."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockConfirmDialog = false
                        scope.launch {
                            if (isContactBlocked) {
                                blockedRepo.unblockNumber(contact.primaryPhone)
                                Toast.makeText(context, "Unblocked ${contact.name}", Toast.LENGTH_SHORT).show()
                            } else {
                                blockedRepo.blockNumber(contact.primaryPhone, contact.name, "Blocked from Contact Profile")
                                Toast.makeText(context, "Blocked ${contact.name}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (isContactBlocked) "Unblock" else "Block Contact",
                        color = if (isContactBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddNoteDialog) {
        var noteInput by rememberSaveable { mutableStateOf("") }
        var selectedTag by rememberSaveable { mutableStateOf("General") }
        val tags = listOf("General", "Follow-up", "Meeting", "Urgent", "Quote", "Task")

        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = { Text("Add Note for ${contact.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        placeholder = { Text("Enter conversation notes or action points…") },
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
                        if (noteInput.isNotBlank()) {
                            showAddNoteDialog = false
                            scope.launch {
                                callNoteRepo.saveNote(
                                    contactId = contact.id,
                                    phoneNumber = contact.primaryPhone,
                                    contactName = contact.name,
                                    noteText = noteInput,
                                    tag = selectedTag
                                )
                                Toast.makeText(context, "Note saved", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = noteInput.isNotBlank()
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddNoteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Contact") },
            text = { Text("Are you sure you want to delete '${contact.name}'? It will be moved to the local Recycle Bin and removed from your phone address book.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        vm.delete(contact.id)
                        onBack()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showGroupPicker) {
        val currentGroupId = vm.memberships.find { it.contactId == contact.id }?.groupId
        GroupPickerDialog(
            title = "Assign Group for ${contact.name}",
            groups = vm.groups,
            selectedGroupId = currentGroupId,
            mixedSelection = false,
            onDismiss = { showGroupPicker = false },
            onSelect = { groupId ->
                vm.moveToGroup(listOf(contact.id), groupId)
                showGroupPicker = false
            }
        )
    }

    if (showShareDialog) {
        ShareContactDialog(
            contacts = listOf(contact),
            onDismiss = { showShareDialog = false },
            onShare = { fields ->
                showShareDialog = false
                val phoneText = if ("phone" in fields) phones.joinToString("; ") { it.value } else ""
                val emailText = if ("email" in fields) emails.joinToString("; ") { it.value } else ""
                val content = buildString {
                    appendLine("Contact: ${contact.name}")
                    if (phoneText.isNotBlank()) appendLine("Phone: $phoneText")
                    if (emailText.isNotBlank()) appendLine("Email: $emailText")
                    if ("company" in fields && contact.company.isNotBlank()) appendLine("Company: ${contact.company}")
                    if ("address" in fields && contact.address.isNotBlank()) appendLine("Address: ${contact.address}")
                    if ("notes" in fields && contact.note.isNotBlank()) appendLine("Notes: ${contact.note}")
                }
                vm.shareText("Contact: ${contact.name}", content)
            }
        )
    }
}

@Composable
private fun ProfileActionDockButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = containerColor
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DetailsSegmentedTabs(
    selected: DetailsTab,
    recordingsCount: Int,
    notesCount: Int,
    onSelect: (DetailsTab) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DetailsTab.entries.forEach { tab ->
                val badge = when (tab) {
                    DetailsTab.OVERVIEW -> tab.title
                    DetailsTab.RECORDINGS -> "${tab.title} ($recordingsCount)"
                    DetailsTab.NOTES -> "${tab.title} ($notesCount)"
                }
                val isSelected = selected == tab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(tab) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
