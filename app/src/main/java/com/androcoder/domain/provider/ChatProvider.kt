package com.androcoder.domain.provider

import com.androcoder.core.model.Attachment
import com.androcoder.core.model.Role
import kotlinx.coroutines.flow.Flow

/** A single streamed update from a provider. */
sealed interface ChatChunk {
    data class Delta(val text: String) : ChatChunk
    data class Usage(val inputTokens: Int?, val outputTokens: Int?) : ChatChunk
    data class Done(val finishReason: String?) : ChatChunk
    data class Error(val message: String, val statusCode: Int? = null) : ChatChunk
}

data class ProviderMessage(
    val role: Role,
    val content: String,
    val attachments: List<Attachment> = emptyList(),
)

data class ChatRequest(
    val model: String,
    val messages: List<ProviderMessage>,
    val temperature: Double = 0.7,
    val maxTokens: Int? = null,
    val systemPrompt: String? = null,
)

/** Abstraction every provider implements. Streaming is exposed as a cold Flow. */
interface ChatProvider {
    val providerId: String
    fun streamChat(
        baseUrl: String,
        apiKey: String,
        request: ChatRequest,
    ): Flow<ChatChunk>
}