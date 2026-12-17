/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.data.LabeledValue
import com.example.contactexplorer.feature.calling.T9Matcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class T9MatcherTest {

    private val sampleContacts = listOf(
        Contact(
            id = "c1",
            lookupKey = "lookup_c1",
            name = "Priyanshu Sharma",
            phone = "+91 98765 43210"
        ),
        Contact(
            id = "c2",
            lookupKey = "lookup_c2",
            name = "Alice Smith",
            phone = "+1 202 555 0199"
        ),
        Contact(
            id = "c3",
            lookupKey = "lookup_c3",
            name = "Bob Builder",
            phone = "555-1234",
            phones = listOf(LabeledValue("555-1234"), LabeledValue("999-8888", "Work"))
        )
    )

    @Test
    fun testCharToDigitMapping() {
        assertEquals('2', T9Matcher.charToDigit('a'))
        assertEquals('2', T9Matcher.charToDigit('B'))
        assertEquals('2', T9Matcher.charToDigit('c'))
        assertEquals('3', T9Matcher.charToDigit('d'))
        assertEquals('4', T9Matcher.charToDigit('g'))
        assertEquals('5', T9Matcher.charToDigit('j'))
        assertEquals('6', T9Matcher.charToDigit('m'))
        assertEquals('7', T9Matcher.charToDigit('P'))
        assertEquals('8', T9Matcher.charToDigit('t'))
        assertEquals('9', T9Matcher.charToDigit('w'))
        assertEquals('9', T9Matcher.charToDigit('z'))
        assertNull(T9Matcher.charToDigit('!'))
        assertNull(T9Matcher.charToDigit('1'))
    }

    @Test
    fun testTextToT9Conversion() {
        assertEquals("774926748 742762", T9Matcher.textToT9("Priyanshu Sharma"))
        assertEquals("25423", T9Matcher.textToT9("Alice"))
        assertEquals("262", T9Matcher.textToT9("Bob"))
    }

    @Test
    fun testT9NamePrefixMatch() {
        // "774" matches "Pri" in Priyanshu
        val matchPri = T9Matcher.match(sampleContacts[0], "774")
        assertNotNull(matchPri)
        assertEquals("Name", matchPri?.matchedField)
        assertEquals(100, matchPri?.score)

        // "742" matches "Sha" in Sharma
        val matchSha = T9Matcher.match(sampleContacts[0], "742")
        assertNotNull(matchSha)
        assertEquals("Name", matchSha?.matchedField)
        assertEquals(90, matchSha?.score)
    }

    @Test
    fun testT9PhoneNumberMatch() {
        // "98765" in "+91 98765 43210"
        val matchPhone = T9Matcher.match(sampleContacts[0], "98765")
        assertNotNull(matchPhone)
        assertEquals("Phone", matchPhone?.matchedField)

        // "9998888" secondary work phone on Bob
        val matchSecondary = T9Matcher.match(sampleContacts[2], "9998888")
        assertNotNull(matchSecondary)
        assertEquals("Phone", matchSecondary?.matchedField)
    }

    @Test
    fun testT9SearchRanking() {
        // Searching "2" matches Alice (score 100) and Bob (score 100)
        val results = T9Matcher.search(sampleContacts, "2")
        assertTrue(results.isNotEmpty())
        assertTrue(results.any { it.name == "Alice Smith" })
        assertTrue(results.any { it.name == "Bob Builder" })

        // Searching non-matching query
        val emptyResults = T9Matcher.search(sampleContacts, "0000000")
        assertTrue(emptyResults.isEmpty())
    }
}
