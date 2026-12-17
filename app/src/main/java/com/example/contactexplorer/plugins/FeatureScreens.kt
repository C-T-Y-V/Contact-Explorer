package com.example.contactexplorer.plugins

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Difference
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.contactexplorer.ExplorerViewModel
import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.data.ContactTag
import com.example.contactexplorer.data.OfflineIntelligence
import com.example.contactexplorer.data.SmartGroupRule
import com.example.contactexplorer.feature.appearance.avatarColorsFor
import com.example.contactexplorer.feature.appearance.explorerColors
import java.text.DateFormat
import java.util.Date
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class BuiltInFeatureScreens(
    private val vm: ExplorerViewModel,
    private val onAddTagToContacts: (List<String>) -> Unit,
    private val onAssignTag: (List<String>, Long) -> Unit,
    private val onImportCsv: () -> Unit,
    private val onImportVcf: () -> Unit,
    private val onExportCsv: (List<String>?) -> Unit,
    private val onExportVcf: (List<String>?) -> Unit,
    private val onDeleteContacts: (List<String>) -> Unit,
    private val onShareContacts: (List<String>) -> Unit,
    private val onOpenExportDialog: ((List<String>?) -> Unit)? = null,
    private val onOpenKeepDataDialog: (() -> Unit)? = null,
    private val onOpenContactDetails: (String) -> Unit = {},
) : ExplorerPlugin {
    override val id = "v2-v3-screens"
    override val features = listOf(
        FeatureDescriptor("tags", "Tags", "Create tags and organize contacts with labels.", FeatureCategory.ORGANIZATION),
        FeatureDescriptor("recycle-bin", "Recycle Bin", "Restore deleted contacts or remove their saved copies.", FeatureCategory.DATA),
        FeatureDescriptor("duplicates", "Duplicates", "Review contacts with matching names, phone numbers, or email.", FeatureCategory.INSIGHTS),
        FeatureDescriptor("timeline", "Timeline", "Review recent contact activity stored on this device.", FeatureCategory.INSIGHTS),
        FeatureDescriptor("smart-groups", "Smart Groups", "Save local rules that automatically group matching contacts.", FeatureCategory.ORGANIZATION),
        FeatureDescriptor("graph", "Connection Map", "See contacts linked by company, group, tag, or work email domain.", FeatureCategory.GRAPH),
        FeatureDescriptor("transfer", "Import / Export", "Import and export contacts as CSV or vCard.", FeatureCategory.DATA),
    )

    private fun feature(id: String) = features.single { it.id == id }

    override fun register(registry: ExplorerPluginRegistry.Builder) {
        registry.feature(feature("tags")) {
            screen(ScreenContribution("tags", "tags", "Tags", Icons.AutoMirrored.Filled.Label) { TagsFeatureScreen(vm, onAssignTag) })
            selectionAction(SelectionActionContribution("bulk.add-tag", "tags", "Add tag", Icons.AutoMirrored.Filled.Label, onAddTagToContacts))
            contactAction(ContactActionContribution("contact.add-tag", "tags", "Add tag", Icons.AutoMirrored.Filled.Label, invoke = { onAddTagToContacts(listOf(it.id)) }))
        }
        registry.feature(feature("recycle-bin")) {
            screen(ScreenContribution("recycle-bin", "recycle-bin", "Recycle Bin", Icons.Default.RestoreFromTrash) { RecycleBinFeatureScreen(vm) })
            selectionAction(SelectionActionContribution("bulk.delete", "recycle-bin", "Delete", Icons.Default.Delete, onDeleteContacts))
        }
        registry.feature(feature("duplicates")) {
            screen(ScreenContribution("duplicates", "duplicates", "Duplicates", Icons.AutoMirrored.Filled.CallMerge) { DuplicateFeatureScreen(vm) })
        }
        registry.feature(feature("timeline")) {
            screen(ScreenContribution("timeline", "timeline", "Timeline", Icons.Default.Timeline) { TimelineFeatureScreen(vm) })
        }
        registry.feature(feature("smart-groups")) {
            screen(ScreenContribution("smart-groups", "smart-groups", "Smart Groups", Icons.Default.Workspaces) { SmartGroupsFeatureScreen(vm) })
        }
        registry.feature(feature("graph")) {
            screen(ScreenContribution("relationships", "graph", "Connection Map", Icons.Default.Hub) { RelationshipsFeatureScreen(vm, onOpenContactDetails) })
        }
        registry.feature(feature("transfer")) {
            screen(ScreenContribution("transfer", "transfer", "Import / Export", Icons.Default.ImportExport) {
                ImportExportFeatureScreen(
                    vm = vm,
                    onImportCsv = onImportCsv,
                    onImportVcf = onImportVcf,
                    onExportCsv = onExportCsv,
                    onExportVcf = onExportVcf,
                    onOpenExportDialog = { onOpenExportDialog?.invoke(null) },
                    onOpenKeepDataDialog = { onOpenKeepDataDialog?.invoke() },
                )
            })
            selectionAction(SelectionActionContribution("bulk.share", "transfer", "Share", Icons.Default.Share, onShareContacts))
            selectionAction(SelectionActionContribution("bulk.export-advanced", "transfer", "Export Contacts", Icons.Default.ImportExport) {
                if (onOpenExportDialog != null) onOpenExportDialog(it) else onExportVcf(it)
            })
        }
    }
}

