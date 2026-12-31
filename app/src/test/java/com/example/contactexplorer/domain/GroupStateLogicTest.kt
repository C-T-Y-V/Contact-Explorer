/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import com.example.contactexplorer.data.ContactGroup
import com.example.contactexplorer.data.ContactGroupMembership
import com.example.contactexplorer.feature.groups.GroupStateLogic
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupStateLogicTest {

    @Test
    fun `computeGroupCounts excludes orphan memberships and duplicate rows`() {
        val groups = listOf(
            ContactGroup(id = 1L, name = "Doctors"),
            ContactGroup(id = 2L, name = "Empty"),
        )
        val memberships = listOf(
            ContactGroupMembership(contactId = "c1", groupId = 1L),
            ContactGroupMembership(contactId = "c1", groupId = 1L), // duplicate row
            ContactGroupMembership(contactId = "deleted_orphan", groupId = 1L), // deleted from device
            ContactGroupMembership(contactId = "c2", groupId = 1L),
        )

        val counts = GroupStateLogic.computeGroupCounts(
            groups = groups,
            memberships = memberships,
            validContactIds = setOf("c1", "c2")
        )

        assertEquals(2, counts[1L])
        assertEquals(0, counts[2L])
    }
}
