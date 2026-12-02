package com.androcoder.data.remote

import com.androcoder.core.model.Role
import com.androcoder.core.network.HttpStatusException
import com.androcoder.core.network.SseClient
import com.androcoder.domain.provider.ChatChunk
import com.androcoder.domain.provider.ChatProvider
import com.androcoder.domain.provider.ChatRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import javax.inject.Inject
import javax.inject.Singleton

/** Native Anthropic Messages API with SSE streaming. */
@Singleton
class AnthropicProvider @Inject constructor(
    private val sse: SseClient,
) : ChatProvider {

    override val providerId: String = "anthropic"
    private val json = Json { ignoreUnknownKeys = true }

    override fun streamChat(
        baseUrl: String,
        apiKey: String,
        request: ChatRequest,
    ): Flow<ChatChunk> = flow {
        try {
            val body = buildJsonObject {
                put("model", request.model)
                put("max_tokens", request.maxTokens ?: 4096)
                put("stream", true)
                put("temperature", request.temperature)
                request.systemPrompt?.takeIf { it.isNotBlank() }?.let { put("system", it) }
                put("messages", buildJsonArray {
                    request.messages.filter { it.role != Role.SYSTEM }.forEach { m ->
                        add(buildJsonObject {
                            put("role", if (m.role == Role.ASSISTANT) "assistant" else "user")
                            val parts = buildJsonArray {
                                add(buildJsonObject {
                                    put("type", "text")
                                    put("text", m.content)
                                })
                                m.attachments.mapNotNull { it.imageBase64 }.forEach { b64 ->
                                    add(buildJsonObject {
                                        put("type", "image")
                                        putJsonObject("source") {
                                            put("type", "base64")
                                            put("media_type", "image/jpeg")
                                            put("data", b64)
                                        }
                                    })
                                }
                            }
                            put("content", parts)
                        })
                    }
                })
            }.toString()

            sse.streamDataLines(
                url = "$baseUrl/messages",
                headers = mapOf("x-api-key" to apiKey, "anthropic-version" to "2023-06-01"),
                jsonBody = body,
            ).collect { data ->
                val obj = runCatching { json.parseToJsonElement(data) as JsonObject }.getOrNull()
                    ?: return@collect
                when ((obj["type"] as? JsonPrimitive)?.content) {
                    "content_block_delta" -> {
                        val text = (obj["delta"] as? JsonObject)?.get("text")?.let { it as? JsonPrimitive }?.content
                        if (text != null) emit(ChatChunk.Delta(text))
                    }
                    "message_delta" -> {
                        val out = (obj["usage"] as? JsonObject)?.get("output_tokens")?.let { it as? JsonPrimitive }?.content?.toIntOrNull()
                        emit(ChatChunk.Usage(null, out))
                    }
                    "message_stop" -> emit(ChatChunk.Done("stop"))
                    "error" -> emit(ChatChunk.Error(data.take(500)))
                }
            }
        } catch (e: HttpStatusException) {
            emit(ChatChunk.Error(e.message ?: "HTTP-Fehler", e.code))
        } catch (t: Throwable) {
            emit(ChatChunk.Error(t.message ?: "Anthropic-Fehler"))
        }
    }
}