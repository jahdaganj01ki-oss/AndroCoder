package com.androcoder

import com.androcoder.core.model.Account
import com.androcoder.domain.provider.AccountManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AccountManagerTest {

    private val manager = AccountManager()

    private fun acc(id: Long, enabled: Boolean = true) =
        Account(id = id, providerId = "openai", label = "a$id", apiKey = "k", enabled = enabled)

    @Test
    fun `round robin cycles through accounts`() {
        val accounts = listOf(acc(1), acc(2))
        val first = manager.next(accounts, now = 0)
        val second = manager.next(accounts, now = 0)
        assertNotNull(first)
        assertNotNull(second)
        assertEquals(false, first?.id == second?.id)
    }

    @Test
    fun `disabled accounts are skipped`() {
        val accounts = listOf(acc(1, enabled = false), acc(2))
        val picked = manager.next(accounts, now = 0)
        assertEquals(2L, picked?.id)
    }

    @Test
    fun `error puts account on cooldown`() {
        val accounts = listOf(acc(1))
        manager.reportError(1, statusCode = 429, now = 1_000)
        val duringCooldown = manager.next(accounts, now = 2_000)
        // falls back to the only enabled account despite cooldown
        assertEquals(1L, duringCooldown?.id)
        assertEquals(59_000L, manager.cooldownRemaining(1, now = 2_000))
    }
}