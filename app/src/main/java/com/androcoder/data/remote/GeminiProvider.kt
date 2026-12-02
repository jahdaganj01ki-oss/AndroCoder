package com.androcoder.data.remote

import com.androcoder.core.model.Role
import com.androcoder.core.network.HttpClientProvider
import com.androcoder.domain.provider.ChatChunk
import com.androcoder.domain.provider.ChatProvider
import com.androcoder.domain.provider.ChatRequest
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
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import javax.inject.Inject
import javax.inject.Singleton

/** Native Google Gemini generateContent API with SSE streaming (alt=sse). */
@Singleton
class GeminiProvider @Inject constructor(
    private val httpClientProvider: HttpClientProvider,
) : ChatProvider {

    override val providerId: String = "gemini"
    private val json = Json { ignoreUnknownKeys = true }

    override fun streamChat(
        baseUrl: String,
        apiKey: String,
        request: ChatRequest,
    ): Flow<ChatChunk> = flow {
        val client = httpClientProvider.create()
        try {
            val body = buildJsonObject {
                request.systemPrompt?.takeIf { it.isNotBlank() }?.let {
                    putJsonObject("systemInstruction") { putJsonObject("parts") { add(buildJsonObject { put("text", it) }) } }
                }
                put("contents", buildJsonArray {
                    request.messages.filter { it.role != Role.SYSTEM }.forEach { m ->
                        add(buildJsonObject {
                            put("role", if (m.role == Role.ASSISTANT) "model" else "user")
                            putJsonObject("parts") { add(buildJsonObject { put("text", m.content) }) }
                        })
                    }
                })
                putJsonObject("generationConfig") {
                    put("temperature", request.temperature)
                    request.maxTokens?.let { put("maxOutputTokens", it) }
                }
            }

            val url = "$baseUrl/models/${request.model}:streamGenerateContent?alt=sse"
            val response = client.post(url) {
                header("x-goog-api-key", apiKey)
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
                val obj = runCatching {
                    json.parseToJsonElement(data) as kotlinx.serialization.json.JsonObject
                }.getOrNull() ?: continue
                val candidates = obj["candidates"] as? kotlinx.serialization.json.JsonArray
                val parts = candidates?.firstOrNull()
                    ?.let { it as? kotlinx.serialization.json.JsonObject }
                    ?.get("content")?.let { it as? kotlinx.serialization.json.JsonObject }
                    ?.get("parts") as? kotlinx.serialization.json.JsonArray
                parts?.forEach { p ->
                    val text = (p as? kotlinx.serialization.json.JsonObject)
                        ?.get("text")?.let { it as? kotlinx.serialization.json.JsonPrimitive }?.content
                    if (text != null) emit(ChatChunk.Delta(text))
                }
                val usage = obj["usageMetadata"] as? kotlinx.serialization.json.JsonObject
                if (usage != null) {
                    val inTok = (usage["promptTokenCount"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull()
                    val outTok = (usage["candidatesTokenCount"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull()
                    emit(ChatChunk.Usage(inTok, outTok))
                }
            }
            emit(ChatChunk.Done("stop"))
        } catch (t: Throwable) {
            emit(ChatChunk.Error(t.message ?: "Gemini error"))
        } finally {
            client.close()
        }
    }
}