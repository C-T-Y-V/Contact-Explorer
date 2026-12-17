/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.contactexplorer.feature.calling.CallAnalyticsEngine
import com.example.contactexplorer.feature.calling.TelephonyCallRecord
import com.example.contactexplorer.feature.calling.TopCallerStat
import java.util.Locale

private enum class AnalyticsPeriod(val label: String, val days: Int) {
    ALL("All Time", 0),
    LAST_7_DAYS("Last 7 Days", 7),
    LAST_30_DAYS("Last 30 Days", 30)
}

/**
 * Enterprise Call Analytics & Intelligence Dashboard.
 * Visualizes telephony volume, talk duration, peak calling windows, and top relationships.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallAnalyticsScreen(
    callLogs: List<TelephonyCallRecord>,
    onCallNumber: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedPeriod by rememberSaveable { mutableStateOf(AnalyticsPeriod.ALL) }

    val filteredLogs = remember(callLogs, selectedPeriod) {
        if (selectedPeriod == AnalyticsPeriod.ALL) {
            callLogs
        } else {
            val cutoff = System.currentTimeMillis() - (selectedPeriod.days * 24 * 60 * 60 * 1000L)
            callLogs.filter { it.timestamp >= cutoff }
        }
    }

    val summary = remember(filteredLogs) {
        CallAnalyticsEngine.computeSummary(filteredLogs)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Call Analytics") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine("📊 Contact Explorer Telephony Analytics Report")
                                appendLine("Period: ${selectedPeriod.label}")
                                appendLine("----------------------------------------")
                                appendLine("Total Calls: ${summary.totalCalls}")
                                appendLine("Total Talk Time: ${summary.totalTalkTimeFormatted}")
                                appendLine("Outgoing: ${summary.outgoingCount} (${summary.outgoingTalkTimeFormatted})")
                                appendLine("Incoming: ${summary.incomingCount} (${summary.incomingTalkTimeFormatted})")
                                appendLine("Missed Calls: ${summary.missedCount} (${String.format(Locale.US, "%.1f", summary.missedCallRate)}%)")
                                appendLine("Avg Duration: ${summary.averageDurationFormatted}")
                                appendLine("Peak Calling Window: ${summary.peakHourLabel}")
                                if (summary.topCallers.isNotEmpty()) {
                                    appendLine("\n🏆 Top Contacts:")
                                    summary.topCallers.forEachIndexed { i, c ->
                                        appendLine("${i + 1}. ${c.name} - ${c.callCount} calls (${c.durationFormatted})")
                                    }
                                }
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Telephony Analytics Report")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Analytics Summary"))
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Report")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Period Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(AnalyticsPeriod.entries) { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period.label) }
                    )
                }
            }

            // Top Summary Cards (2x2 Grid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnalyticsKpiCard(
                    title = "Total Talk Time",
                    value = summary.totalTalkTimeFormatted,
                    subtitle = "${summary.outgoingTalkTimeFormatted} out • ${summary.incomingTalkTimeFormatted} in",
                    icon = Icons.Default.Timer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                AnalyticsKpiCard(
                    title = "Total Calls",
                    value = "${summary.totalCalls}",
                    subtitle = "${summary.outgoingCount} out • ${summary.incomingCount} in",
                    icon = Icons.Default.Phone,
                    iconTint = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnalyticsKpiCard(
                    title = "Missed Call Rate",
                    value = String.format(Locale.US, "%.1f%%", summary.missedCallRate),
                    subtitle = "${summary.missedCount} missed/rejected",
                    icon = Icons.AutoMirrored.Filled.CallMissed,
                    iconTint = Color(0xFFEF4444),
                    modifier = Modifier.weight(1f)
                )

                AnalyticsKpiCard(
                    title = "Avg Call Duration",
                    value = summary.averageDurationFormatted,
                    subtitle = "Peak: ${summary.peakHourLabel}",
                    icon = Icons.Default.Schedule,
                    iconTint = Color(0xFF10B981),
                    modifier = Modifier.weight(1f)
                )
            }

            // Call Distribution Proportion Bar
            if (summary.totalCalls > 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Call Distribution Ratio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        // Segmented Multi-Color Progress Bar
                        val outRatio = summary.outgoingCount.toFloat() / summary.totalCalls
                        val inRatio = summary.incomingCount.toFloat() / summary.totalCalls
                        val missRatio = summary.missedCount.toFloat() / summary.totalCalls

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF334155))
                        ) {
                            if (outRatio > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(outRatio)
                                        .fillMaxSize()
                                        .background(Color(0xFF38BDF8))
                                )
                            }
                            if (inRatio > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(inRatio)
                                        .fillMaxSize()
                                        .background(Color(0xFF10B981))
                                )
                            }
                            if (missRatio > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(missRatio)
                                        .fillMaxSize()
                                        .background(Color(0xFFEF4444))
                                )
                            }
                        }

                        // Legend Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DistributionLegendItem(
                                color = Color(0xFF38BDF8),
                                label = "Outgoing (${summary.outgoingCount})"
                            )
                            DistributionLegendItem(
                                color = Color(0xFF10B981),
                                label = "Incoming (${summary.incomingCount})"
                            )
                            DistributionLegendItem(
                                color = Color(0xFFEF4444),
                                label = "Missed (${summary.missedCount})"
                            )
                        }
                    }
                }
            }

            // 24-Hour Peak Calling Window Bar Chart
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Calling Activity by Hour",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Peak: ${summary.peakHourLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val maxCalls = summary.hourlyDistribution.maxOrNull()?.coerceAtLeast(1) ?: 1

                    // 24 Bars Visualizer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        summary.hourlyDistribution.forEachIndexed { hour, count ->
                            val heightFraction = (count.toFloat() / maxCalls).coerceIn(0.08f, 1f)
                            val isPeak = hour == summary.peakHour && count > 0

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                verticalArrangement = Arrangement.Bottom,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxSize(fraction = heightFraction)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(
                                            if (isPeak) Color(0xFF38BDF8)
                                            else if (count > 0) Color(0xFF64748B)
                                            else Color(0xFF1E293B)
                                        )
                                )
                            }
                        }
                    }

                    // Hour Labels
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("12 AM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                        Text("6 AM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                        Text("12 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                        Text("6 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                        Text("11 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                    }
                }
            }

            // Top Contact Interactions Leaderboard
            if (summary.topCallers.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Top Contact Interactions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        summary.topCallers.forEachIndexed { rank, caller ->
                            TopCallerItem(
                                rank = rank + 1,
                                stat = caller,
                                onCall = { onCallNumber(caller.number) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DistributionLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TopCallerItem(
    rank: Int,
    stat: TopCallerStat,
    onCall: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (rank == 1) Color(0xFFFBBF24).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (rank == 1) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stat.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${stat.callCount} calls • ${stat.durationFormatted}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(
            onClick = onCall,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "Call ${stat.name}",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
