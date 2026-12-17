/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import com.example.contactexplorer.data.BlockedNumber
import com.example.contactexplorer.data.CallNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallBlockingAndNotesTest {

    private fun normalize(number: String): String {
        val trimmed = number.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (hasPlus) "+$digits" else digits
    }

    private fun isSuffixMatch(candidate: String, blocked: String): Boolean {
        val cDigits = candidate.filter { it.isDigit() }
        val bDigits = blocked.filter { it.isDigit() }
        return cDigits.isNotEmpty() && bDigits.isNotEmpty() &&
                (cDigits.endsWith(bDigits) || bDigits.endsWith(cDigits))
    }

    @Test
    fun `normalize preserves leading plus and strips formatting characters`() {
        assertEquals("+15551234567", normalize("+1 (555) 123-4567"))
        assertEquals("+919876543210", normalize("+91 98765-43210"))
        assertEquals("9876543210", normalize("98765-43210"))
        assertEquals("+441234567890", normalize("  +44 (1234) 567 890  "))
    }

    @Test
    fun `isSuffixMatch matches national and international representations`() {
        // Indian country code +91
        assertTrue(isSuffixMatch("+919876543210", "9876543210"))
        assertTrue(isSuffixMatch("9876543210", "+919876543210"))

        // US country code +1
        assertTrue(isSuffixMatch("+15551234567", "5551234567"))

        // Different numbers
        assertFalse(isSuffixMatch("+919876543210", "9876500000"))
        assertFalse(isSuffixMatch("+15551112222", "+15553334444"))
    }

    @Test
    fun `BlockedNumber data entity initializes correctly`() {
        val blocked = BlockedNumber(
            id = 1L,
            number = "+1 (555) 000-1111",
            normalizedNumber = "+15550001111",
            label = "Robocaller Scam",
            reason = "Spam / Robocall"
        )
        assertEquals(1L, blocked.id)
        assertEquals("+1 (555) 000-1111", blocked.number)
        assertEquals("+15550001111", blocked.normalizedNumber)
        assertEquals("Robocaller Scam", blocked.label)
        assertEquals("Spam / Robocall", blocked.reason)
        assertTrue(blocked.blockedAt > 0)
    }

    @Test
    fun `CallNote data entity initializes correctly with duration and tag`() {
        val note = CallNote(
            id = 42L,
            contactId = "contact_123",
            phoneNumber = "+91 98765 43210",
            contactName = "Priyanshu Sharma",
            noteText = "Discussed Enterprise SDK architecture and v6.8 roadmap.",
            tag = "Meeting",
            callDuration = 345L
        )
        assertEquals(42L, note.id)
        assertEquals("contact_123", note.contactId)
        assertEquals("+91 98765 43210", note.phoneNumber)
        assertEquals("Priyanshu Sharma", note.contactName)
        assertEquals("Discussed Enterprise SDK architecture and v6.8 roadmap.", note.noteText)
        assertEquals("Meeting", note.tag)
        assertEquals(345L, note.callDuration)
        assertTrue(note.createdAt > 0)
    }
}
