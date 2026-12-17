/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import com.example.contactexplorer.data.CallReminder
import com.example.contactexplorer.data.Contact
import com.example.contactexplorer.feature.calling.CallAnalyticsEngine
import com.example.contactexplorer.feature.calling.SpamCategory
import com.example.contactexplorer.feature.calling.SpamDetectionEngine
import com.example.contactexplorer.feature.calling.TelephonyCallRecord
import com.example.contactexplorer.feature.calling.TelephonyCallType
import com.example.contactexplorer.feature.calling.TopCallerStat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CallAnalyticsAndSpamTest {

    // --- SpamDetectionEngine Tests ---

    @Test
    fun `SpamDetectionEngine marks saved contacts as safe`() {
        val verdict = SpamDetectionEngine.evaluate(
            phoneNumber = "+88123456789", // Wangiri prefix, but saved contact!
            isSavedContact = true
        )
        assertFalse(verdict.isSpamLikely)
        assertEquals(0, verdict.spamScore)
        assertEquals(SpamCategory.SAFE, verdict.category)
        assertEquals("Contact", verdict.badgeLabel)
    }

    @Test
    fun `SpamDetectionEngine flags user-blocked numbers with maximum threat score`() {
        val verdict = SpamDetectionEngine.evaluate(
            phoneNumber = "+1 (555) 000-9999",
            isSavedContact = false,
            isUserBlocked = true
        )
        assertTrue(verdict.isSpamLikely)
        assertEquals(100, verdict.spamScore)
        assertEquals(SpamCategory.FRAUD_SCAM, verdict.category)
        assertEquals("Blocked Spam", verdict.badgeLabel)
    }

    @Test
    fun `SpamDetectionEngine detects high-risk Wangiri satellite prefixes`() {
        val verdict = SpamDetectionEngine.evaluate(
            phoneNumber = "+88109876543",
            isSavedContact = false
        )
        assertTrue(verdict.isSpamLikely)
        assertTrue(verdict.spamScore >= 80)
        assertEquals(SpamCategory.FRAUD_SCAM, verdict.category)
        assertEquals("Fraud Alert", verdict.badgeLabel)
    }

    @Test
    fun `SpamDetectionEngine flags TRAI and commercial telemarketing series`() {
        val verdict = SpamDetectionEngine.evaluate(
            phoneNumber = "+911409876543",
            isSavedContact = false
        )
        assertTrue(verdict.isSpamLikely)
        assertTrue(verdict.spamScore >= 70)
        assertEquals(SpamCategory.SUSPECTED_TELEMARKETER, verdict.category)
    }

    @Test
    fun `SpamDetectionEngine flags synthetic repeating digits as robocall`() {
        val verdict = SpamDetectionEngine.evaluate(
            phoneNumber = "9999999999",
            isSavedContact = false
        )
        assertTrue(verdict.isSpamLikely)
        assertTrue(verdict.spamScore >= 75)
        assertEquals(SpamCategory.ROBOCALL, verdict.category)
    }

    @Test
    fun `SpamDetectionEngine marks ordinary mobile number as safe`() {
        val verdict = SpamDetectionEngine.evaluate(
            phoneNumber = "+91 98765 43210",
            isSavedContact = false
        )
        assertFalse(verdict.isSpamLikely)
        assertTrue(verdict.spamScore < 40)
        assertEquals("Safe", verdict.badgeLabel)
    }

    @Test
    fun `SpamDetectionEngine escalates threat when repeated missed calls are observed`() {
        val targetNumber = "+15551239999"
        val repeatedMissedLogs = listOf(
            TelephonyCallRecord(
                id = 1L,
                number = targetNumber,
                cachedName = targetNumber,
                type = TelephonyCallType.MISSED,
                timestamp = System.currentTimeMillis() - 10000,
                durationSeconds = 0
            ),
            TelephonyCallRecord(
                id = 2L,
                number = targetNumber,
                cachedName = targetNumber,
                type = TelephonyCallType.MISSED,
                timestamp = System.currentTimeMillis() - 5000,
                durationSeconds = 0
            ),
            TelephonyCallRecord(
                id = 3L,
                number = targetNumber,
                cachedName = targetNumber,
                type = TelephonyCallType.MISSED,
                timestamp = System.currentTimeMillis() - 1000,
                durationSeconds = 0
            )
        )

        val verdict = SpamDetectionEngine.evaluate(
            phoneNumber = targetNumber,
            isSavedContact = false,
            recentLogsForNumber = repeatedMissedLogs
        )

        assertTrue(verdict.isSpamLikely)
        assertTrue(verdict.spamScore >= 45)
    }

    // --- CallAnalyticsEngine Tests ---

    @Test
    fun `CallAnalyticsEngine returns zeroed summary for empty call logs`() {
        val summary = CallAnalyticsEngine.computeSummary(emptyList())
        assertEquals(0, summary.totalCalls)
        assertEquals(0, summary.incomingCount)
        assertEquals(0, summary.outgoingCount)
        assertEquals(0, summary.missedCount)
        assertEquals(0L, summary.totalTalkTimeSeconds)
        assertEquals(0f, summary.missedCallRate, 0.01f)
        assertTrue(summary.topCallers.isEmpty())
    }

    @Test
    fun `CallAnalyticsEngine aggregates talk time, proportions, and missed rate accurately`() {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 30)
        }
        val callTime = calendar.timeInMillis

        val contact1 = Contact(id = "c1", lookupKey = "k1", name = "Priyanshu Sharma", phone = "+919876543210")
        val contact2 = Contact(id = "c2", lookupKey = "k2", name = "Alex Vance", phone = "+15551234567")

        val logs = listOf(
            TelephonyCallRecord(
                id = 1L,
                number = "+919876543210",
                type = TelephonyCallType.INCOMING,
                timestamp = callTime,
                durationSeconds = 120L, // 2 mins
                matchedContact = contact1
            ),
            TelephonyCallRecord(
                id = 2L,
                number = "+919876543210",
                type = TelephonyCallType.OUTGOING,
                timestamp = callTime + 1000,
                durationSeconds = 180L, // 3 mins
                matchedContact = contact1
            ),
            TelephonyCallRecord(
                id = 3L,
                number = "+15551234567",
                type = TelephonyCallType.MISSED,
                timestamp = callTime + 2000,
                durationSeconds = 0L,
                matchedContact = contact2
            ),
            TelephonyCallRecord(
                id = 4L,
                number = "+15559876543",
                cachedName = "Unsaved Lead",
                type = TelephonyCallType.INCOMING,
                timestamp = callTime + 3000,
                durationSeconds = 60L, // 1 min
                matchedContact = null
            )
        )

        val summary = CallAnalyticsEngine.computeSummary(logs)

        assertEquals(4, summary.totalCalls)
        assertEquals(2, summary.incomingCount)
        assertEquals(1, summary.outgoingCount)
        assertEquals(1, summary.missedCount)
        assertEquals(360L, summary.totalTalkTimeSeconds) // 120 + 180 + 60
        assertEquals(180L, summary.incomingTalkTimeSeconds) // 120 + 60
        assertEquals(180L, summary.outgoingTalkTimeSeconds) // 180
        assertEquals(120L, summary.averageDurationSeconds) // 360 / 3 connected
        assertEquals(25.0f, summary.missedCallRate, 0.01f) // 1 / 4 = 25%
        assertEquals(14, summary.peakHour)

        // Top callers leaderboard
        assertEquals(3, summary.topCallers.size)
        val topCaller = summary.topCallers.first()
        assertEquals("Priyanshu Sharma", topCaller.name)
        assertEquals(2, topCaller.callCount)
        assertEquals(300L, topCaller.totalDurationSeconds)
        assertEquals("5m 0s", topCaller.durationFormatted)
    }

    // --- CallReminder Entity Tests ---

    @Test
    fun `CallReminder overdue computation works correctly`() {
        val now = System.currentTimeMillis()

        val overdueReminder = CallReminder(
            id = 1L,
            phoneNumber = "+919876543210",
            contactName = "Priyanshu Sharma",
            reminderTimeMillis = now - 60000L, // 1 min ago
            note = "Follow up on Enterprise SDK architecture",
            isCompleted = false
        )
        assertTrue(overdueReminder.isOverdue)

        val completedReminder = overdueReminder.copy(isCompleted = true)
        assertFalse(completedReminder.isOverdue)

        val futureReminder = CallReminder(
            id = 2L,
            phoneNumber = "+15551234567",
            contactName = "Future Contact",
            reminderTimeMillis = now + 3600000L, // 1 hour ahead
            note = "Team sync",
            isCompleted = false
        )
        assertFalse(futureReminder.isOverdue)
    }
}
