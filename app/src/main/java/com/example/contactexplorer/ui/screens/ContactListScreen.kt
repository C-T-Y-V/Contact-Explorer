/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.contactexplorer.ExplorerViewModel
import com.example.contactexplorer.FilterMode
import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.data.SearchRequest
import com.example.contactexplorer.feature.ai.KeywordCategorizerDialog
import com.example.contactexplorer.feature.appearance.explorerColors
import com.example.contactexplorer.feature.calling.CallStateManager
import com.example.contactexplorer.feature.groups.GroupManagerDialog
import com.example.contactexplorer.feature.groups.GroupPickerDialog
import com.example.contactexplorer.feature.groups.GroupStateLogic
import com.example.contactexplorer.feature.groups.MergeGroupsDialog
import com.example.contactexplorer.plugins.FeatureDescriptor
import com.example.contactexplorer.plugins.KotlinSearchEngine
import com.example.contactexplorer.ui.calling.InCallActivity
import com.example.contactexplorer.ui.components.AddToExistingContactDialog
import com.example.contactexplorer.ui.components.Avatar
import com.example.contactexplorer.ui.components.ConfirmDialog
import com.example.contactexplorer.ui.components.ContactFormDialog
import com.example.contactexplorer.ui.components.ContactRow
import com.example.contactexplorer.ui.components.ContactTile
import com.example.contactexplorer.ui.components.EmptyState
import com.example.contactexplorer.ui.components.FavoritesGroupCard
import com.example.contactexplorer.ui.components.GroupCard
import com.example.contactexplorer.ui.components.GroupDialogState
import com.example.contactexplorer.ui.components.Section
import com.example.contactexplorer.ui.components.SelectionDockItem
import com.example.contactexplorer.ui.components.ShareContactDialog
import com.example.contactexplorer.ui.components.SortMode
import com.example.contactexplorer.ui.components.TagPickerDialog
import com.example.contactexplorer.ui.components.TextEntryDialog
import com.example.contactexplorer.ui.components.UngroupedCard
import com.example.contactexplorer.ui.components.rememberDefaultDialerCoordinator
import kotlinx.coroutines.launch

private val NullableStringListSaver = listSaver<List<String>?, String>(
    save = { list -> list ?: listOf("__CE_NULL__") },
    restore = { list -> if (list.size == 1 && list[0] == "__CE_NULL__") null else list }
)

