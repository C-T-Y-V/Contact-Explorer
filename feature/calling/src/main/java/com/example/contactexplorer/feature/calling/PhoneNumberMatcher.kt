/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

/**
 * Shared phone-number normalization and suffix matching helper for telephony features.
 */
object PhoneNumberMatcher {

    fun digitsOnly(number: String): String = number.filter { it.isDigit() }

    /**
     * Matches two phone strings either by exact digit equality or >=7-digit trunk-normalized
     * suffix overlap (handling trunk '0' prefixes and country codes like +91 vs local numbers).
     */
    fun matches(first: String, second: String): Boolean {
        val a = digitsOnly(first)
        val b = digitsOnly(second)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true

        val aCore = a.trimStart('0')
        val bCore = b.trimStart('0')
        return aCore.length >= 7 && bCore.length >= 7 && (aCore.endsWith(bCore) || bCore.endsWith(aCore))
    }

    /**
     * Extracts a clean dialable string from arbitrary clipboard text (e.g. `tel:+91 98765-43210`,
     * copied WhatsApp/SMS numbers with directional marks, or wrapped prose containing a number).
     * Returns empty string when no dialable digits, `*`, or `#` exist.
     */
    fun extractDialableNumber(raw: String): String {
        val cleaned = raw
            .trim()
            .removePrefix("tel:")
            .removePrefix("TEL:")
            .replace(Regex("[\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069\\u00A0]"), "")

        val sb = StringBuilder(cleaned.length)
        var hasDialableCore = false
        for (ch in cleaned) {
            when {
                ch.isDigit() || ch == '*' || ch == '#' -> {
                    sb.append(ch)
                    hasDialableCore = true
                }
                ch == '+' -> {
                    if (sb.isEmpty() || sb.last() == ',' || sb.last() == ';') {
                        sb.append(ch)
                    }
                }
                ch == ',' || ch == ';' -> {
                    if (hasDialableCore) sb.append(ch)
                }
            }
        }
        return if (hasDialableCore) sb.toString() else ""
    }
}
