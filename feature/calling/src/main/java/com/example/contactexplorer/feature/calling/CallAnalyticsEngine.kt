/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import java.util.Calendar
import java.util.Locale

/**
 * Top contact interaction metrics.
 */
data class TopCallerStat(
    val name: String,
    val number: String,
    val callCount: Int,
    val totalDurationSeconds: Long,
    val isSavedContact: Boolean
) {
    val durationFormatted: String
        get() {
            val mins = totalDurationSeconds / 60
            val hours = mins / 60
            val remMins = mins % 60
            val secs = totalDurationSeconds % 60
            return when {
                hours > 0 -> "${hours}h ${remMins}m"
                mins > 0 -> "${mins}m ${secs}s"
                else -> "${secs}s"
            }
        }
}

/**
 * Enterprise Call Analytics Summary Data Model.
 */
data class CallAnalyticsSummary(
    val totalCalls: Int,
    val incomingCount: Int,
    val outgoingCount: Int,
    val missedCount: Int,
    val totalTalkTimeSeconds: Long,
    val incomingTalkTimeSeconds: Long,
    val outgoingTalkTimeSeconds: Long,
    val averageDurationSeconds: Long,
    val missedCallRate: Float, // 0.0 to 100.0%
    val hourlyDistribution: IntArray, // 24 hours
    val peakHour: Int, // 0..23
    val topCallers: List<TopCallerStat>
) {
    val totalTalkTimeFormatted: String
        get() = formatDuration(totalTalkTimeSeconds)

    val incomingTalkTimeFormatted: String
        get() = formatDuration(incomingTalkTimeSeconds)

    val outgoingTalkTimeFormatted: String
        get() = formatDuration(outgoingTalkTimeSeconds)

    val averageDurationFormatted: String
        get() = formatDuration(averageDurationSeconds)

    val peakHourLabel: String
        get() {
            val next = (peakHour + 1) % 24
            return String.format(Locale.US, "%02d:00 – %02d:00", peakHour, next)
        }

    private fun formatDuration(seconds: Long): String {
        val mins = seconds / 60
        val hours = mins / 60
        val remMins = mins % 60
        val remSecs = seconds % 60
        return when {
            hours > 0 -> "${hours}h ${remMins}m"
            mins > 0 -> "${mins}m ${remSecs}s"
            else -> "${remSecs}s"
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as CallAnalyticsSummary

        if (totalCalls != other.totalCalls) return false
        if (incomingCount != other.incomingCount) return false
        if (outgoingCount != other.outgoingCount) return false
        if (missedCount != other.missedCount) return false
        if (totalTalkTimeSeconds != other.totalTalkTimeSeconds) return false
        if (!hourlyDistribution.contentEquals(other.hourlyDistribution)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = totalCalls
        result = 31 * result + incomingCount
        result = 31 * result + outgoingCount
        result = 31 * result + missedCount
        result = 31 * result + totalTalkTimeSeconds.hashCode()
        result = 31 * result + hourlyDistribution.contentHashCode()
        return result
    }
}

/**
 * Enterprise Call Analytics Aggregation Engine.
 * Translates device telephony call logs into high-fidelity behavioral metrics and charts.
 */
object CallAnalyticsEngine {

    fun computeSummary(logs: List<TelephonyCallRecord>): CallAnalyticsSummary {
        if (logs.isEmpty()) {
            return CallAnalyticsSummary(
                totalCalls = 0,
                incomingCount = 0,
                outgoingCount = 0,
                missedCount = 0,
                totalTalkTimeSeconds = 0L,
                incomingTalkTimeSeconds = 0L,
                outgoingTalkTimeSeconds = 0L,
                averageDurationSeconds = 0L,
                missedCallRate = 0f,
                hourlyDistribution = IntArray(24),
                peakHour = 12,
                topCallers = emptyList()
            )
        }

        var incoming = 0
        var outgoing = 0
        var missed = 0
        var inDuration = 0L
        var outDuration = 0L

        val hourly = IntArray(24)
        val calendar = Calendar.getInstance()

        logs.forEach { log ->
            when (log.type) {
                TelephonyCallType.INCOMING -> {
                    incoming++
                    inDuration += log.durationSeconds
                }
                TelephonyCallType.OUTGOING -> {
                    outgoing++
                    outDuration += log.durationSeconds
                }
                TelephonyCallType.MISSED, TelephonyCallType.REJECTED -> {
                    missed++
                }
                else -> {
                    if (log.durationSeconds > 0) inDuration += log.durationSeconds
                }
            }

            if (log.timestamp > 0) {
                calendar.timeInMillis = log.timestamp
                val hour = calendar.get(Calendar.HOUR_OF_DAY)
                if (hour in 0..23) {
                    hourly[hour]++
                }
            }
        }

        val totalCalls = logs.size
        val totalTalkTime = inDuration + outDuration
        val connectedCalls = incoming + outgoing
        val avgDuration = if (connectedCalls > 0) totalTalkTime / connectedCalls else 0L
        val missedRate = if (totalCalls > 0) (missed.toFloat() / totalCalls) * 100f else 0f

        var maxHourIndex = 12
        var maxHourCount = -1
        for (i in 0..23) {
            if (hourly[i] > maxHourCount) {
                maxHourCount = hourly[i]
                maxHourIndex = i
            }
        }

        // Top 5 most active contacts
        val groupedByNumber = logs.groupBy { it.number.ifBlank { it.displayName } }
        val topCallers = groupedByNumber.map { (num, list) ->
            val first = list.first()
            TopCallerStat(
                name = first.displayName,
                number = first.number,
                callCount = list.size,
                totalDurationSeconds = list.sumOf { it.durationSeconds },
                isSavedContact = first.isSavedContact
            )
        }.sortedByDescending { it.callCount * 1000 + it.totalDurationSeconds }
            .take(5)

        return CallAnalyticsSummary(
            totalCalls = totalCalls,
            incomingCount = incoming,
            outgoingCount = outgoing,
            missedCount = missed,
            totalTalkTimeSeconds = totalTalkTime,
            incomingTalkTimeSeconds = inDuration,
            outgoingTalkTimeSeconds = outDuration,
            averageDurationSeconds = avgDuration,
            missedCallRate = missedRate,
            hourlyDistribution = hourly,
            peakHour = maxHourIndex,
            topCallers = topCallers
        )
    }
}
