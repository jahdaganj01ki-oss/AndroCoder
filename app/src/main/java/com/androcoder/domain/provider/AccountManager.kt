package com.androcoder.domain.provider

import com.androcoder.core.model.Account
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Picks the next usable account for a provider using round-robin with cooldown on errors.
 * Rotation state is kept in-memory (per process).
 */
@Singleton
class AccountManager @Inject constructor() {

    private val cursors = HashMap<String, Int>() // providerId -> last index
    private val cooldowns = HashMap<Long, Long>() // accountId -> epoch ms until which it is skipped

    fun next(accounts: List<Account>, now: Long = System.currentTimeMillis()): Account? {
        val usable = accounts.filter { it.enabled && (cooldowns[it.id] ?: 0L) <= now }
        if (usable.isEmpty()) {
            // fall back to any enabled account if all are cooling down
            return accounts.firstOrNull { it.enabled }
        }
        val providerKey = usable.first().providerId
        val idx = ((cursors[providerKey] ?: -1) + 1) % usable.size
        cursors[providerKey] = idx
        return usable[idx]
    }

    fun reportSuccess(accountId: Long) {
        cooldowns.remove(accountId)
    }

    fun reportError(accountId: Long, statusCode: Int?, now: Long = System.currentTimeMillis()) {
        // Rate limit / server errors -> longer cooldown; client errors -> short.
        val duration = when (statusCode) {
            429 -> 60_000L
            in 500..599 -> 30_000L
            else -> 5_000L
        }
        cooldowns[accountId] = now + duration
    }

    fun cooldownRemaining(accountId: Long, now: Long = System.currentTimeMillis()): Long =
        ((cooldowns[accountId] ?: 0L) - now).coerceAtLeast(0L)
}