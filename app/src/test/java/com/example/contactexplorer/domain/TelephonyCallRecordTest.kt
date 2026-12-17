/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.feature.calling.TelephonyCallRecord
import com.example.contactexplorer.feature.calling.TelephonyCallType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelephonyCallRecordTest {

    private val sampleContact = Contact(
        id = "c101",
        lookupKey = "key_c101",
        name = "Rohit Sharma",
        phone = "+91 9876543210"
    )

    @Test
    fun testDisplayNameResolution() {
        // Matched contact takes precedence
        val recordWithContact = TelephonyCallRecord(
            id = 1L,
            number = "+91 9876543210",
            cachedName = "Cached Name",
            type = TelephonyCallType.INCOMING,
            timestamp = 1000L,
            durationSeconds = 60L,
            matchedContact = sampleContact
        )
        assertEquals("Rohit Sharma", recordWithContact.displayName)
        assertTrue(recordWithContact.isSavedContact)

        // Cached name fallback when contact is null
        val recordWithCached = TelephonyCallRecord(
            id = 2L,
            number = "+91 9123456789",
            cachedName = "Delivery Agent",
            type = TelephonyCallType.OUTGOING,
            timestamp = 1000L,
            durationSeconds = 30L,
            matchedContact = null
        )
        assertEquals("Delivery Agent", recordWithCached.displayName)
        assertFalse(recordWithCached.isSavedContact)

        // Raw number fallback
        val recordWithNumber = TelephonyCallRecord(
            id = 3L,
            number = "+91 9999988888",
            cachedName = null,
            type = TelephonyCallType.MISSED,
            timestamp = 1000L,
            durationSeconds = 0L,
            matchedContact = null
        )
        assertEquals("+91 9999988888", recordWithNumber.displayName)

        // Unknown fallback
        val recordUnknown = TelephonyCallRecord(
            id = 4L,
            number = "",
            cachedName = "",
            type = TelephonyCallType.UNKNOWN,
            timestamp = 1000L,
            durationSeconds = 0L,
            matchedContact = null
        )
        assertEquals("Unknown Caller", recordUnknown.displayName)
    }

    @Test
    fun testDurationFormatting() {
        // Missed & Rejected calls
        val missed = TelephonyCallRecord(
            id = 1L,
            number = "123",
            type = TelephonyCallType.MISSED,
            timestamp = 1000L,
            durationSeconds = 0L
        )
        assertEquals("Missed call", missed.formattedDuration)
        assertTrue(missed.isMissedOrRejected)

        val rejected = TelephonyCallRecord(
            id = 2L,
            number = "123",
            type = TelephonyCallType.REJECTED,
            timestamp = 1000L,
            durationSeconds = 0L
        )
        assertEquals("Missed call", rejected.formattedDuration)
        assertTrue(rejected.isMissedOrRejected)

        // Connected calls
        val zeroSec = TelephonyCallRecord(
            id = 3L,
            number = "123",
            type = TelephonyCallType.INCOMING,
            timestamp = 1000L,
            durationSeconds = 0L
        )
        assertEquals("0s", zeroSec.formattedDuration)

        val underMinute = TelephonyCallRecord(
            id = 4L,
            number = "123",
            type = TelephonyCallType.OUTGOING,
            timestamp = 1000L,
            durationSeconds = 45L
        )
        assertEquals("45s", underMinute.formattedDuration)

        val exactMinute = TelephonyCallRecord(
            id = 5L,
            number = "123",
            type = TelephonyCallType.INCOMING,
            timestamp = 1000L,
            durationSeconds = 120L
        )
        assertEquals("2m", exactMinute.formattedDuration)

        val minuteAndSeconds = TelephonyCallRecord(
            id = 6L,
            number = "123",
            type = TelephonyCallType.INCOMING,
            timestamp = 1000L,
            durationSeconds = 135L
        )
        assertEquals("2m 15s", minuteAndSeconds.formattedDuration)
    }
}
