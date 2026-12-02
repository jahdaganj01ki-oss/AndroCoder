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

/** Native Google Gemini generateContent API with SSE streaming (alt=sse). */
@Singleton
class GeminiProvider @Inject constructor(
    private val sse: SseClient,
) : ChatProvider {

    override val providerId: String = "gemini"
    private val json = Json { ignoreUnknownKeys = true }

    override fun streamChat(
        baseUrl: String,
        apiKey: String,
        request: ChatRequest,
    ): Flow<ChatChunk> = flow {
        try {
            val body = buildJsonObject {
                request.systemPrompt?.takeIf { it.isNotBlank() }?.let { sp ->
                    putJsonObject("systemInstruction") {
                        put("parts", buildJsonArray { add(buildJsonObject { put("text", sp) }) })
                    }
                }
                put("contents", buildJsonArray {
                    request.messages.filter { it.role != Role.SYSTEM }.forEach { m ->
                        add(buildJsonObject {
                            put("role", if (m.role == Role.ASSISTANT) "model" else "user")
                            put("parts", buildJsonArray {
                                add(buildJsonObject { put("text", m.content) })
                                m.attachments.mapNotNull { it.imageBase64 }.forEach { b64 ->
                                    add(buildJsonObject {
                                        putJsonObject("inline_data") {
                                            put("mime_type", "image/jpeg")
                                            put("data", b64)
                                        }
                                    })
                                }
                            })
                        })
                    }
                })
                putJsonObject("generationConfig") {
                    put("temperature", request.temperature)
                    request.maxTokens?.let { put("maxOutputTokens", it) }
                }
            }.toString()

            val url = "$baseUrl/models/${request.model}:streamGenerateContent?alt=sse"
            sse.streamDataLines(
                url = url,
                headers = mapOf("x-goog-api-key" to apiKey),
                jsonBody = body,
            ).collect { data ->
                val obj = runCatching { json.parseToJsonElement(data) as JsonObject }.getOrNull()
                    ?: return@collect
                val parts = (obj["candidates"] as? JsonArray)?.firstOrNull()
                    ?.let { it as? JsonObject }
                    ?.get("content")?.let { it as? JsonObject }
                    ?.get("parts") as? JsonArray
                parts?.forEach { p ->
                    val text = (p as? JsonObject)?.get("text")?.let { it as? JsonPrimitive }?.content
                    if (text != null) emit(ChatChunk.Delta(text))
                }
                (obj["usageMetadata"] as? JsonObject)?.let { usage ->
                    val inTok = (usage["promptTokenCount"] as? JsonPrimitive)?.content?.toIntOrNull()
                    val outTok = (usage["candidatesTokenCount"] as? JsonPrimitive)?.content?.toIntOrNull()
                    emit(ChatChunk.Usage(inTok, outTok))
                }
            }
            emit(ChatChunk.Done("stop"))
        } catch (e: HttpStatusException) {
            emit(ChatChunk.Error(e.message ?: "HTTP-Fehler", e.code))
        } catch (t: Throwable) {
            emit(ChatChunk.Error(t.message ?: "Gemini-Fehler"))
        }
    }
}