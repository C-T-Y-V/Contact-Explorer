/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

/**
 * Category classification for incoming and call log numbers.
 */
enum class SpamCategory(val label: String) {
    SAFE("Verified / Safe"),
    SUSPECTED_TELEMARKETER("Telemarketing"),
    ROBOCALL("Robocall Alert"),
    FRAUD_SCAM("Fraud / Scam Likely"),
    SURVEY("Automated Survey")
}

/**
 * Detailed threat evaluation verdict from the CTYV Spam Shield.
 */
data class SpamVerdict(
    val phoneNumber: String,
    val spamScore: Int, // 0 (Safe) to 100 (Critical Threat)
    val isSpamLikely: Boolean,
    val category: SpamCategory,
    val badgeLabel: String,
    val reason: String
)

/**
 * CTYV Offline Intelligent Telephony Spam & Robo-Call Detection Engine.
 * Evaluates behavioral heuristics, Wangiri patterns, carrier telemarketing allocations,
 * and user reputation without sending phone numbers to third-party cloud servers (Zero-Trust).
 */
object SpamDetectionEngine {

    // Known high-risk satellite & Wangiri fraud international prefixes
    private val WANGIRI_FRAUD_PREFIXES = listOf(
        "+881", "+882", "+883", "+232", "+247", "+269", "+678", "+685", "+870", "+878"
    )

    // Known telemarketing / promotional allocations (e.g. India TRAI 140 series, international toll 1900)
    private val TELEMARKETING_PREFIXES = listOf(
        "140", "+91140", "+91 140", "1900", "+1900"
    )

    /**
     * Evaluates a phone number and returns a structured SpamVerdict.
     */
    fun evaluate(
        phoneNumber: String,
        isSavedContact: Boolean = false,
        recentLogsForNumber: List<TelephonyCallRecord> = emptyList(),
        isUserBlocked: Boolean = false
    ): SpamVerdict {
        val cleanNumber = phoneNumber.trim()

        // 1. Saved contacts are trusted
        if (isSavedContact) {
            return SpamVerdict(
                phoneNumber = cleanNumber,
                spamScore = 0,
                isSpamLikely = false,
                category = SpamCategory.SAFE,
                badgeLabel = "Contact",
                reason = "Contact is saved in your verified address book"
            )
        }

        // 2. User explicitly blocked this number
        if (isUserBlocked) {
            return SpamVerdict(
                phoneNumber = cleanNumber,
                spamScore = 100,
                isSpamLikely = true,
                category = SpamCategory.FRAUD_SCAM,
                badgeLabel = "Blocked Spam",
                reason = "Manually blocked in your blacklist"
            )
        }

        var score = 0
        var category = SpamCategory.SAFE
        val reasons = mutableListOf<String>()

        val digits = cleanNumber.filter { it.isDigit() }

        // Heuristic A: Malformed or spoofed caller ID (e.g., 3 digits or all identical digits)
        if (digits.length < 5 && digits.isNotBlank()) {
            score += 55
            category = SpamCategory.ROBOCALL
            reasons.add("Spoofed or truncated caller ID")
        } else if (digits.length >= 8 && digits.all { it == digits[0] }) {
            score += 80
            category = SpamCategory.ROBOCALL
            reasons.add("Synthetic repeating digits pattern")
        }

        // Heuristic B: Known commercial telemarketing allocations
        if (TELEMARKETING_PREFIXES.any { cleanNumber.startsWith(it) }) {
            score += 70
            category = SpamCategory.SUSPECTED_TELEMARKETER
            reasons.add("Carrier registered commercial telemarketing header")
        }

        // Heuristic C: Known international one-ring toll fraud (Wangiri) prefixes
        if (WANGIRI_FRAUD_PREFIXES.any { cleanNumber.startsWith(it) }) {
            score += 85
            category = SpamCategory.FRAUD_SCAM
            reasons.add("Known premium-rate Wangiri callback fraud prefix")
        }

        // Heuristic D: Call log behavior (Repeated one-ring missed calls from unsaved number)
        if (recentLogsForNumber.isNotEmpty()) {
            val missedOrShortCalls = recentLogsForNumber.filter {
                it.isMissedOrRejected || (it.type == TelephonyCallType.INCOMING && it.durationSeconds in 1..4)
            }
            if (missedOrShortCalls.size >= 3) {
                score += 45
                if (category == SpamCategory.SAFE) category = SpamCategory.ROBOCALL
                reasons.add("Multiple rapid short missed calls (Wangiri pattern)")
            } else if (missedOrShortCalls.size == 2) {
                score += 25
            }
        }

        score = score.coerceIn(0, 100)
        val isSpam = score >= 40

        val badgeLabel = when {
            score >= 75 -> "Fraud Alert"
            score >= 50 -> "Robocall Likely"
            score >= 40 -> "Spam Likely"
            score >= 20 -> "Suspected"
            else -> "Safe"
        }

        return SpamVerdict(
            phoneNumber = cleanNumber,
            spamScore = score,
            isSpamLikely = isSpam,
            category = category,
            badgeLabel = badgeLabel,
            reason = reasons.joinToString(", ").ifBlank { "Standard unsaved number" }
        )
    }
}
