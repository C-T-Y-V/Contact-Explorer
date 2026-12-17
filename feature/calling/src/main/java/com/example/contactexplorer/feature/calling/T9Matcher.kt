/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import com.example.contactexplorer.data.Contact

/**
 * Enterprise T9 Predictive Matcher for Telephone Keypads.
 * Matches digits against contact phone numbers and contact names in real-time.
 */
object T9Matcher {

    private val CHAR_MAP = IntArray(128) { -1 }.apply {
        this['a'.code] = 2; this['b'.code] = 2; this['c'.code] = 2
        this['d'.code] = 3; this['e'.code] = 3; this['f'.code] = 3
        this['g'.code] = 4; this['h'.code] = 4; this['i'.code] = 4
        this['j'.code] = 5; this['k'.code] = 5; this['l'.code] = 5
        this['m'.code] = 6; this['n'.code] = 6; this['o'.code] = 6
        this['p'.code] = 7; this['q'.code] = 7; this['r'.code] = 7; this['s'.code] = 7
        this['t'.code] = 8; this['u'.code] = 8; this['v'.code] = 8
        this['w'.code] = 9; this['x'.code] = 9; this['y'.code] = 9; this['z'.code] = 9
    }

    fun charToDigit(c: Char): Char? {
        val lower = c.lowercaseChar()
        val code = lower.code
        return if (code in 0..127 && CHAR_MAP[code] != -1) {
            ('0'.code + CHAR_MAP[code]).toChar()
        } else null
    }

    fun textToT9(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) {
            val d = charToDigit(c)
            if (d != null) {
                sb.append(d)
            } else if (c.isWhitespace()) {
                sb.append(' ')
            }
        }
        return sb.toString()
    }

    data class T9MatchResult(
        val contact: Contact,
        val score: Int,
        val matchedField: String,
        val matchedSnippet: String
    )

    fun match(contact: Contact, rawQuery: String): T9MatchResult? {
        val query = rawQuery.filter { it.isDigit() }
        if (query.isEmpty()) return null

        // 1. Check Name in T9
        val nameWords = contact.name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val nameT9Words = nameWords.map { textToT9(it) }

        val fullT9 = nameT9Words.joinToString("")
        if (fullT9.startsWith(query)) {
            return T9MatchResult(contact, score = 100, matchedField = "Name", matchedSnippet = contact.name)
        }

        for (w in nameT9Words) {
            if (w.startsWith(query)) {
                return T9MatchResult(contact, score = 90, matchedField = "Name", matchedSnippet = contact.name)
            }
        }

        if (fullT9.contains(query)) {
            return T9MatchResult(contact, score = 70, matchedField = "Name", matchedSnippet = contact.name)
        }

        // 2. Check Phone numbers
        val phones = (listOf(contact.phone) + contact.phones.map { it.value })
            .filter { it.isNotBlank() }
            .distinct()

        for (p in phones) {
            val cleanPhone = p.filter { it.isDigit() }
            if (cleanPhone.startsWith(query)) {
                return T9MatchResult(contact, score = 85, matchedField = "Phone", matchedSnippet = p)
            } else if (cleanPhone.contains(query)) {
                return T9MatchResult(contact, score = 65, matchedField = "Phone", matchedSnippet = p)
            }
        }

        return null
    }

    fun search(contacts: List<Contact>, rawQuery: String): List<Contact> {
        val query = rawQuery.filter { it.isDigit() }
        if (query.isEmpty()) return emptyList()

        return contacts
            .mapNotNull { match(it, query) }
            .sortedWith(
                compareByDescending<T9MatchResult> { it.score }
                    .thenBy { it.contact.name.lowercase() }
            )
            .map { it.contact }
    }
}
