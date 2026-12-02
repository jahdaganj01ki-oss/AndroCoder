package com.androcoder.data.remote

import com.androcoder.core.model.Role
import com.androcoder.core.network.HttpClientProvider
import com.androcoder.data.remote.dto.OAChatRequest
import com.androcoder.data.remote.dto.OAChatResponse
import com.androcoder.data.remote.dto.OARequestMessage
import com.androcoder.domain.provider.ChatChunk
import com.androcoder.domain.provider.ChatProvider
import com.androcoder.domain.provider.ChatRequest
import com.androcoder.domain.provider.ProviderMessage
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.set
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.utils.io.readLine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Works against any OpenAI /v1/chat/completions-compatible endpoint:
 * OpenAI, DeepSeek, OpenRouter, NVIDIA NIM, Kilo Gateway, self-hosted (Ollama/LM Studio).
 */
@Singleton
class OpenAICompatibleProvider @Inject constructor(
    private val httpClientProvider: HttpClientProvider,
) : ChatProvider {

    override val providerId: String = "openai_compatible"

    private val json = Json { ignoreUnknownKeys = true }

    override fun streamChat(
        baseUrl: String,
        apiKey: String,
        request: ChatRequest,
    ): Flow<ChatChunk> = flow {
        val client = httpClientProvider.create()
        try {
            val messages = buildMessages(request)
            val oaRequest = OAChatRequest(
                model = request.model,
                messages = messages,
                stream = true,
                temperature = request.temperature,
                max_tokens = request.maxTokens,
            )

            val response = client.post("$baseUrl/chat/completions") {
                header("Authorization", "Bearer $apiKey")
                contentType(ContentType.Application.Json)
                set(oaRequest)
            }

            if (response.status.value >= 400) {
                val bodyText = response.body<String>()
                emit(ChatChunk.Error("HTTP ${response.status.value}: $bodyText", response.status.value))
                return@flow
            }

            val channel = response.bodyAsChannel()
            while (true) {
                val line = channel.readLine() ?: break
                if (line.isEmpty()) continue
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data == "[DONE]") {
                    emit(ChatChunk.Done(null))
                    break
                }
                val parsed = runCatching { json.decodeFromString<OAChatResponse>(data) }.getOrNull()
                    ?: continue
                val choice = parsed.choices.firstOrNull()
                choice?.delta?.content?.let { emit(ChatChunk.Delta(it)) }
                parsed.usage?.let {
                    emit(ChatChunk.Usage(it.prompt_tokens, it.completion_tokens))
                }
                if (choice?.finish_reason != null) {
                    emit(ChatChunk.Done(choice.finish_reason))
                }
            }
        } catch (t: Throwable) {
            emit(ChatChunk.Error(t.message ?: t::class.simpleName ?: "Unknown error"))
        } finally {
            client.close()
        }
    }

    private fun buildMessages(request: ChatRequest): List<OARequestMessage> {
        val list = mutableListOf<OARequestMessage>()
        request.systemPrompt?.takeIf { it.isNotBlank() }?.let {
            list += OARequestMessage("system", JsonPrimitive(it))
        }
        request.messages.forEach { m -> list += toMessage(m) }
        return list
    }

    private fun toMessage(m: ProviderMessage): OARequestMessage {
        val role = when (m.role) {
            Role.SYSTEM -> "system"
            Role.USER -> "user"
            Role.ASSISTANT -> "assistant"
            Role.TOOL -> "tool"
        }
        val textAttachments = m.attachments.mapNotNull { it.textContent }
        return if (textAttachments.isEmpty()) {
            OARequestMessage(role, JsonPrimitive(m.content))
        } else {
            val content = buildJsonArray {
                addJsonObject { put("type", "text"); put("text", m.content) }
                textAttachments.forEach { t ->
                    addJsonObject { put("type", "text"); put("text", t) }
                }
            }
            OARequestMessage(role, content)
        }
    }
}