@Composable
private fun TagsFeatureScreen(vm: ExplorerViewModel, onAssign: (List<String>, Long) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var selectedTagId by rememberSaveable { mutableStateOf<Long?>(null) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Tags", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Create local tags and apply them to one or more contacts.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(name, { name = it }, label = { Text("New tag") }, modifier = Modifier.weight(1f), singleLine = true)
            Spacer(Modifier.width(8.dp))
            Button(onClick = { vm.saveTag(name); name = "" }) { Text("Add") }
        }
        OutlinedButton(onClick = vm::autoTagContacts, modifier = Modifier.padding(top = 8.dp)) {
            Icon(Icons.Default.AutoAwesome, null); Spacer(Modifier.width(6.dp)); Text("Suggest tags on device")
        }
        Text("Tags are stored locally and never sent to a cloud service.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
            items(vm.tags, key = ContactTag::id) { tag ->
                val assigned = vm.tagAssignments.filter { it.tagId == tag.id }.mapNotNull { link -> vm.contacts.find { it.id == link.contactId } }
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text(tag.name, fontWeight = FontWeight.SemiBold); Text("${assigned.size} contacts", style = MaterialTheme.typography.bodySmall) }
                            TextButton(onClick = { selectedTagId = tag.id }) { Text("Apply") }
                            IconButton(onClick = { vm.deleteTag(tag.id) }) { Icon(Icons.Default.Delete, "Delete tag") }
                        }
                        if (assigned.isNotEmpty()) Text(assigned.joinToString { it.name }, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                }
            }
        }
    }
    selectedTagId?.let { tagId ->
        ContactPickerDialog(vm.contacts, onDismiss = { selectedTagId = null }, onPick = { selected -> onAssign(selected, tagId); selectedTagId = null })
    }
}

