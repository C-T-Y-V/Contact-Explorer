package com.example.contactexplorer.feature.ai.domain

import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.data.ContactGroup
import com.example.contactexplorer.data.ContactGroupMembership
import com.example.contactexplorer.data.KeywordCluster
import com.example.contactexplorer.data.OfflineIntelligence

/**
 * Grouping status for an auto-detected keyword cluster.
 */
enum class KeywordGroupStatus {
    /** No matching group exists yet; ready to create cleanly. */
    PENDING,
    /** Group already exists, and new ungrouped contacts match this keyword. */
    PARTIAL,
    /** Group already exists and covers all matched contacts (or was created this session). */
    GROUPED,
}

/**
 * Presentation-ready state model for a single keyword suggestion card.
 */
data class KeywordSuggestion(
    val cluster: KeywordCluster,
    val targetGroupName: String,
    val existingGroupId: Long?,
    val pendingContacts: List<Contact>,
    val alreadyGroupedCount: Int,
    val status: KeywordGroupStatus,
) {
    val totalMatchCount: Int get() = cluster.contacts.size
}

/**
 * Partitioned UI board keeping actionable suggestions at the top
 * and already-created keyword groups cleanly tucked at the bottom.
 */
data class KeywordCategorizerBoard(
    val actionable: List<KeywordSuggestion>,
    val alreadyGrouped: List<KeywordSuggestion>,
) {
    val totalCount: Int get() = actionable.size + alreadyGrouped.size
    val isEmpty: Boolean get() = actionable.isEmpty() && alreadyGrouped.isEmpty()
}

/**
 * Pure-Kotlin Clean Architecture Use Case for keyword clustering and post-assignment sorting.
 * Ensures newly created or fully covered keyword groups move cleanly to the bottom of the list.
 */
class CategorizeKeywordsUseCase {

    operator fun invoke(
        contacts: List<Contact>,
        groups: List<ContactGroup>,
        memberships: List<ContactGroupMembership> = emptyList(),
        editedNamesByKeyword: Map<String, String> = emptyMap(),
        sessionGroupedKeys: Set<String> = emptySet(),
        precomputedClusters: List<KeywordCluster>? = null,
    ): KeywordCategorizerBoard {
        val clusters = precomputedClusters ?: OfflineIntelligence.detectKeywordClusters(contacts)
        if (clusters.isEmpty()) {
            return KeywordCategorizerBoard(emptyList(), emptyList())
        }

        val groupByNormalizedName = groups.associateBy { it.name.trim().lowercase() }
        val memberIdsByGroupId = memberships
            .groupBy { it.groupId }
            .mapValues { (_, rows) -> rows.map { it.contactId }.toSet() }

        val suggestions = clusters.map { cluster ->
            val editedName = editedNamesByKeyword[cluster.keyword]
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val targetName = editedName ?: cluster.suggestedCategory

            val matchedGroup = groupByNormalizedName[targetName.trim().lowercase()]
                ?: groupByNormalizedName[cluster.suggestedCategory.trim().lowercase()]

            val existingMemberIds = matchedGroup?.let { memberIdsByGroupId[it.id].orEmpty() } ?: emptySet()
            val pending = if (matchedGroup != null) {
                cluster.contacts.filter { it.id !in existingMemberIds }
            } else {
                cluster.contacts
            }
            val alreadyGroupedCount = (cluster.contacts.size - pending.size).coerceAtLeast(0)

            val sessionCreated = cluster.keyword in sessionGroupedKeys ||
                targetName.trim().lowercase() in sessionGroupedKeys

            val status = when {
                sessionCreated -> KeywordGroupStatus.GROUPED
                matchedGroup != null && pending.isEmpty() -> KeywordGroupStatus.GROUPED
                matchedGroup != null -> KeywordGroupStatus.PARTIAL
                else -> KeywordGroupStatus.PENDING
            }

            KeywordSuggestion(
                cluster = cluster,
                targetGroupName = targetName,
                existingGroupId = matchedGroup?.id,
                pendingContacts = if (sessionCreated) emptyList() else pending,
                alreadyGroupedCount = if (sessionCreated) cluster.contacts.size else alreadyGroupedCount,
                status = status,
            )
        }

        val actionable = suggestions
            .filter { it.status != KeywordGroupStatus.GROUPED }
            .sortedWith(
                compareBy<KeywordSuggestion> { it.status != KeywordGroupStatus.PENDING }
                    .thenByDescending { it.pendingContacts.size }
            )

        val alreadyGrouped = suggestions
            .filter { it.status == KeywordGroupStatus.GROUPED }
            .sortedByDescending { it.totalMatchCount }

        return KeywordCategorizerBoard(
            actionable = actionable,
            alreadyGrouped = alreadyGrouped,
        )
    }
}
