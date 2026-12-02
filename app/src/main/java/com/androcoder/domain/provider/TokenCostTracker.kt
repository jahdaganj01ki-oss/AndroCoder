package com.androcoder.domain.provider

import com.androcoder.core.model.Account
import com.androcoder.core.model.ChatMessage
import com.androcoder.data.repository.UsageRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Persistiert Token-/Kosten-Statistiken pro Account+Modell für das Usage-Dashboard. */
@Singleton
class TokenCostTracker @Inject constructor(
    private val usageRepository: UsageRepository,
) {
    suspend fun record(providerId: String, model: String, account: Account, input: Int?, output: Int?) {
        usageRepository.record(providerId, model, account.id, input, output)
    }

    /** Rough token estimate (~4 chars/token) for context budgeting. */
    fun estimateTokens(messages: List<ChatMessage>): Int =
        messages.sumOf { (it.content.length + 8) / 4 }
}