@Composable
private fun ContactPickerDialog(contacts: List<Contact>, onDismiss: () -> Unit, onPick: (List<String>) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(listOf<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Apply tag to contacts") },
        text = { LazyColumn { items(contacts, key = Contact::id) { contact ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(checked = contact.id in selected, onCheckedChange = { checked -> selected = if (checked) selected + contact.id else selected - contact.id })
                Text(contact.name)
            }
        } } },
        confirmButton = { TextButton(onClick = { onPick(selected) }) { Text("Continue") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun RecycleBinFeatureScreen(vm: ExplorerViewModel) {
    var permanentContactId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Recycle Bin", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Deleted contacts are kept for 30 days, then removed automatically.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Text(
                "ℹ️ Deleting contacts removes them from your phone address book and synced cloud accounts (e.g. Google). Restoring will re-add them as local contacts with all saved numbers and details preserved.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(10.dp)
            )
        }
        if (vm.deletedContacts.isEmpty()) Text("Recycle Bin is empty.", modifier = Modifier.padding(top = 24.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
            items(vm.deletedContacts, key = { it.contactId }) { contact ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(contact.name, fontWeight = FontWeight.SemiBold)
                            Text("Deleted ${DateFormat.getDateTimeInstance().format(Date(contact.deletedAt))}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { vm.restoreDeleted(contact) }) { Icon(Icons.Default.Restore, null); Text("Restore") }
                        IconButton(onClick = { permanentContactId = contact.contactId }) { Icon(Icons.Default.Delete, "Delete permanently") }
                    }
                }
            }
        }
    }
    val permanent = permanentContactId?.let { id -> vm.deletedContacts.find { it.contactId == id } }
    permanent?.let { contact -> AlertDialog(
        onDismissRequest = { permanentContactId = null }, title = { Text("Delete ${contact.name} permanently?") },
        text = { Text("This removes the saved restore copy from Contact Explorer.") },
        confirmButton = { TextButton(onClick = { vm.permanentlyDelete(contact); permanentContactId = null }) { Text("Delete permanently") } },
        dismissButton = { TextButton(onClick = { permanentContactId = null }) { Text("Cancel") } },
    ) }
}

@Composable
private fun DuplicateFeatureScreen(vm: ExplorerViewModel) {
    val groups = OfflineIntelligence.findDuplicateGroups(vm.contacts)
    var mergeCandidateKey by rememberSaveable { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Possible duplicates", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Matches are found locally by matching phone numbers, email addresses, and similar names.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (groups.isEmpty()) Text("No possible duplicates found.", modifier = Modifier.padding(top = 24.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
            items(groups, key = { group -> group.contacts.map(Contact::id).sorted().joinToString("-") }) { group ->
                val groupKey = group.contacts.map(Contact::id).sorted().joinToString("-")
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(group.reason, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                Text("Confidence: ${group.confidence}% · ${group.contacts.size} contacts", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { mergeCandidateKey = groupKey }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                Icon(Icons.Default.CallMerge, null)
                                Spacer(Modifier.width(4.dp))
                                Text("Merge")
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        group.contacts.forEach { contact ->
                            val phones = if (contact.phones.isNotEmpty()) contact.phones.joinToString(", ") { it.value } else contact.phone
                            val subtext = listOf(phones, contact.email, contact.company).filter { it.isNotBlank() }.joinToString(" • ")
                            Text("${contact.name}${if (subtext.isNotBlank()) " — $subtext" else ""}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    val mergeCandidate = mergeCandidateKey?.let { key ->
        groups.find { group -> group.contacts.map(Contact::id).sorted().joinToString("-") == key }
    }
    mergeCandidate?.let { group ->
        val primary = group.contacts.first()
        val others = group.contacts.drop(1)
        AlertDialog(
            onDismissRequest = { mergeCandidateKey = null },
            title = { Text("Merge ${group.contacts.size} contacts?") },
            text = {
                Text("All phone numbers, email addresses, notes, tags, and groups from '${others.joinToString { it.name }}' will be consolidated into '${primary.name}', and redundant duplicate entries will be removed.")
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.mergeContacts(target = primary, sources = group.contacts)
                    mergeCandidateKey = null
                }) { Text("Merge") }
            },
            dismissButton = { TextButton(onClick = { mergeCandidateKey = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TimelineFeatureScreen(vm: ExplorerViewModel) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Contact timeline", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Recent views, edits, calls, shares, imports, and recycle-bin actions.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
            items(vm.events, key = { it.id }) { event ->
                Card(Modifier.fillMaxWidth()) { Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { Text("${event.contactName} · ${event.action.lowercase().replace('_', ' ')}", fontWeight = FontWeight.Medium); Text(event.details, style = MaterialTheme.typography.bodySmall) }
                    Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(event.occurredAt)), style = MaterialTheme.typography.labelSmall)
                } }
            }
        }
    }
}

@Composable
private fun SmartGroupsFeatureScreen(vm: ExplorerViewModel) {
    var showCreate by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Smart Groups", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Groups update automatically from local contact fields.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = { showCreate = true }, modifier = Modifier.padding(top = 10.dp)) { Text("Create smart group") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
            items(vm.smartGroups, key = SmartGroupRule::id) { rule ->
                val matching = vm.contacts.filter { contact -> matchesSmartRule(vm, rule, contact) }
                Card(Modifier.fillMaxWidth()) { Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(rule.name, fontWeight = FontWeight.SemiBold); Text("${rule.field}: ${rule.value} · ${matching.size} contacts", style = MaterialTheme.typography.bodySmall) }
                    IconButton(onClick = { vm.deleteSmartGroup(rule.id) }) { Icon(Icons.Default.Delete, "Delete smart group") }
                } }
            }
        }
    }
    if (showCreate) SmartGroupDialog(onDismiss = { showCreate = false }, onCreate = { name, field, value -> vm.createSmartGroup(name, field, value); showCreate = false })
}

