package com.androcoder.domain.provider

import com.androcoder.core.model.Account
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Wraps a provider and adds failover across multiple accounts: if one account errors with a
 * retryable status (429 / 5xx) or a transport error, the next account is tried automatically.
 */
class FallbackRouter(
    private val providerFor: (String) -> ChatProvider,
    private val accountManager: AccountManager,
) {

    fun stream(
        providerId: String,
        accounts: List<Account>,
        request: ChatRequest,
    ): Flow<ChatChunk> = flow {
        val provider = providerFor(providerId)
        val attempted = HashSet<Long>()

        while (true) {
            val account = accountManager.next(accounts.filter { it.id !in attempted })
                ?: break
            attempted += account.id
            val baseUrl = account.baseUrl?.takeIf { it.isNotBlank() }
                ?: defaultBaseUrl(providerId)

            var failed = false
            var emitted = false
            provider.streamChat(baseUrl, account.apiKey, request).collect { chunk ->
                when (chunk) {
                    is ChatChunk.Error -> {
                        failed = isRetryable(chunk.statusCode)
                        if (!failed) emit(chunk) else accountManager.reportError(account.id, chunk.statusCode)
                    }
                    is ChatChunk.Done -> {
                        accountManager.reportSuccess(account.id)
                        emit(chunk)
                    }
                    else -> {
                        emitted = true
                        emit(chunk)
                    }
                }
            }
            if (!failed) {
                if (!emitted) accountManager.reportSuccess(account.id)
                return@flow
            }
            // else loop to next account
        }
        if (attempted.isEmpty()) {
            emit(ChatChunk.Error("Keine Konten für Provider '$providerId' konfiguriert."))
        } else {
            emit(ChatChunk.Error("Alle Konten fehlgeschlagen (Rate-Limit/Serverfehler)."))
        }
    }

    private fun isRetryable(status: Int?): Boolean =
        status == null || status == 429 || (status in 500..599)

    private fun defaultBaseUrl(providerId: String): String =
        com.androcoder.core.model.Provider.fromId(providerId).defaultBaseUrl
}