package com.androcoder.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class OARequestMessage(
    val role: String,
    val content: JsonElement,
)

@Serializable
data class OAChatRequest(
    val model: String,
    val messages: List<OARequestMessage>,
    val stream: Boolean = true,
    val temperature: Double? = null,
    val max_tokens: Int? = null,
)

@Serializable
data class OAChatResponse(
    val choices: List<OAChoice> = emptyList(),
    val usage: OAUsage? = null,
)

@Serializable
data class OAChoice(
    val delta: OADelta? = null,
    val message: OAMessage? = null,
    val finish_reason: String? = null,
)

@Serializable
data class OADelta(
    val role: String? = null,
    val content: String? = null,
)

@Serializable
data class OAMessage(
    val role: String? = null,
    val content: String? = null,
)

@Serializable
data class OAUsage(
    val prompt_tokens: Int? = null,
    val completion_tokens: Int? = null,
    val total_tokens: Int? = null,
)

@Serializable
data class OAError(
    val error: OADetail? = null,
)

@Serializable
data class OADetail(
    val message: String? = null,
    val type: String? = null,
)