private fun matchesSmartRule(vm: ExplorerViewModel, rule: SmartGroupRule, contact: Contact): Boolean = when (rule.field) {
    "company" -> contact.company.contains(rule.value, true)
    "email" -> contact.email.contains(rule.value, true)
    "city" -> contact.address.contains(rule.value, true)
    "notes" -> contact.note.contains(rule.value, true)
    "group" -> vm.memberships.filter { it.contactId == contact.id }.any { member -> vm.groups.find { it.id == member.groupId }?.name?.contains(rule.value, true) == true }
    "tag" -> vm.tagAssignments.filter { it.contactId == contact.id }.any { member -> vm.tags.find { it.id == member.tagId }?.name?.contains(rule.value, true) == true }
    else -> false
}

@Composable
private fun SmartGroupDialog(onDismiss: () -> Unit, onCreate: (String, String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var value by rememberSaveable { mutableStateOf("") }
    var field by rememberSaveable { mutableStateOf("company") }
    var menu by rememberSaveable { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Create smart group") }, text = {
        Column {
            OutlinedTextField(name, { name = it }, label = { Text("Group name") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            Box {
                OutlinedButton(onClick = { menu = true }) { Text("Match ${field}") }
                DropdownMenu(menu, { menu = false }) { listOf("company", "email", "city", "notes", "group", "tag").forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { field = item; menu = false }) } }
            }
            OutlinedTextField(value, { value = it }, label = { Text("Contains") }, singleLine = true)
        }
    }, confirmButton = { TextButton(onClick = { if (name.isNotBlank() && value.isNotBlank()) onCreate(name, field, value) }) { Text("Create") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

private enum class ConnectionClusterKind(val label: String) {
    COMPANY("Company"),
    GROUP("Group"),
    TAG("Tag"),
    EMAIL_DOMAIN("Work Domain"),
}

private data class ConnectionCluster(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: ConnectionClusterKind,
    val members: List<Contact>,
)

private val PUBLIC_EMAIL_DOMAINS = setOf(
    "gmail.com", "googlemail.com", "yahoo.com", "yahoo.co.in", "ymail.com",
    "outlook.com", "hotmail.com", "live.com", "msn.com", "icloud.com", "me.com",
    "proton.me", "protonmail.com", "rediffmail.com", "aol.com"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelationshipsFeatureScreen(
    vm: ExplorerViewModel,
    onOpenContactDetails: (String) -> Unit,
) {
    val contactById = remember(vm.contacts) { vm.contacts.associateBy { it.id } }

    val allClusters = remember(vm.contacts, vm.groups, vm.memberships, vm.tags, vm.tagAssignments) {
        buildList {
            // 1. Shared Companies (>= 2 contacts)
            vm.contacts
                .filter { it.company.isNotBlank() }
                .groupBy { it.company.trim().lowercase() }
                .values
                .filter { it.size >= 2 }
                .sortedByDescending { it.size }
                .forEach { people ->
                    val display = people.first().company.trim()
                    add(
                        ConnectionCluster(
                            id = "company:$display",
                            title = display,
                            subtitle = "${people.size} contacts work at this organization",
                            kind = ConnectionClusterKind.COMPANY,
                            members = people.sortedBy { it.name },
                        )
                    )
                }

            // 2. Custom Groups
            vm.groups.forEach { group ->
                val people = vm.memberships
                    .filter { it.groupId == group.id }
                    .mapNotNull { contactById[it.contactId] }
                    .distinctBy { it.id }
                    .sortedBy { it.name }
                if (people.isNotEmpty()) {
                    add(
                        ConnectionCluster(
                            id = "group:${group.id}",
                            title = group.name,
                            subtitle = "${people.size} ${if (people.size == 1) "member" else "members"} in this group",
                            kind = ConnectionClusterKind.GROUP,
                            members = people,
                        )
                    )
                }
            }

            // 3. Shared Tags (>= 2 contacts)
            vm.tags.forEach { tag ->
                val people = vm.tagAssignments
                    .filter { it.tagId == tag.id }
                    .mapNotNull { contactById[it.contactId] }
                    .distinctBy { it.id }
                    .sortedBy { it.name }
                if (people.size >= 2) {
                    add(
                        ConnectionCluster(
                            id = "tag:${tag.id}",
                            title = tag.name,
                            subtitle = "${people.size} contacts share this tag",
                            kind = ConnectionClusterKind.TAG,
                            members = people,
                        )
                    )
                }
            }

            // 4. Shared Work / Institutional Email Domains (>= 2 contacts, excluding generic free webmail)
            val domainMap = linkedMapOf<String, MutableList<Contact>>()
            vm.contacts.forEach { contact ->
                val domains = buildSet {
                    contact.primaryEmail.substringAfter('@', "").trim().lowercase().takeIf { it.contains('.') }?.let { add(it) }
                    contact.emails.forEach { labeled ->
                        labeled.value.substringAfter('@', "").trim().lowercase().takeIf { it.contains('.') }?.let { add(it) }
                    }
                }
                domains.filterNot { it in PUBLIC_EMAIL_DOMAINS }.forEach { domain ->
                    domainMap.getOrPut(domain) { mutableListOf() }.add(contact)
                }
            }
            domainMap.entries
                .map { (domain, people) -> domain to people.distinctBy { it.id }.sortedBy { it.name } }
                .filter { (_, people) -> people.size >= 2 }
                .sortedByDescending { it.second.size }
                .forEach { (domain, people) ->
                    add(
                        ConnectionCluster(
                            id = "domain:$domain",
                            title = "@$domain",
                            subtitle = "${people.size} contacts share work domain @$domain",
                            kind = ConnectionClusterKind.EMAIL_DOMAIN,
                            members = people,
                        )
                    )
                }
        }
    }

    var selectedKind by rememberSaveable { mutableStateOf<ConnectionClusterKind?>(null) }
    val filteredClusters = remember(allClusters, selectedKind) {
        if (selectedKind == null) allClusters else allClusters.filter { it.kind == selectedKind }
    }
    var selectedClusterId by rememberSaveable { mutableStateOf<String?>(null) }
    val activeCluster = remember(filteredClusters, selectedClusterId) {
        filteredClusters.firstOrNull { it.id == selectedClusterId } ?: filteredClusters.firstOrNull()
    }

    val scroll = rememberScrollState()
    val emerald = MaterialTheme.explorerColors.verifiedJade

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Text(
                "Connection Map",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "What does this show?",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "Connection Map automatically discovers people who belong to the same clinic, company, group, tag, or work domain so you can trace relationships at a glance. Everything stays offline on your phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scroll),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedKind == null,
                    onClick = { selectedKind = null },
                    label = { Text("All (${allClusters.size})") },
                )
                ConnectionClusterKind.entries.forEach { kind ->
                    val count = allClusters.count { it.kind == kind }
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = if (selectedKind == kind) null else kind },
                        label = { Text("${kind.label} ($count)") },
                    )
                }
            }
        }

        if (activeCluster != null) {
            item(key = "constellation:${activeCluster.id}") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(22.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    activeCluster.kind.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    activeCluster.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    activeCluster.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                            ) {
                                Text(
                                    "${activeCluster.members.size}",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }

                        // Visual Constellation Graph
                        val lineColor = MaterialTheme.colorScheme.outline
                        val hubColor = MaterialTheme.colorScheme.primary
                        val hubCenterBg = MaterialTheme.colorScheme.primaryContainer
                        val nodeColor = emerald
                        val visibleNodes = activeCluster.members.take(8)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = minOf(size.width, size.height) * 0.36f
                                val count = visibleNodes.size.coerceAtLeast(1)
                                visibleNodes.forEachIndexed { index, _ ->
                                    val angle = (2.0 * PI * index / count) - (PI / 2.0)
                                    val nx = cx + (radius * cos(angle)).toFloat()
                                    val ny = cy + (radius * sin(angle)).toFloat()
                                    drawLine(
                                        color = lineColor.copy(alpha = 0.65f),
                                        start = Offset(cx, cy),
                                        end = Offset(nx, ny),
                                        strokeWidth = 3f,
                                        cap = StrokeCap.Round,
                                    )
                                    drawCircle(
                                        color = nodeColor.copy(alpha = 0.22f),
                                        radius = 24f,
                                        center = Offset(nx, ny),
                                    )
                                    drawCircle(
                                        color = nodeColor,
                                        radius = 12f,
                                        center = Offset(nx, ny),
                                    )
                                }
                                drawCircle(
                                    color = hubCenterBg,
                                    radius = 34f,
                                    center = Offset(cx, cy),
                                )
                                drawCircle(
                                    color = hubColor,
                                    radius = 18f,
                                    center = Offset(cx, cy),
                                )
                            }
                        }

                        Text(
                            "Tap any person to open their profile:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            activeCluster.members.forEach { contact ->
                                val (bg, fg) = MaterialTheme.explorerColors.avatarColorsFor(contact.name)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenContactDetails(contact.id) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(bg),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                contact.name.trim().take(1).uppercase().ifEmpty { "?" },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = fg,
                                            )
                                        }
                                        Text(
                                            contact.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filteredClusters.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Default.Hub,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            "No connections found in this category yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Add contacts to Groups, assign shared Tags, or fill in the same Company name or work email domain to see clusters appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(filteredClusters, key = { it.id }) { cluster ->
                val isSelected = cluster.id == activeCluster?.id
                val icon = when (cluster.kind) {
                    ConnectionClusterKind.COMPANY -> Icons.Default.Business
                    ConnectionClusterKind.GROUP -> Icons.Default.Group
                    ConnectionClusterKind.TAG -> Icons.AutoMirrored.Filled.Label
                    ConnectionClusterKind.EMAIL_DOMAIN -> Icons.Default.Email
                }
                Surface(
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    border = if (isSelected) {
                        androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedClusterId = cluster.id },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                cluster.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${cluster.kind.label}  ·  ${cluster.members.take(4).joinToString(", ") { it.name }}${if (cluster.members.size > 4) " +${cluster.members.size - 4}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "${cluster.members.size}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ImportExportFeatureScreen(
    vm: ExplorerViewModel,
    onImportCsv: () -> Unit,
    onImportVcf: () -> Unit,
    onExportCsv: (List<String>?) -> Unit,
    onExportVcf: (List<String>?) -> Unit,
    onOpenExportDialog: () -> Unit = {},
    onOpenKeepDataDialog: () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Portability & Persistent Vault", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Export contacts in standard or organized format (online or offline), or preserve all groups & tags in your device storage.", color = MaterialTheme.colorScheme.onSurfaceVariant)

        Button(onClick = onOpenExportDialog, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.ImportExport, null); Spacer(Modifier.width(8.dp)); Text("Export Contacts (Standard / Organized)")
        }

        OutlinedButton(onClick = onOpenKeepDataDialog, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Restore, null); Spacer(Modifier.width(8.dp)); Text("Keep Data on Phone / Vault Backup")
        }

        Spacer(Modifier.height(4.dp))
        Text("Import / Restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Button(onClick = onImportVcf, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.ImportExport, null); Spacer(Modifier.width(8.dp)); Text("Import VCF / Vault Backup") }
        OutlinedButton(onClick = onImportCsv, modifier = Modifier.fillMaxWidth()) { Text("Import CSV") }

        Text("${vm.contacts.size} contacts currently available", style = MaterialTheme.typography.bodySmall)
    }
}
