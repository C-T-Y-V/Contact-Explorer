/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.ai

import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.data.LabeledValue
import com.example.contactexplorer.data.OfflineIntelligence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineIntelligenceTest {

    @Test
    fun normalizePhone_stripsNonDigitsAndKeeps10Digits() {
        assertEquals("9876543210", OfflineIntelligence.normalizePhone("+1 (987) 654-3210"))
        assertEquals("12345", OfflineIntelligence.normalizePhone("12-345"))
    }

    @Test
    fun findDuplicateGroups_detectsSamePhoneNumber() {
        val contacts = listOf(
            Contact(
                id = "1",
                lookupKey = "k1",
                name = "Alice Smith",
                phone = "555-123-4567"
            ),
            Contact(
                id = "2",
                lookupKey = "k2",
                name = "Alice S.",
                phone = "(555) 123-4567"
            ),
            Contact(
                id = "3",
                lookupKey = "k3",
                name = "Bob Jones",
                phone = "555-999-8888"
            )
        )

        val duplicates = OfflineIntelligence.findDuplicateGroups(contacts)
        assertEquals(1, duplicates.size)
        assertEquals(2, duplicates.first().contacts.size)
        assertTrue(duplicates.first().reason.contains("phone", ignoreCase = true))
    }

    @Test
    fun findDuplicateGroups_detectsSameEmail() {
        val contacts = listOf(
            Contact(
                id = "1",
                lookupKey = "k1",
                name = "Charlie Brown",
                email = "charlie@enterprise.com"
            ),
            Contact(
                id = "2",
                lookupKey = "k2",
                name = "C. Brown",
                email = "CHARLIE@enterprise.com"
            )
        )

        val duplicates = OfflineIntelligence.findDuplicateGroups(contacts)
        assertEquals(1, duplicates.size)
        assertTrue(duplicates.first().reason.contains("email", ignoreCase = true))
    }

    @Test
    fun detectKeywordClusters_mergesBankAndHdfcIntoSingleBanksAndFinanceCluster() {
        val contacts = listOf(
            Contact(id = "1", lookupKey = "1", name = "HDFC Bank Support", phone = "111"),
            Contact(id = "2", lookupKey = "2", name = "HDFC Loan RM", phone = "222"),
            Contact(id = "3", lookupKey = "3", name = "SBI Bank Branch", phone = "333"),
            Contact(id = "4", lookupKey = "4", name = "ICICI Bank Manager", phone = "444"),
            Contact(id = "5", lookupKey = "5", name = "Bob Smith", phone = "555"),
            Contact(id = "6", lookupKey = "6", name = "Bob Jones", phone = "666"),
        )

        val clusters = OfflineIntelligence.detectKeywordClusters(contacts)
        val bankCluster = clusters.firstOrNull { it.suggestedCategory == "Banks & Finance" }
        assertTrue("Expected unified Banks & Finance cluster", bankCluster != null)
        assertEquals(4, bankCluster!!.contacts.size)
        assertTrue("HDFC should not appear as a separate cluster", clusters.none { it.keyword == "hdfc" })
        assertTrue("Bob Smith/Jones should not be tagged as Banks & Finance", bankCluster.contacts.none { it.name.startsWith("Bob ") })
    }

    @Test
    fun detectKeywordClusters_deduplicatesDuplicateContactIds() {
        val dup = Contact(id = "10", lookupKey = "10", name = "Dr Verma", phone = "111")
        val other = Contact(id = "11", lookupKey = "11", name = "Dr Rao", phone = "222")
        val clusters = OfflineIntelligence.detectKeywordClusters(listOf(dup, dup, other))
        val medical = clusters.first { it.suggestedCategory == "Medical & Doctors" }
        assertEquals(2, medical.contacts.size)
    }

    @Test
    fun findContactsByKeyword_shortTokenDoesNotMatchInsideWords() {
        val contacts = listOf(
            Contact(id = "1", lookupKey = "1", name = "Dr Ankit", phone = "111"),
            Contact(id = "2", lookupKey = "2", name = "Rajendra Sharma", phone = "222"),
            Contact(id = "3", lookupKey = "3", name = "Mahendra Singh", phone = "333"),
            Contact(id = "4", lookupKey = "4", name = "Clinic DR Care", phone = "444"),
        )

        val matches = OfflineIntelligence.findContactsByKeyword(contacts, "dr")
        assertEquals(listOf("1", "4"), matches.map { it.id })
    }
}
