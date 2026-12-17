package com.example.contactexplorer.feature.ai

import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.data.ContactGroup
import com.example.contactexplorer.data.ContactGroupMembership
import com.example.contactexplorer.feature.ai.domain.CategorizeKeywordsUseCase
import com.example.contactexplorer.feature.ai.domain.KeywordGroupStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategorizeKeywordsUseCaseTest {

    private val useCase = CategorizeKeywordsUseCase()

    private val sampleContacts = listOf(
        Contact(id = "1", lookupKey = "1", name = "Adv Adarsh", phone = "111"),
        Contact(id = "2", lookupKey = "2", name = "Adv Madhu", phone = "222"),
        Contact(id = "3", lookupKey = "3", name = "Dr Vibhuti", phone = "333"),
        Contact(id = "4", lookupKey = "4", name = "Dr Ankit", phone = "444"),
        Contact(id = "5", lookupKey = "5", name = "Dr Ramesh", phone = "555"),
    )

    @Test
    fun pendingClustersStayFirstWhenNoGroupsExist() {
        val board = useCase(
            contacts = sampleContacts,
            groups = emptyList(),
            memberships = emptyList(),
        )

        assertEquals(2, board.actionable.size)
        assertTrue(board.alreadyGrouped.isEmpty())
        assertEquals("Medical & Doctors", board.actionable.first().targetGroupName)
        assertEquals(KeywordGroupStatus.PENDING, board.actionable.first().status)
    }

    @Test
    fun createdGroupWithAllMembersMovesToBottomSection() {
        val groups = listOf(ContactGroup(id = 10L, name = "Medical & Doctors"))
        val memberships = listOf(
            ContactGroupMembership(contactId = "3", groupId = 10L),
            ContactGroupMembership(contactId = "4", groupId = 10L),
            ContactGroupMembership(contactId = "5", groupId = 10L),
        )

        val board = useCase(
            contacts = sampleContacts,
            groups = groups,
            memberships = memberships,
        )

        assertEquals(1, board.actionable.size)
        assertEquals("Legal & Advocates", board.actionable.first().targetGroupName)
        assertEquals(1, board.alreadyGrouped.size)
        assertEquals("Medical & Doctors", board.alreadyGrouped.first().targetGroupName)
        assertEquals(KeywordGroupStatus.GROUPED, board.alreadyGrouped.first().status)
    }

    @Test
    fun existingGroupWithNewContactsShowsPartialWithOnlyMissingContacts() {
        val groups = listOf(ContactGroup(id = 20L, name = "Legal & Advocates"))
        val memberships = listOf(ContactGroupMembership(contactId = "1", groupId = 20L))

        val board = useCase(
            contacts = sampleContacts,
            groups = groups,
            memberships = memberships,
        )

        val advSuggestion = board.actionable.first { it.cluster.keyword == "adv" }
        assertEquals(KeywordGroupStatus.PARTIAL, advSuggestion.status)
        assertEquals(1, advSuggestion.alreadyGroupedCount)
        assertEquals(listOf("2"), advSuggestion.pendingContacts.map { it.id })
    }

    @Test
    fun sessionGroupedKeywordImmediatelyMovesToBottom() {
        val board = useCase(
            contacts = sampleContacts,
            groups = emptyList(),
            memberships = emptyList(),
            sessionGroupedKeys = setOf("dr"),
        )

        assertEquals(1, board.actionable.size)
        assertEquals("adv", board.actionable.first().cluster.keyword)
        assertEquals(1, board.alreadyGrouped.size)
        assertEquals("dr", board.alreadyGrouped.first().cluster.keyword)
        assertEquals(KeywordGroupStatus.GROUPED, board.alreadyGrouped.first().status)
    }
}