private enum class ContactsSubMode(val title: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    GROUPS("Groups"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactListScreen(
    vm: ExplorerViewModel,
    activeFeatureIds: Set<String>,
    registeredFeatures: List<FeatureDescriptor>,
    onNavigateToDetails: (String) -> Unit,
    onNavigateToExport: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToFeature: (String) -> Unit,
    onNavigateToRecordings: () -> Unit = {},
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToReminders: () -> Unit = {},
    onNavigateToBlockedNumbers: () -> Unit = {},
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { vm.refresh() }

    val uiState by vm.uiState.collectAsState()
    val selectedIds = uiState.selectedIds
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var section by rememberSaveable { mutableStateOf(Section.ALL) }
    var contactsSubMode by rememberSaveable { mutableStateOf(ContactsSubMode.ALL) }
    var groupFilter by rememberSaveable { mutableStateOf<Long?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    var grid by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf(SortMode.RELEVANCE) }
    var sortMenu by rememberSaveable { mutableStateOf(false) }
    var showOverflowMenu by rememberSaveable { mutableStateOf(false) }
    var showPrivacyCopyrightDialog by rememberSaveable { mutableStateOf(false) }
    var showSpeedDialSheet by rememberSaveable { mutableStateOf(false) }
    var targetDigitForAssign by rememberSaveable { mutableStateOf<Int?>(null) }
    var showEditVoicemailDialog by rememberSaveable { mutableStateOf(false) }

    // Dialog state
    var editContactId by rememberSaveable { mutableStateOf<String?>(null) }
    val editContact = editContactId?.let { id -> vm.contacts.find { it.id == id } }
    var showContactForm by rememberSaveable { mutableStateOf(false) }
    var newContactInitialPhone by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddToExistingDialog by rememberSaveable { mutableStateOf(false) }
    var numberForExistingContact by rememberSaveable { mutableStateOf<String?>(null) }
    var showGroupManager by rememberSaveable { mutableStateOf(false) }
    var showMergeGroupsDialog by rememberSaveable { mutableStateOf(false) }
    var showKeywordCategorizerDialog by rememberSaveable { mutableStateOf(false) }
    var groupDialog by rememberSaveable { mutableStateOf<GroupDialogState?>(null) }
    var assignContactIds by rememberSaveable(stateSaver = NullableStringListSaver) { mutableStateOf<List<String>?>(null) }
    var showTagPickerFor by rememberSaveable(stateSaver = NullableStringListSaver) { mutableStateOf<List<String>?>(null) }
    var shareContactIds by rememberSaveable(stateSaver = NullableStringListSaver) { mutableStateOf<List<String>?>(null) }
    var deleteIdsTarget by rememberSaveable(stateSaver = NullableStringListSaver) { mutableStateOf<List<String>?>(null) }

    // Calling permission launcher
    var pendingCallNumber by rememberSaveable { mutableStateOf<String?>(null) }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        vm.refresh()
        pendingCallNumber?.let { number ->
            vm.launchCall(number)
            pendingCallNumber = null
        }
    }

    val callLogPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        vm.refresh()
    }

    val dialerSetup = rememberDefaultDialerCoordinator()

    val requestCallNumber: (String) -> Unit = { rawNumber ->
        val clean = rawNumber.trim()
        if (clean.isNotBlank()) {
            if (vm.canCallPhone) {
                vm.launchCall(clean)
            } else {
                pendingCallNumber = clean
                callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
            }
        }
    }

    val requestCall: (Contact) -> Unit = { contact ->
        val number = contact.phone.ifBlank { contact.phones.firstOrNull()?.value.orEmpty() }
        requestCallNumber(number)
    }

    // Back handling
    BackHandler(selectedIds.isNotEmpty()) { vm.clearSelection() }
    BackHandler(selectedIds.isEmpty() && section == Section.ALL && contactsSubMode == ContactsSubMode.GROUPS && groupFilter != null) {
        groupFilter = null
    }
    BackHandler(selectedIds.isEmpty() && section == Section.ALL && contactsSubMode != ContactsSubMode.ALL) {
        contactsSubMode = ContactsSubMode.ALL
        groupFilter = null
    }
    BackHandler(selectedIds.isEmpty() && section != Section.ALL) {
        section = Section.ALL
        vm.setActiveFilter(FilterMode.ALL)
    }

    // Pre-index contacts, groups, memberships, and tags in O(N + M) for accurate counts & smooth UI
    val contactsById = remember(vm.contacts) { vm.contacts.associateBy { it.id } }
    val validContactIds = remember(contactsById) { contactsById.keys }
    val groupById = remember(vm.groups) { vm.groups.associateBy { it.id } }
    val tagById = remember(vm.tags) { vm.tags.associateBy { it.id } }
    val assignedContactIds = remember(vm.memberships) {
        vm.memberships.mapTo(HashSet()) { it.contactId }
    }
    val membersByGroupId = remember(vm.memberships, contactsById) {
        vm.memberships
            .groupBy { it.groupId }
            .mapValues { (_, links) ->
                links.mapNotNull { contactsById[it.contactId] }.distinctBy { it.id }
            }
    }
    val ungroupedContacts = remember(vm.contacts, assignedContactIds) {
        vm.contacts.filter { it.id !in assignedContactIds }
    }
    val groupCounts = remember(vm.groups, vm.memberships, validContactIds) {
        GroupStateLogic.computeGroupCounts(vm.groups, vm.memberships, validContactIds)
    }
    val displayedGroups = remember(vm.groups, search) {
        if (search.isBlank()) vm.groups
        else vm.groups.filter { it.name.contains(search, ignoreCase = true) }
    }

    // Filter contacts for the active Contacts sub-mode
    val sectionContacts = remember(section, contactsSubMode, groupFilter, vm.contacts, vm.favorites, ungroupedContacts, membersByGroupId) {
        when {
            section != Section.ALL -> vm.contacts
            contactsSubMode == ContactsSubMode.FAVORITES -> vm.contacts.filter { it.id in vm.favorites }
            contactsSubMode == ContactsSubMode.GROUPS -> when (groupFilter) {
                null -> emptyList()
                -1L -> ungroupedContacts
                -2L -> vm.contacts.filter { it.id in vm.favorites }
                else -> membersByGroupId[groupFilter].orEmpty()
            }
            else -> vm.contacts
        }
    }

    val groupNames = remember(vm.memberships, groupById) {
        vm.memberships.groupBy { it.contactId }.mapValues { (_, links) ->
            links.mapNotNull { link -> groupById[link.groupId]?.name }
        }
    }
    val tagNames = remember(vm.tagAssignments, tagById) {
        vm.tagAssignments.groupBy { it.contactId }.mapValues { (_, links) ->
            links.mapNotNull { link -> tagById[link.tagId]?.name }
        }
    }
    val recencyMap = remember(vm.recentIds) {
        vm.recentIds.mapIndexed { index, id -> id to (vm.recentIds.size - index) }.toMap()
    }

    val searchEngine = remember { KotlinSearchEngine() }
    val searchedContacts = remember(search, sectionContacts, groupNames, tagNames, vm.favorites, recencyMap) {
        searchEngine.search(
            SearchRequest(
                query = search,
                contacts = sectionContacts,
                groupNames = groupNames,
                tagNames = tagNames,
                favorites = vm.favorites,
                recency = recencyMap,
            )
        )
    }

    val contacts = remember(searchedContacts, sort, search) {
        when (sort) {
            SortMode.RELEVANCE -> if (search.isBlank()) searchedContacts.sortedBy { it.name.lowercase() } else searchedContacts
            SortMode.NAME_ASC -> searchedContacts.sortedBy { it.name.lowercase() }
            SortMode.NAME_DESC -> searchedContacts.sortedByDescending { it.name.lowercase() }
            SortMode.MODIFIED -> searchedContacts.sortedByDescending { it.lastModified }
            SortMode.MOST_CONTACTED -> searchedContacts.sortedByDescending { it.timesContacted }
            SortMode.LEAST_CONTACTED -> searchedContacts.sortedBy { it.timesContacted }
        }
    }

    val favoriteContacts = remember(vm.contacts, vm.favorites) {
        vm.contacts.filter { it.id in vm.favorites }.sortedBy { it.name.lowercase() }
    }

    val listState = rememberLazyListState()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (selectedIds.isNotEmpty()) {
                TopAppBar(
                    title = {
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { vm.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear selection")
                        }
                    },
                    actions = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                tonalElevation = 2.dp
                            ) {
                                TextButton(
                                    onClick = {
                                        if (selectedIds.size == contacts.size) vm.clearSelection()
                                        else vm.selectAll(contacts.map { it.id })
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (selectedIds.size == contacts.size) "Clear all" else "Select all",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                )
            } else {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    navigationIcon = {
                        if (section == Section.ALL && contactsSubMode == ContactsSubMode.GROUPS && groupFilter != null) {
                            IconButton(onClick = { groupFilter = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "All groups")
                            }
                        }
                    },
                    title = {
                        val currentTitle = when (section) {
                            Section.RECENT -> "Recents"
                            Section.KEYPAD -> "Keypad"
                            Section.TOOLS -> "Explorer Hub"
                            else -> when (contactsSubMode) {
                                ContactsSubMode.ALL -> "Contact Explorer"
                                ContactsSubMode.FAVORITES -> "Favorites"
                                ContactsSubMode.GROUPS -> groupFilter?.let { id ->
                                    when (id) {
                                        -1L -> "Ungrouped"
                                        -2L -> "Favorites"
                                        else -> vm.groups.find { it.id == id }?.name
                                    }
                                } ?: "Groups"
                            }
                        }
                        val subtitleText = when {
                            section == Section.ALL && contactsSubMode == ContactsSubMode.GROUPS && groupFilter == null -> "${displayedGroups.size} groups"
                            section == Section.ALL -> "${contacts.size} contacts"
                            section == Section.RECENT -> if (vm.hasCallLogPermission) "${vm.callLogs.size} calls" else "Call history"
                            section == Section.TOOLS -> "Privacy · Recordings · Intelligence"
                            else -> null
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = currentTitle,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (subtitleText != null) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        if (section == Section.ALL && vm.canWriteContacts) {
                            IconButton(
                                onClick = {
                                    editContactId = null
                                    newContactInitialPhone = null
                                    showContactForm = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "New contact",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (section == Section.ALL && (contactsSubMode != ContactsSubMode.GROUPS || groupFilter != null)) {
                            IconButton(onClick = { grid = !grid }) {
                                Icon(
                                    if (grid) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                    contentDescription = "Toggle grid or list"
                                )
                            }
                        }
                        if (section == Section.TOOLS) {
                            IconButton(onClick = onNavigateToSettings) {
                                Icon(Icons.Default.Settings, contentDescription = "Settings")
                            }
                        }
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Default.MoreVert, "More options")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Call Recordings") },
                                    leadingIcon = { Icon(Icons.Default.GraphicEq, null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onNavigateToRecordings()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Speed Dial Manager") },
                                    leadingIcon = { Icon(Icons.Default.Speed, null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showSpeedDialSheet = true
                                    }
                                )
                                if (section == Section.ALL) {
                                    DropdownMenuItem(
                                        text = { Text("Sort (${sort.title})") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            sortMenu = true
                                        }
                                    )
                                }
                                if (section == Section.ALL && contactsSubMode == ContactsSubMode.GROUPS) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    if (groupFilter != null && groupFilter !in setOf(-1L, -2L)) {
                                        val currentGroup = vm.groups.find { it.id == groupFilter }
                                        if (currentGroup != null) {
                                            DropdownMenuItem(
                                                text = { Text("Rename this group") },
                                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    groupDialog = GroupDialogState(currentGroup.id, currentGroup.name)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Delete this group") },
                                                leadingIcon = { Icon(Icons.Default.Delete, null) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    groupDialog = GroupDialogState(currentGroup.id, currentGroup.name, deleting = true)
                                                }
                                            )
                                        }
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Auto Group (AI)") },
                                        leadingIcon = { Icon(Icons.Default.AutoAwesome, null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showKeywordCategorizerDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Manage Groups") },
                                        leadingIcon = { Icon(Icons.Default.Folder, null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showGroupManager = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Merge Groups") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallMerge, null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showMergeGroupsDialog = true
                                        }
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                DropdownMenuItem(
                                    text = { Text("Theme & Settings") },
                                    leadingIcon = { Icon(Icons.Default.Settings, null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onNavigateToSettings()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Privacy & Copyright") },
                                    leadingIcon = { Icon(Icons.Default.Security, null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showPrivacyCopyrightDialog = true
                                    }
                                )
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (selectedIds.isNotEmpty()) {
                val singleContact = if (selectedIds.size == 1) vm.contacts.firstOrNull { it.id == selectedIds.first() } else null
                val hasPhone = singleContact?.phone?.isNotBlank() == true || singleContact?.phones?.any { it.value.isNotBlank() } == true

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (singleContact != null && hasPhone) {
                                val number = singleContact.phone.ifBlank { singleContact.phones.firstOrNull()?.value.orEmpty() }
                                SelectionDockItem(
                                    icon = Icons.Default.Message,
                                    label = "Message",
                                    onClick = { vm.launchSms(number) }
                                )
                                SelectionDockItem(
                                    icon = Icons.Default.Call,
                                    label = "Call",
                                    onClick = { requestCall(singleContact) }
                                )
                            } else {
                                SelectionDockItem(
                                    icon = Icons.Default.Folder,
                                    label = "Group",
                                    onClick = { assignContactIds = selectedIds.toList() }
                                )
                                SelectionDockItem(
                                    icon = Icons.Default.Label,
                                    label = "Tag",
                                    onClick = { showTagPickerFor = selectedIds.toList() }
                                )
                            }

                            SelectionDockItem(
                                icon = Icons.Default.Share,
                                label = "Share",
                                onClick = { shareContactIds = selectedIds.toList() }
                            )

                            if (vm.canWriteContacts) {
                                SelectionDockItem(
                                    icon = Icons.Default.Delete,
                                    label = "Delete",
                                    isDestructive = true,
                                    onClick = { deleteIdsTarget = selectedIds.toList() }
                                )
                            }
                        }
                    }
                }
            } else {
                Column {
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        val navItems = listOf(
                            Triple(Section.ALL, "Contacts", Icons.Default.Contacts),
                            Triple(Section.RECENT, "Recents", Icons.Default.Phone),
                            Triple(Section.KEYPAD, "Keypad", Icons.Default.Dialpad),
                            Triple(Section.TOOLS, "Hub", Icons.Default.Widgets),
                        )
                        navItems.forEach { (item, label, icon) ->
                            NavigationBarItem(
                                selected = section == item,
                                onClick = {
                                    section = item
                                    vm.clearSelection()
                                    vm.setActiveFilter(
                                        when (item) {
                                            Section.ALL -> when (contactsSubMode) {
                                                ContactsSubMode.FAVORITES -> FilterMode.FAVORITES
                                                ContactsSubMode.GROUPS -> FilterMode.GROUPS
                                                ContactsSubMode.ALL -> FilterMode.ALL
                                            }
                                            Section.RECENT -> FilterMode.RECENT
                                            Section.KEYPAD -> FilterMode.KEYPAD
                                            Section.TOOLS -> FilterMode.TOOLS
                                            else -> FilterMode.ALL
                                        }
                                    )
                                },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (vm.hasContactsPermission && selectedIds.isEmpty() && section == Section.ALL && vm.canWriteContacts) {
                FloatingActionButton(
                    onClick = {
                        editContactId = null
                        newContactInitialPhone = null
                        showContactForm = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Icon(Icons.Default.Create, contentDescription = "Create contact")
                }
            }
        }
    ) { padding ->
        when (section) {
            Section.KEYPAD -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    DialpadScreen(
                        contacts = vm.contacts,
                        speedDials = vm.speedDials,
                        isDefaultDialer = dialerSetup.isDefaultDialer,
                        onCallNumber = { number -> requestCallNumber(number) },
                        onCreateContact = { number ->
                            editContactId = null
                            newContactInitialPhone = number
                            showContactForm = true
                        },
                        onAddToExistingContact = { number ->
                            numberForExistingContact = number
                            showAddToExistingDialog = true
                        },
                        onOpenContactDetails = onNavigateToDetails,
                        onSendSms = { number -> vm.launchSms(number) },
                        onAssignSpeedDial = { digit, contactId, name, phone ->
                            vm.assignSpeedDial(digit, contactId, name, phone)
                        },
                        onRemoveSpeedDial = { digit ->
                            vm.removeSpeedDial(digit)
                        },
                        onSetCustomVoicemail = { number ->
                            vm.setCustomVoicemailNumber(number)
                        },
                        onClearAllSpeedDials = {
                            vm.clearAllSpeedDials()
                        },
                        onRequestDefaultDialer = {
                            dialerSetup.requestDefaultDialer()
                        },
                        onTestInCallScreen = {
                            CallStateManager.simulateTestCall("CTYV Tech Architect", "+91 98765 43210")
                            val intent = Intent(context, InCallActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                            context.startActivity(intent)
                        },
                        onOpenBlockedNumbers = onNavigateToBlockedNumbers,
                        onOpenRecordings = onNavigateToRecordings,
                        onOpenAnalytics = onNavigateToAnalytics,
                        onOpenReminders = onNavigateToReminders
                    )
                }
            }

            Section.RECENT -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    RecentCallsScreen(
                        callLogs = vm.callLogs,
                        hasPermission = vm.hasCallLogPermission,
                        onRequestPermission = {
                            callLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                        },
                        onCallNumber = { number -> requestCallNumber(number) },
                        onSendSms = { number -> vm.launchSms(number) },
                        onCreateContact = { number ->
                            editContactId = null
                            newContactInitialPhone = number
                            showContactForm = true
                        },
                        onAddToExistingContact = { number ->
                            numberForExistingContact = number
                            showAddToExistingDialog = true
                        },
                        onOpenContactDetails = onNavigateToDetails,
                        onDeleteCallLog = { callId -> vm.deleteCallLog(callId) },
                        onClearAllLogs = { vm.clearAllCallLogs() },
                        onOpenBlockedNumbers = onNavigateToBlockedNumbers,
                        onOpenRecordings = onNavigateToRecordings,
                        onOpenAnalytics = onNavigateToAnalytics,
                        onOpenReminders = onNavigateToReminders
                    )
                }
            }

            Section.TOOLS -> {
                ToolsHubScreen(
                    vm = vm,
                    onOpenRecordings = onNavigateToRecordings,
                    onOpenAnalytics = onNavigateToAnalytics,
                    onOpenReminders = onNavigateToReminders,
                    onOpenBlockedNumbers = onNavigateToBlockedNumbers,
                    onOpenExportVault = onNavigateToExport,
                    onOpenSettings = onNavigateToSettings,
                    onOpenFeature = onNavigateToFeature,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }

            else -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp)
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 10.dp),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = if (search.isNotBlank()) {
                            {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        placeholder = { Text("Search name, phone, email, notes…") },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        )
                    )

                    ContactsSegmentedBar(
                        selected = contactsSubMode,
                        allCount = vm.contacts.size,
                        favCount = favoriteContacts.size,
                        groupCount = vm.groups.size,
                        onSelect = { mode ->
                            contactsSubMode = mode
                            if (mode != ContactsSubMode.GROUPS) groupFilter = null
                            vm.setActiveFilter(
                                when (mode) {
                                    ContactsSubMode.ALL -> FilterMode.ALL
                                    ContactsSubMode.FAVORITES -> FilterMode.FAVORITES
                                    ContactsSubMode.GROUPS -> FilterMode.GROUPS
                                }
                            )
                        }
                    )

                    Spacer(Modifier.height(10.dp))

                    if (!vm.hasContactsPermission) {
                        EmptyState(
                            title = "Allow contact access",
                            message = "Contact Explorer uses your phone's address book. Changes and deletions are reflected on your device.",
                            action = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CONTACTS,
                                        Manifest.permission.WRITE_CONTACTS
                                    )
                                )
                            },
                            actionLabel = "Grant contact access",
                        )
                    } else {
                        if (!vm.canWriteContacts) {
                            Card(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Read-only access. Allow contact editing to create, change, or delete phone contacts.",
                                        Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    TextButton(onClick = {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.READ_CONTACTS,
                                                Manifest.permission.WRITE_CONTACTS
                                            )
                                        )
                                    }) { Text("Allow") }
                                }
                            }
                        }

                        if (contactsSubMode == ContactsSubMode.GROUPS && groupFilter == null) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { showKeywordCategorizerDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Auto Group", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        }
                                        OutlinedButton(
                                            onClick = { showMergeGroupsDialog = true },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.CallMerge, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Merge", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { groupDialog = GroupDialogState(null, "") },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("New", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }

                                item {
                                    FavoritesGroupCard(
                                        count = favoriteContacts.size,
                                        previewNames = favoriteContacts.take(3).map { it.name },
                                        onClick = { groupFilter = -2L }
                                    )
                                }

                                item {
                                    UngroupedCard(
                                        count = ungroupedContacts.size,
                                        onClick = { groupFilter = -1L }
                                    )
                                }

                                if (displayedGroups.isEmpty()) {
                                    item {
                                        EmptyState(
                                            title = if (search.isBlank()) "No custom groups yet" else "No matching groups",
                                            message = if (search.isBlank()) "Organize your contacts with Auto Group or create custom groups." else "Try searching with a different keyword.",
                                            action = { groupDialog = GroupDialogState(null, "") },
                                            actionLabel = "Create a group"
                                        )
                                    }
                                } else {
                                    items(displayedGroups, key = { it.id }) { group ->
                                        val members = membersByGroupId[group.id].orEmpty()
                                        GroupCard(
                                            group = group,
                                            count = members.size,
                                            previewNames = members.take(3).map { it.name },
                                            onClick = { groupFilter = group.id },
                                            onRename = { groupDialog = GroupDialogState(group.id, group.name) },
                                            onDelete = { groupDialog = GroupDialogState(group.id, group.name, deleting = true) }
                                        )
                                    }
                                }
                            }
                        } else {
                            when {
                                vm.loading && vm.contacts.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Loading contacts…")
                                }
                                contacts.isEmpty() -> EmptyState(
                                    title = when (contactsSubMode) {
                                        ContactsSubMode.ALL -> if (search.isBlank()) "No contacts yet" else "No matching contacts"
                                        ContactsSubMode.FAVORITES -> if (search.isBlank()) "No favorites yet" else "No matching favorites"
                                        ContactsSubMode.GROUPS -> when (groupFilter) {
                                            -2L -> if (search.isBlank()) "No favorites yet" else "No matching favorites"
                                            -1L -> if (search.isBlank()) "No ungrouped contacts" else "No matching ungrouped contacts"
                                            else -> if (vm.groups.isEmpty()) "Create your first group" else "No contacts in this group"
                                        }
                                    },
                                    message = when (contactsSubMode) {
                                        ContactsSubMode.ALL -> "Add a contact with the + button, or add people to your phone first."
                                        ContactsSubMode.FAVORITES -> "Mark contacts as favorites using the heart icon to keep them pinned."
                                        ContactsSubMode.GROUPS -> when (groupFilter) {
                                            -2L -> "Mark contacts as favorites using the heart icon to see them here."
                                            -1L -> "All your contacts belong to at least one group."
                                            else -> "Assign contacts to this group using the Move to group action."
                                        }
                                    }
                                )
                                grid -> LazyVerticalGrid(
                                    columns = GridCells.Adaptive(158.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(contacts, key = { it.id }) { contact ->
                                        ContactTile(
                                            contact = contact,
                                            selected = contact.id in selectedIds,
                                            favorite = contact.id in vm.favorites,
                                            onOpen = {
                                                if (selectedIds.isNotEmpty()) vm.toggleSelection(contact.id)
                                                else {
                                                    vm.markViewed(contact.id)
                                                    onNavigateToDetails(contact.id)
                                                }
                                            },
                                            onLongPress = { vm.toggleSelection(contact.id) },
                                            onFavorite = { vm.toggleFavorite(contact.id) },
                                            onCall = { requestCall(contact) }
                                        )
                                    }
                                }
                                else -> {
                                    val showVipCarousel = contactsSubMode == ContactsSubMode.ALL &&
                                        search.isBlank() &&
                                        favoriteContacts.isNotEmpty()
                                    val useAlphaSections = contactsSubMode != ContactsSubMode.GROUPS &&
                                        search.isBlank() &&
                                        (sort == SortMode.NAME_ASC || sort == SortMode.RELEVANCE) &&
                                        contacts.size > 8

                                    val groupedAlpha = remember(contacts, useAlphaSections) {
                                        if (!useAlphaSections) emptyList()
                                        else contacts.groupBy { c ->
                                            val ch = c.name.trim().firstOrNull()?.uppercaseChar()
                                            if (ch != null && ch in 'A'..'Z') ch.toString() else "#"
                                        }.entries.map { it.key to it.value }
                                    }

                                    val letterToLazyIndex = remember(groupedAlpha, showVipCarousel) {
                                        var cursor = if (showVipCarousel) 1 else 0
                                        buildMap<String, Int> {
                                            groupedAlpha.forEach { (letter, people) ->
                                                put(letter, cursor)
                                                cursor += 1 + people.size
                                            }
                                        }
                                    }

                                    var activeScrubLetter by remember { mutableStateOf<String?>(null) }

                                    Box(modifier = Modifier.fillMaxSize()) {
                                        LazyColumn(
                                            state = listState,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            contentPadding = PaddingValues(
                                                end = if (useAlphaSections) 24.dp else 0.dp,
                                                bottom = 84.dp
                                            ),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            if (showVipCarousel) {
                                                item(key = "vip_strip") {
                                                    QuickFavoritesStrip(
                                                        favorites = favoriteContacts,
                                                        onOpen = { c ->
                                                            vm.markViewed(c.id)
                                                            onNavigateToDetails(c.id)
                                                        },
                                                        onCall = requestCall
                                                    )
                                                }
                                            }

                                            if (useAlphaSections) {
                                                groupedAlpha.forEach { (letter, people) ->
                                                    item(key = "hdr:$letter") {
                                                        AlphaSectionHeader(letter)
                                                    }
                                                    items(people, key = { it.id }) { contact ->
                                                        ContactRow(
                                                            contact = contact,
                                                            selected = contact.id in selectedIds,
                                                            favorite = contact.id in vm.favorites,
                                                            onOpen = {
                                                                if (selectedIds.isNotEmpty()) vm.toggleSelection(contact.id)
                                                                else {
                                                                    vm.markViewed(contact.id)
                                                                    onNavigateToDetails(contact.id)
                                                                }
                                                            },
                                                            onLongPress = { vm.toggleSelection(contact.id) },
                                                            onFavorite = { vm.toggleFavorite(contact.id) },
                                                            onCall = { requestCall(contact) }
                                                        )
                                                    }
                                                }
                                            } else {
                                                items(contacts, key = { it.id }) { contact ->
                                                    ContactRow(
                                                        contact = contact,
                                                        selected = contact.id in selectedIds,
                                                        favorite = contact.id in vm.favorites,
                                                        onOpen = {
                                                            if (selectedIds.isNotEmpty()) vm.toggleSelection(contact.id)
                                                            else {
                                                                vm.markViewed(contact.id)
                                                                onNavigateToDetails(contact.id)
                                                            }
                                                        },
                                                        onLongPress = { vm.toggleSelection(contact.id) },
                                                        onFavorite = { vm.toggleFavorite(contact.id) },
                                                        onCall = { requestCall(contact) }
                                                    )
                                                }
                                            }
                                        }

                                        if (useAlphaSections && groupedAlpha.size > 1) {
                                            val letters = remember(groupedAlpha) { groupedAlpha.map { it.first } }
                                            AlphaFastScroller(
                                                letters = letters,
                                                activeLetter = activeScrubLetter,
                                                onSelectLetter = { letter ->
                                                    activeScrubLetter = letter
                                                    letterToLazyIndex[letter]?.let { idx ->
                                                        coroutineScope.launch { listState.scrollToItem(idx) }
                                                    }
                                                },
                                                onScrubEnd = { activeScrubLetter = null },
                                                modifier = Modifier.align(Alignment.CenterEnd)
                                            )
                                        }

                                        activeScrubLetter?.let { badge ->
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(72.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                shadowElevation = 8.dp
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = badge,
                                                        style = MaterialTheme.typography.headlineLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimary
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
        }
    }

    // Modal dialogs
    if (showContactForm) {
        ContactFormDialog(
            contact = editContact,
            initialPhoneNumber = newContactInitialPhone,
            onDismiss = {
                showContactForm = false
                editContactId = null
                newContactInitialPhone = null
            },
            onSave = { draft ->
                vm.save(editContactId, draft)
                showContactForm = false
                editContactId = null
                newContactInitialPhone = null
            }
        )
    }

    if (showAddToExistingDialog && numberForExistingContact != null) {
        AddToExistingContactDialog(
            phoneNumber = numberForExistingContact!!,
            contacts = vm.contacts,
            onDismiss = {
                showAddToExistingDialog = false
                numberForExistingContact = null
            },
            onContactSelected = { targetContact ->
                vm.appendPhoneToContact(targetContact, numberForExistingContact!!)
                showAddToExistingDialog = false
                numberForExistingContact = null
            }
        )
    }

    if (showGroupManager) {
        GroupManagerDialog(
            groups = vm.groups,
            groupCounts = groupCounts,
            onDismiss = { showGroupManager = false },
            onCreate = { groupDialog = GroupDialogState(null, "") },
            onRename = { group -> groupDialog = GroupDialogState(group.id, group.name) },
            onDelete = { group -> groupDialog = GroupDialogState(group.id, group.name, deleting = true) },
            onMergeGroups = { showGroupManager = false; showMergeGroupsDialog = true },
            onKeywordCategorizer = { showGroupManager = false; showKeywordCategorizerDialog = true },
        )
    }

    if (showMergeGroupsDialog) {
        MergeGroupsDialog(
            groups = vm.groups,
            groupCounts = groupCounts,
            onDismiss = { showMergeGroupsDialog = false },
            onMerge = { targetId, sourceIds ->
                vm.mergeGroups(targetId, sourceIds)
                showMergeGroupsDialog = false
            }
        )
    }

    if (showKeywordCategorizerDialog) {
        KeywordCategorizerDialog(
            contacts = vm.contacts,
            groups = vm.groups,
            memberships = vm.memberships,
            onDismiss = { showKeywordCategorizerDialog = false },
            onAssign = { groupName, contactIds ->
                vm.createGroupAndAssign(groupName, contactIds)
            }
        )
    }

    groupDialog?.let { dialog ->
        if (dialog.deleting) {
            ConfirmDialog(
                title = "Delete ${dialog.name}?",
                message = "Contacts will stay in your address book and become ungrouped.",
                onDismiss = { groupDialog = null },
                onConfirm = {
                    dialog.id?.let { vm.deleteGroup(it) }
                    groupDialog = null
                }
            )
        } else {
            TextEntryDialog(
                title = if (dialog.id == null) "Create group" else "Rename group",
                initial = dialog.name,
                onDismiss = { groupDialog = null },
                onSave = { name ->
                    if (dialog.id == null) vm.createGroup(name)
                    else vm.renameGroup(dialog.id, name)
                    groupDialog = null
                }
            )
        }
    }

    assignContactIds?.let { ids ->
        val groupIds = ids.map { id -> vm.memberships.firstOrNull { it.contactId == id }?.groupId }.distinct()
        GroupPickerDialog(
            title = "Move ${ids.size} contact${if (ids.size == 1) "" else "s"}",
            groups = vm.groups,
            selectedGroupId = groupIds.singleOrNull(),
            mixedSelection = groupIds.size > 1,
            onDismiss = { assignContactIds = null },
            onSelect = { groupId ->
                vm.moveToGroup(ids, groupId)
                vm.clearSelection()
                assignContactIds = null
            }
        )
    }

    showTagPickerFor?.let { ids ->
        TagPickerDialog(
            tags = vm.tags,
            onDismiss = { showTagPickerFor = null },
            onSelect = { tagId ->
                vm.addTagToContacts(ids, tagId)
                showTagPickerFor = null
            }
        )
    }

    shareContactIds?.let { ids ->
        ShareContactDialog(
            contacts = vm.contacts.filter { it.id in ids },
            onDismiss = { shareContactIds = null },
            onShare = { fields ->
                val contactsToShare = vm.contacts.filter { it.id in ids }
                val text = contactsToShare.joinToString("\n\n") { contact ->
                    buildList {
                        add(contact.name)
                        if ("phone" in fields) {
                            if (contact.phone.isNotBlank()) add("Phone: ${contact.phone}")
                            contact.phones.forEach { add("Phone (${it.label}): ${it.value}") }
                        }
                        if ("email" in fields) {
                            if (contact.email.isNotBlank()) add("Email: ${contact.email}")
                            contact.emails.forEach { add("Email (${it.label}): ${it.value}") }
                        }
                        if ("company" in fields && contact.company.isNotBlank()) add("Company: ${contact.company}")
                        if ("address" in fields && contact.address.isNotBlank()) add("Address: ${contact.address}")
                        if ("notes" in fields && contact.note.isNotBlank()) add("Notes: ${contact.note}")
                    }.joinToString("\n")
                }
                val title = if (contactsToShare.size == 1) contactsToShare.first().name else "${contactsToShare.size} Contacts"
                vm.shareText(title, text)
                shareContactIds = null
            }
        )
    }

    deleteIdsTarget?.let { ids ->
        ConfirmDialog(
            title = "Move ${ids.size} contacts to Recycle Bin?",
            message = "These contacts will be removed from the phone address book. You can restore them from Contact Explorer for 30 days.",
            onDismiss = { deleteIdsTarget = null },
            onConfirm = {
                vm.deleteContacts(ids)
                vm.clearSelection()
                deleteIdsTarget = null
            }
        )
    }

    if (sortMenu) {
        AlertDialog(
            onDismissRequest = { sortMenu = false },
            title = { Text("Sort contacts by") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SortMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    sort = mode
                                    sortMenu = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = sort == mode,
                                onClick = {
                                    sort = mode
                                    sortMenu = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(mode.title, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sortMenu = false }) { Text("Done") }
            }
        )
    }

    if (showSpeedDialSheet) {
        SpeedDialManagerSheet(
            speedDials = vm.speedDials,
            onDismiss = { showSpeedDialSheet = false },
            onCallNumber = { num ->
                showSpeedDialSheet = false
                requestCallNumber(num)
            },
            onAssignSlot = { digit ->
                targetDigitForAssign = digit
            },
            onRemoveSlot = { digit ->
                vm.removeSpeedDial(digit)
            },
            onEditVoicemail = {
                showEditVoicemailDialog = true
            },
            onClearAll = {
                vm.clearAllSpeedDials()
            },
            onTestInCallScreen = {
                showSpeedDialSheet = false
                CallStateManager.simulateTestCall("CTYV Tech Architect", "+91 98765 43210")
                val intent = Intent(context, InCallActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                context.startActivity(intent)
            }
        )
    }

    if (targetDigitForAssign != null) {
        SpeedDialContactPickerSheet(
            targetDigit = targetDigitForAssign!!,
            contacts = vm.contacts,
            onDismiss = { targetDigitForAssign = null },
            onSelectContact = { contact, phone ->
                vm.assignSpeedDial(targetDigitForAssign!!, contact.id, contact.name, phone)
                android.widget.Toast.makeText(context, "Assigned ${contact.name} to Speed Dial $targetDigitForAssign", android.widget.Toast.LENGTH_SHORT).show()
                targetDigitForAssign = null
            }
        )
    }

    if (showEditVoicemailDialog) {
        EditVoicemailDialog(
            currentNumber = vm.speedDials[1]?.phoneNumber ?: "",
            onDismiss = { showEditVoicemailDialog = false },
            onSaveNumber = { newNum ->
                vm.setCustomVoicemailNumber(newNum)
                showEditVoicemailDialog = false
            }
        )
    }

    if (showPrivacyCopyrightDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyCopyrightDialog = false },
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = "Security & Copyright Shield",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Text(
                        text = "Privacy & Copyright",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(6.dp)
                            ) {}
                            Text(
                                text = "A CTYV PRODUCT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AboutInfoRow(label = "Product", value = "Contact Explorer Enterprise")
                            AboutInfoRow(label = "Official Mark", value = "A CTYV Product")
                            AboutInfoRow(label = "Copyright Holder", value = "CTYV (Priyanshu Sharma)")
                            AboutInfoRow(label = "Architecture", value = "100% On-Device Zero-Trust")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "This application is officially \"A CTYV PRODUCT\". All intellectual property, trademarks, and copyright rights are held exclusively by CTYV.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Text(
                        text = "• 100% On-Device Isolation: Zero internet permissions requested or used.\n" +
                               "• Zero Analytics, Advertising, Tracking, or Data Harvesting.\n" +
                               "• Encrypted local Room SQLite storage on your physical hardware.\n" +
                               "• Open Source under the MIT License with mandatory CTYV attribution.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyCopyrightDialog = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Dismiss")
                }
            }
        )
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ContactsSegmentedBar(
    selected: ContactsSubMode,
    allCount: Int,
    favCount: Int,
    groupCount: Int,
    onSelect: (ContactsSubMode) -> Unit,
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
            ContactsSubMode.entries.forEach { mode ->
                val count = when (mode) {
                    ContactsSubMode.ALL -> allCount
                    ContactsSubMode.FAVORITES -> favCount
                    ContactsSubMode.GROUPS -> groupCount
                }
                val isSelected = selected == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(mode) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${mode.title} ($count)",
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickFavoritesStrip(
    favorites: List<Contact>,
    onOpen: (Contact) -> Unit,
    onCall: (Contact) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "PINNED FAVORITES · HOLD TO CALL",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(favorites, key = { "vip:${it.id}" }) { contact ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = { onOpen(contact) },
                            onLongClick = { onCall(contact) }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    Box {
                        Avatar(contact.name, size = 54.dp)
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(18.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = contact.name.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
    }
}

@Composable
private fun AlphaSectionHeader(letter: String) {
    Text(
        text = letter,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun AlphaFastScroller(
    letters: List<String>,
    activeLetter: String?,
    onSelectLetter: (String) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var heightPx by remember { mutableIntStateOf(1) }
    val resolveIndex: (Float) -> Int = { y ->
        if (letters.isEmpty() || heightPx <= 0) 0
        else ((y / heightPx.toFloat()) * letters.size).toInt().coerceIn(0, letters.lastIndex)
    }

    Surface(
        modifier = modifier
            .padding(end = 2.dp)
            .width(22.dp)
            .onSizeChanged { heightPx = it.height }
            .pointerInput(letters) {
                detectTapGestures(
                    onPress = { offset ->
                        if (letters.isNotEmpty()) {
                            onSelectLetter(letters[resolveIndex(offset.y)])
                            tryAwaitRelease()
                            onScrubEnd()
                        }
                    }
                )
            }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        if (letters.isNotEmpty()) onSelectLetter(letters[resolveIndex(offset.y)])
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        if (letters.isNotEmpty()) onSelectLetter(letters[resolveIndex(change.position.y)])
                    },
                    onDragEnd = onScrubEnd,
                    onDragCancel = onScrubEnd,
                )
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            letters.forEach { ch ->
                val active = ch == activeLetter
                Text(
                    text = ch,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (active) {
                        Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                            .padding(horizontal = 4.dp)
                    } else Modifier
                )
            }
        }
    }
}
