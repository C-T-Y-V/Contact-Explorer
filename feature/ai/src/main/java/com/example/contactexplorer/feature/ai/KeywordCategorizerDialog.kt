package com.example.contactexplorer.feature.ai

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.data.ContactGroup
import com.example.contactexplorer.data.ContactGroupMembership
import com.example.contactexplorer.data.KeywordCluster
import com.example.contactexplorer.data.OfflineIntelligence
import com.example.contactexplorer.feature.ai.domain.CategorizeKeywordsUseCase
import com.example.contactexplorer.feature.ai.domain.KeywordCategorizerBoard
import com.example.contactexplorer.feature.ai.domain.KeywordGroupStatus
import com.example.contactexplorer.feature.ai.domain.KeywordSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Presentation container for Auto-Detect and Custom Keyword contact grouping.
 * Delegates partitioning/sorting to [CategorizeKeywordsUseCase] so created groups move cleanly to bottom.
 */
@Composable
fun KeywordCategorizerDialog(
    contacts: List<Contact>,
    groups: List<ContactGroup>,
    onDismiss: () -> Unit,
    onAssign: (String, List<String>) -> Unit,
    memberships: List<ContactGroupMembership> = emptyList(),
) {
    val categorizerUseCase = remember { CategorizeKeywordsUseCase() }
    val editedNamesByKeyword = remember { mutableStateMapOf<String, String>() }
    var sessionGroupedKeys by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var feedbackBanner by rememberSaveable { mutableStateOf<String?>(null) }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // Precompute expensive keyword regex clustering off the main thread once per contacts snapshot.
    val precomputedClusters by produceState<List<KeywordCluster>?>(
        initialValue = null,
        key1 = contacts
    ) {
        value = withContext(Dispatchers.Default) {
            OfflineIntelligence.detectKeywordClusters(contacts)
        }
    }

    val editedNamesSnapshot = editedNamesByKeyword.toMap()
    val board = remember(
        precomputedClusters,
        groups,
        memberships,
        editedNamesSnapshot,
        sessionGroupedKeys
    ) {
        val readyClusters = precomputedClusters
        if (readyClusters == null) {
            KeywordCategorizerBoard(emptyList(), emptyList())
        } else {
            categorizerUseCase(
                contacts = contacts,
                groups = groups,
                memberships = memberships,
                editedNamesByKeyword = editedNamesSnapshot,
                sessionGroupedKeys = sessionGroupedKeys.toSet(),
                precomputedClusters = readyClusters,
            )
        }
    }

    // Custom keyword state (runs off main thread to prevent typing jank)
    var customKeyword by rememberSaveable { mutableStateOf("") }
    var customGroupName by rememberSaveable { mutableStateOf("") }
    val customMatches by produceState<List<Contact>>(
        initialValue = emptyList(),
        key1 = customKeyword,
        key2 = contacts
    ) {
        value = if (customKeyword.isBlank()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                OfflineIntelligence.findContactsByKeyword(contacts, customKeyword)
            }
        }
    }
    val selectedCustomContactIds = remember(customMatches) {
        mutableStateListOf<String>().apply { addAll(customMatches.map { it.id }) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Keyword Categorizer", fontWeight = FontWeight.Bold)
                    if (board.totalCount > 0 && selectedTab == 0) {
                        Text(
                            "${board.actionable.size} pending · ${board.alreadyGrouped.size} grouped",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Auto Detect", maxLines = 1) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Custom Keyword", maxLines = 1) }
                    )
                }

                feedbackBanner?.let { banner ->
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (selectedTab == 0) {
                    if (precomputedClusters == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                Text(
                                    "Scanning contacts…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        AutoDetectCategorizerTab(
                            board = board,
                            editedNamesByKeyword = editedNamesByKeyword,
                            onGroupSuggestion = { suggestion, resolvedName, ids ->
                                // Move card optimistically in 0ms while Room commits batch insert on IO.
                                sessionGroupedKeys = (sessionGroupedKeys + listOf(
                                    suggestion.cluster.keyword,
                                    resolvedName.trim().lowercase()
                                )).distinct()
                                feedbackBanner = "Grouped ${ids.size} contacts into '$resolvedName' — moved below"
                                onAssign(resolvedName, ids)
                            }
                        )
                    }
                } else {
                    CustomKeywordCategorizerTab(
                        customKeyword = customKeyword,
                        onKeywordChange = { next ->
                            customKeyword = next
                            if (customGroupName.isBlank() && next.isNotBlank()) {
                                customGroupName = next.trim().replaceFirstChar { ch ->
                                    if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                                }
                            }
                        },
                        customGroupName = customGroupName,
                        onGroupNameChange = { customGroupName = it },
                        groups = groups,
                        customMatches = customMatches,
                        selectedCustomContactIds = selectedCustomContactIds,
                    )
                }
            }
        },
        confirmButton = {
            if (selectedTab == 1) {
                Button(
                    enabled = customGroupName.isNotBlank() && selectedCustomContactIds.isNotEmpty(),
                    onClick = {
                        val name = customGroupName.trim()
                        val ids = selectedCustomContactIds.toList()
                        onAssign(name, ids)
                        sessionGroupedKeys = (sessionGroupedKeys + name.lowercase()).distinct()
                        feedbackBanner = "Grouped ${ids.size} contacts into '$name'"
                        onDismiss()
                    }
                ) {
                    Text("Group (${selectedCustomContactIds.size})")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Done", fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun AutoDetectCategorizerTab(
    board: KeywordCategorizerBoard,
    editedNamesByKeyword: MutableMap<String, String>,
    onGroupSuggestion: (KeywordSuggestion, String, List<String>) -> Unit,
) {
    if (board.isEmpty) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "No keyword clusters detected yet.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Contacts with shared words (e.g. 'advocate', 'doctor', 'gym') appear here automatically. Use Custom Keyword for any word.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val scrollStepPx = remember(density) { with(density) { 210.dp.toPx() } }

    val totalItems by remember(board) {
        derivedStateOf {
            board.actionable.size +
                (if (board.alreadyGrouped.isNotEmpty()) 1 + board.alreadyGrouped.size else 0)
        }
    }

    // Continuous sub-item scroll fraction (eliminates thumb jumping across tall cards).
    val rawScrollFraction by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty() || info.totalItemsCount <= 1) {
                0f
            } else {
                val avgItemSize = visible.sumOf { it.size }.toFloat() / visible.size.coerceAtLeast(1)
                val estimatedTotal = avgItemSize * info.totalItemsCount
                val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat().coerceAtLeast(1f)
                val maxScroll = (estimatedTotal - viewport).coerceAtLeast(1f)
                val currentScroll = listState.firstVisibleItemIndex * avgItemSize + listState.firstVisibleItemScrollOffset
                (currentScroll / maxScroll).coerceIn(0f, 1f)
            }
        }
    }
    val scrollFraction by animateFloatAsState(
        targetValue = rawScrollFraction,
        animationSpec = tween(durationMillis = 90),
        label = "dialog_rail_thumb"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(360.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            if (board.actionable.isEmpty()) {
                item(key = "all_grouped_banner") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "All detected keyword suggestions are already grouped below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                items(
                    items = board.actionable,
                    key = { "pending:${it.cluster.keyword}:${it.targetGroupName}" }
                ) { suggestion ->
                    val nameValue = editedNamesByKeyword[suggestion.cluster.keyword]
                        ?: suggestion.targetGroupName
                    KeywordSuggestionCard(
                        suggestion = suggestion,
                        groupNameValue = nameValue,
                        onGroupNameChange = { editedNamesByKeyword[suggestion.cluster.keyword] = it },
                        onGroupClick = {
                            val resolved = nameValue.trim().ifBlank { suggestion.targetGroupName }
                            val ids = suggestion.pendingContacts
                                .ifEmpty { suggestion.cluster.contacts }
                                .map { it.id }
                            onGroupSuggestion(suggestion, resolved, ids)
                        }
                    )
                }
            }

            if (board.alreadyGrouped.isNotEmpty()) {
                item(key = "hdr_already_grouped") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            text = "ALREADY GROUPED (${board.alreadyGrouped.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(
                    items = board.alreadyGrouped,
                    key = { "grouped:${it.cluster.keyword}:${it.targetGroupName}" }
                ) { suggestion ->
                    val nameValue = editedNamesByKeyword[suggestion.cluster.keyword]
                        ?: suggestion.targetGroupName
                    KeywordSuggestionCard(
                        suggestion = suggestion,
                        groupNameValue = nameValue,
                        onGroupNameChange = { editedNamesByKeyword[suggestion.cluster.keyword] = it },
                        onGroupClick = {
                            val resolved = nameValue.trim().ifBlank { suggestion.targetGroupName }
                            onGroupSuggestion(suggestion, resolved, suggestion.cluster.contacts.map { it.id })
                        }
                    )
                }
            }
        }

        DialogSideScrollRail(
            scrollFraction = scrollFraction,
            canScrollBackward = listState.canScrollBackward,
            canScrollForward = listState.canScrollForward,
            onScrollUp = {
                scope.launch {
                    listState.animateScrollBy(-scrollStepPx, animationSpec = tween(durationMillis = 220))
                }
            },
            onScrollDown = {
                scope.launch {
                    listState.animateScrollBy(scrollStepPx, animationSpec = tween(durationMillis = 220))
                }
            },
            onScrubFraction = { fraction ->
                scope.launch {
                    val info = listState.layoutInfo
                    val visible = info.visibleItemsInfo
                    val count = info.totalItemsCount.coerceAtLeast(totalItems)
                    if (visible.isNotEmpty() && count > 1) {
                        val avgItemSize = (visible.sumOf { it.size }.toFloat() / visible.size).coerceAtLeast(1f)
                        val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat().coerceAtLeast(1f)
                        val maxScroll = (avgItemSize * count - viewport).coerceAtLeast(0f)
                        val targetPx = (fraction * maxScroll).coerceIn(0f, maxScroll)
                        val targetIndex = (targetPx / avgItemSize).toInt().coerceIn(0, count - 1)
                        val targetOffset = (targetPx - targetIndex * avgItemSize).roundToInt().coerceAtLeast(0)
                        listState.scrollToItem(targetIndex, targetOffset)
                    }
                }
            }
        )
    }
}

