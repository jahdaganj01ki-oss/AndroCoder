package com.androcoder.core.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

class HttpStatusException(val code: Int, message: String) : IOException(message)

/**
 * Minimal SSE-over-HTTP client using OkHttp. Emits the payload of each `data:` line (already
 * trimmed). Throws IOException carrying the HTTP status/message on non-2xx responses; callers
 * translate that into a ChatChunk.Error.
 */
@Singleton
class SseClient @Inject constructor() {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    fun streamDataLines(
        url: String,
        headers: Map<String, String>,
        jsonBody: String,
    ): Flow<String> = flow {
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) -> builder.header(k, v) }
        builder.post(jsonBody.toRequestBody(jsonMedia))
        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val err = response.body?.string()?.take(500) ?: ""
                throw HttpStatusException(response.code, "HTTP ${response.code}: $err")
            }
            val source = response.body?.source() ?: throw IOException("Leerer Response-Body")
            while (true) {
                val line = source.readUtf8Line() ?: break
                if (line.isEmpty()) continue
                if (line.startsWith("data:")) {
                    emit(line.removePrefix("data:").trim())
                }
            }
        }
    }
}