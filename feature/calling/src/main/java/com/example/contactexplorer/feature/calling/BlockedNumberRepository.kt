/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.BlockedNumberContract
import com.example.contactexplorer.data.BlockedNumber
import com.example.contactexplorer.data.ExplorerDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Enterprise Call Blocking & Anti-Spam Repository.
 * Synchronizes blocked numbers with Room local database and Android BlockedNumberContract (when permitted).
 */
class BlockedNumberRepository(private val context: Context) {

    private val dao = ExplorerDatabase.get(context).explorerDao()

    val blockedNumbers: Flow<List<BlockedNumber>> = dao.observeBlockedNumbers()

    /**
     * Normalizes a phone number for comparison (retains digits and leading '+').
     */
    fun normalize(number: String): String {
        val trimmed = number.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (hasPlus) "+$digits" else digits
    }

    /**
     * Checks if a phone number is blocked, checking both local Room database and Android OS BlockedNumberContract.
     */
    suspend fun isBlocked(number: String): Boolean = withContext(Dispatchers.IO) {
        val clean = normalize(number)
        if (clean.isBlank()) return@withContext false

        // 1. Direct exact normalized match in Room
        if (dao.isBlockedSync(clean)) return@withContext true

        // 2. Suffix matching (e.g. +91 9876543210 vs 9876543210)
        val digitsOnly = number.filter { it.isDigit() }
        if (digitsOnly.length >= 7) {
            val allBlocked = dao.getBlockedNumbersSync()
            val matched = allBlocked.any { blocked ->
                val bDigits = blocked.number.filter { it.isDigit() }
                bDigits.isNotEmpty() && (digitsOnly.endsWith(bDigits) || bDigits.endsWith(digitsOnly))
            }
            if (matched) return@withContext true
        }

        // 3. Android System BlockedNumberContract (if default dialer / permitted)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                if (BlockedNumberContract.canCurrentUserBlockNumbers(context)) {
                    return@withContext BlockedNumberContract.isBlocked(context, number)
                }
            }
        }

        false
    }

    /**
     * Blocks a phone number, storing it in the local Room vault and system provider if available.
     */
    suspend fun blockNumber(
        number: String,
        label: String = "",
        reason: String = "Blocked by user"
    ): Long = withContext(Dispatchers.IO) {
        val clean = normalize(number)
        val entry = BlockedNumber(
            number = number.trim(),
            normalizedNumber = clean,
            label = label.trim(),
            reason = reason,
            blockedAt = System.currentTimeMillis()
        )
        val id = dao.blockNumber(entry)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                if (BlockedNumberContract.canCurrentUserBlockNumbers(context)) {
                    val values = ContentValues().apply {
                        put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number.trim())
                    }
                    context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, values)
                }
            }
        }

        id
    }

    /**
     * Unblocks a phone number by its normalized number.
     */
    suspend fun unblockNumber(number: String) = withContext(Dispatchers.IO) {
        val clean = normalize(number)
        dao.unblockByNormalizedNumber(clean)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                if (BlockedNumberContract.canCurrentUserBlockNumbers(context)) {
                    BlockedNumberContract.unblock(context, number)
                }
            }
        }
    }

    /**
     * Unblocks a phone number by its local database ID.
     */
    suspend fun unblockById(id: Long, number: String? = null) = withContext(Dispatchers.IO) {
        dao.unblockById(id)

        if (number != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                if (BlockedNumberContract.canCurrentUserBlockNumbers(context)) {
                    BlockedNumberContract.unblock(context, number)
                }
            }
        }
    }
}
