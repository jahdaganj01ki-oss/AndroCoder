package com.androcoder.data.remote

import com.androcoder.core.model.Role
import com.androcoder.core.network.HttpClientProvider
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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import javax.inject.Inject
import javax.inject.Singleton

/** Native Anthropic Messages API with SSE streaming. */
@Singleton
class AnthropicProvider @Inject constructor(
    private val httpClientProvider: HttpClientProvider,
) : ChatProvider {

    override val providerId: String = "anthropic"
    private val json = Json { ignoreUnknownKeys = true }

    override fun streamChat(
        baseUrl: String,
        apiKey: String,
        request: ChatRequest,
    ): Flow<ChatChunk> = flow {
        val client = httpClientProvider.create()
        try {
            val body = buildJsonObject {
                put("model", request.model)
                put("max_tokens", request.maxTokens ?: 4096)
                put("stream", true)
                put("temperature", request.temperature)
                request.systemPrompt?.takeIf { it.isNotBlank() }?.let { put("system", it) }
                val arr = kotlinx.serialization.json.buildJsonArray {
                    request.messages.filter { it.role != Role.SYSTEM }.forEach { m ->
                        add(
                            buildJsonObject {
                                put("role", if (m.role == Role.ASSISTANT) "assistant" else "user")
                                putJsonObject("content") {
                                    put("type", "text")
                                    put("text", m.content)
                                }
                            },
                        )
                    }
                }
                put("messages", arr)
            }

            val response = client.post("$baseUrl/messages") {
                header("x-api-key", apiKey)
                header("anthropic-version", "2023-06-01")
                contentType(ContentType.Application.Json)
                set(body.toString())
            }

            if (response.status.value >= 400) {
                emit(ChatChunk.Error("HTTP ${response.status.value}: ${response.body<String>()}".take(500), response.status.value))
                return@flow
            }

            val channel = response.bodyAsChannel()
            while (true) {
                val line = channel.readLine() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                val obj = runCatching { json.parseToJsonElement(data).let { it as kotlinx.serialization.json.JsonObject } }.getOrNull() ?: continue
                when (obj["type"]?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }) {
                    "content_block_delta" -> {
                        val delta = obj["delta"] as? kotlinx.serialization.json.JsonObject
                        val text = (delta?.get("text") as? kotlinx.serialization.json.JsonPrimitive)?.content
                        if (text != null) emit(ChatChunk.Delta(text))
                    }
                    "message_delta" -> {
                        val usage = obj["usage"] as? kotlinx.serialization.json.JsonObject
                        val out = (usage?.get("output_tokens") as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull()
                        emit(ChatChunk.Usage(null, out))
                    }
                    "message_stop" -> emit(ChatChunk.Done("stop"))
                    "error" -> emit(ChatChunk.Error(data.take(500)))
                }
            }
        } catch (t: Throwable) {
            emit(ChatChunk.Error(t.message ?: "Anthropic error"))
        } finally {
            client.close()
        }
    }
}