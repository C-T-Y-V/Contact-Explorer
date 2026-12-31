/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import com.example.contactexplorer.feature.calling.PhoneNumberMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberMatcherTest {

    @Test
    fun `extractDialableNumber strips formatting, tel prefix, and bidi marks`() {
        assertEquals(
            "+919876543210",
            PhoneNumberMatcher.extractDialableNumber("\u202Atel:+91 (987) 654-3210\u202C")
        )
        assertEquals(
            "+919876543210",
            PhoneNumberMatcher.extractDialableNumber("Call Dr. Mehta: +91 98765 43210 please")
        )
        assertEquals("*123#", PhoneNumberMatcher.extractDialableNumber(" *123# "))
        assertEquals("1800123456,2", PhoneNumberMatcher.extractDialableNumber("1800-123-456,2"))
    }

    @Test
    fun `extractDialableNumber rejects blank or non-dialable text`() {
        assertEquals("", PhoneNumberMatcher.extractDialableNumber(""))
        assertEquals("", PhoneNumberMatcher.extractDialableNumber("Hello world"))
        assertEquals("", PhoneNumberMatcher.extractDialableNumber("+++ --- ()"))
    }

    @Test
    fun `matches handles country code and trunk zero prefixes`() {
        assertTrue(PhoneNumberMatcher.matches("9876543210", "+91 98765 43210"))
        assertTrue(PhoneNumberMatcher.matches("09876543210", "9876543210"))
        assertFalse(PhoneNumberMatcher.matches("12345", "9876543210"))
    }
}