@Composable
private fun KeywordSuggestionCard(
    suggestion: KeywordSuggestion,
    groupNameValue: String,
    onGroupNameChange: (String) -> Unit,
    onGroupClick: () -> Unit,
) {
    val isGrouped = suggestion.status == KeywordGroupStatus.GROUPED
    val isPartial = suggestion.status == KeywordGroupStatus.PARTIAL

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isGrouped) {
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isGrouped) {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        )
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isGrouped) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Grouped",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = suggestion.targetGroupName,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isGrouped) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = if (isGrouped) "grouped · ${suggestion.cluster.keyword}" else "keyword: ${suggestion.cluster.keyword}",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            val previewContacts = if (isPartial) suggestion.pendingContacts else suggestion.cluster.contacts
            val summaryPrefix = when {
                isPartial -> "${suggestion.pendingContacts.size} new to add (${suggestion.alreadyGroupedCount} already in group): "
                isGrouped -> "${suggestion.totalMatchCount} contacts in group: "
                else -> "${suggestion.totalMatchCount} contacts found: "
            }
            Text(
                text = summaryPrefix +
                    previewContacts.take(4).joinToString(", ") { it.name } +
                    if (previewContacts.size > 4) "…" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!isGrouped) {
                OutlinedTextField(
                    value = groupNameValue,
                    onValueChange = onGroupNameChange,
                    label = { Text("Group Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = onGroupClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isPartial) "Add ${suggestion.pendingContacts.size} New Contacts"
                        else "Group ${suggestion.totalMatchCount} Contacts"
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onGroupClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sync / Re-apply (${suggestion.totalMatchCount})")
                }
            }
        }
    }
}

