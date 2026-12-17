/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import com.example.contactexplorer.feature.calling.SpeedDialEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedDialEntryTest {

    @Test
    fun `slot 1 defaults to voicemail`() {
        val entry = SpeedDialEntry(digit = 1, phoneNumber = "voicemail:")
        assertTrue(entry.isVoicemail)
        assertTrue(entry.isAssigned)
        assertEquals("Voicemail", entry.displayName)
        assertEquals("Carrier Voicemail", entry.displaySubtitle)
    }

    @Test
    fun `slot 1 with custom number shows custom number`() {
        val entry = SpeedDialEntry(digit = 1, phoneNumber = "*86")
        assertTrue(entry.isVoicemail)
        assertTrue(entry.isAssigned)
        assertEquals("Voicemail", entry.displayName)
        assertEquals("*86", entry.displaySubtitle)
    }

    @Test
    fun `slot 2 assigned with contact details`() {
        val entry = SpeedDialEntry(
            digit = 2,
            contactId = "c-100",
            contactName = "Priyanshu Sharma",
            phoneNumber = "+91 98765 43210"
        )
        assertFalse(entry.isVoicemail)
        assertTrue(entry.isAssigned)
        assertEquals("Priyanshu Sharma", entry.displayName)
        assertEquals("+91 98765 43210", entry.displaySubtitle)
    }

    @Test
    fun `unassigned slot returns empty displayName fallback and is not assigned`() {
        val entry = SpeedDialEntry(digit = 5, contactName = "", phoneNumber = "")
        assertFalse(entry.isVoicemail)
        assertFalse(entry.isAssigned)
        assertEquals("", entry.displayName)
        assertEquals("", entry.displaySubtitle)
    }

    @Test
    fun `assigned slot with only phone number falls back to number for display name`() {
        val entry = SpeedDialEntry(digit = 9, contactName = "", phoneNumber = "112")
        assertFalse(entry.isVoicemail)
        assertTrue(entry.isAssigned)
        assertEquals("112", entry.displayName)
        assertEquals("112", entry.displaySubtitle)
    }
}
