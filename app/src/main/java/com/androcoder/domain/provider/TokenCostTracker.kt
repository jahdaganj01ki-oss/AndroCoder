package com.androcoder.domain.provider

import com.androcoder.core.model.Account
import com.androcoder.core.model.ChatMessage
import javax.inject.Inject
import javax.inject.Singleton

/** Accumulates token/cost stats per account+model for the usage dashboard. In-memory (process). */
@Singleton
class TokenCostTracker @Inject constructor() {

    data class Usage(val inputTokens: Long = 0, val outputTokens: Long = 0, val requests: Long = 0)

    private val byKey = HashMap<String, Usage>()

    fun record(providerId: String, model: String, account: Account, input: Int?, output: Int?) {
        val key = "$providerId|$model|${account.id}"
        val cur = byKey[key] ?: Usage()
        byKey[key] = cur.copy(
            inputTokens = cur.inputTokens + (input ?: 0),
            outputTokens = cur.outputTokens + (output ?: 0),
            requests = cur.requests + 1,
        )
    }

    fun snapshot(): Map<String, Usage> = byKey.toMap()

    /** Rough token estimate (~4 chars/token) for context budgeting. */
    fun estimateTokens(messages: List<ChatMessage>): Int =
        messages.sumOf { (it.content.length + 8) / 4 }
}