@Composable
private fun CustomKeywordCategorizerTab(
    customKeyword: String,
    onKeywordChange: (String) -> Unit,
    customGroupName: String,
    onGroupNameChange: (String) -> Unit,
    groups: List<ContactGroup>,
    customMatches: List<Contact>,
    selectedCustomContactIds: MutableList<String>,
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val scrollStepPx = remember(density) { with(density) { 210.dp.toPx() } }
    val rawScrollFraction by remember {
        derivedStateOf {
            if (scrollState.maxValue <= 0) 0f
            else (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
        }
    }
    val scrollFraction by animateFloatAsState(
        targetValue = rawScrollFraction,
        animationSpec = tween(durationMillis = 90),
        label = "custom_rail_thumb"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(360.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Enter a keyword (e.g. 'class', 'adv', 'clinic') to find matching contacts and assign them to a group.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = customKeyword,
                onValueChange = onKeywordChange,
                label = { Text("Search Keyword") },
                placeholder = { Text("e.g. class, adv, hospital…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = customGroupName,
                onValueChange = onGroupNameChange,
                label = { Text("Target Group Name") },
                placeholder = { Text("Group name to create or update") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (groups.isNotEmpty()) {
                Text(
                    "Or pick existing group:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(groups, key = { it.id }) { g ->
                        val isSelected = customGroupName.equals(g.name, ignoreCase = true)
                        if (isSelected) {
                            Button(
                                onClick = { onGroupNameChange(g.name) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text(g.name) }
                        } else {
                            OutlinedButton(
                                onClick = { onGroupNameChange(g.name) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text(g.name) }
                        }
                    }
                }
            }

            if (customKeyword.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${customMatches.size} match(es)",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    if (customMatches.isNotEmpty()) {
                        TextButton(onClick = {
                            if (selectedCustomContactIds.size == customMatches.size) {
                                selectedCustomContactIds.clear()
                            } else {
                                selectedCustomContactIds.clear()
                                selectedCustomContactIds.addAll(customMatches.map { it.id })
                            }
                        }) {
                            Text(if (selectedCustomContactIds.size == customMatches.size) "Deselect all" else "Select all")
                        }
                    }
                }

                customMatches.forEach { contact ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = contact.id in selectedCustomContactIds,
                            onCheckedChange = { checked ->
                                if (checked) selectedCustomContactIds.add(contact.id)
                                else selectedCustomContactIds.remove(contact.id)
                            }
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                contact.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            val sub = contact.phone.ifBlank { contact.company.ifBlank { contact.note } }
                            if (sub.isNotBlank()) {
                                Text(
                                    sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (customMatches.isEmpty()) {
                    Text(
                        "No contacts matching '$customKeyword'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        DialogSideScrollRail(
            scrollFraction = scrollFraction,
            canScrollBackward = scrollState.canScrollBackward,
            canScrollForward = scrollState.canScrollForward,
            onScrollUp = {
                scope.launch {
                    scrollState.animateScrollBy(-scrollStepPx, animationSpec = tween(durationMillis = 220))
                }
            },
            onScrollDown = {
                scope.launch {
                    scrollState.animateScrollBy(scrollStepPx, animationSpec = tween(durationMillis = 220))
                }
            },
            onScrubFraction = { fraction ->
                scope.launch { scrollState.scrollTo((fraction * scrollState.maxValue).roundToInt()) }
            }
        )
    }
}

/**
 * Shared right-side scroll rail with quick Up/Down step buttons and interactive proportional thumb.
 */
@Composable
private fun DialogSideScrollRail(
    scrollFraction: Float,
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
    onScrollUp: () -> Unit,
    onScrollDown: () -> Unit,
    onScrubFraction: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .width(30.dp)
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.size(28.dp),
            shape = CircleShape,
            color = if (canScrollBackward) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        ) {
            IconButton(
                onClick = onScrollUp,
                enabled = canScrollBackward,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    contentDescription = "Scroll up",
                    modifier = Modifier.size(18.dp),
                    tint = if (canScrollBackward) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                )
            }
        }

        var trackHeightPx by remember { mutableIntStateOf(1) }
        val thumbHeight = 36.dp
        val thumbHeightPx = with(LocalDensity.current) { thumbHeight.toPx() }
        val latestOnScrub by rememberUpdatedState(onScrubFraction)

        Box(
            modifier = Modifier
                .weight(1f)
                .width(18.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                .onSizeChanged { trackHeightPx = it.height }
                .pointerInput(thumbHeightPx) {
                    detectTapGestures { offset ->
                        val usable = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                        val fraction = ((offset.y - thumbHeightPx / 2f) / usable).coerceIn(0f, 1f)
                        latestOnScrub(fraction)
                    }
                }
                .pointerInput(thumbHeightPx) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val usable = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                        val fraction = ((change.position.y - thumbHeightPx / 2f) / usable).coerceIn(0f, 1f)
                        latestOnScrub(fraction)
                    }
                },
            contentAlignment = Alignment.TopCenter
        ) {
            val usablePx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
            val offsetY = (scrollFraction * usablePx).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, offsetY) }
                    .width(8.dp)
                    .height(thumbHeight)
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }

        Surface(
            modifier = Modifier.size(28.dp),
            shape = CircleShape,
            color = if (canScrollForward) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        ) {
            IconButton(
                onClick = onScrollDown,
                enabled = canScrollForward,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Scroll down",
                    modifier = Modifier.size(18.dp),
                    tint = if (canScrollForward) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                )
            }
        }
    }
}
