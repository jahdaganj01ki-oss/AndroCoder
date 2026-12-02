package com.androcoder.core.model

import kotlinx.serialization.Serializable

enum class Role { SYSTEM, USER, ASSISTANT, TOOL }

@Serializable
data class Attachment(
    val name: String,
    val uri: String = "",
    val mimeType: String? = null,
    val textContent: String? = null,
    val imageBase64: String? = null,
)

@Serializable
data class ChatMessage(
    val id: Long = 0,
    val conversationId: Long = 0,
    val role: Role,
    val content: String,
    val model: String? = null,
    val providerId: String? = null,
    val accountId: Long? = null,
    val inputTokens: Int? = null,
    val outputTokens: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val attachments: List<Attachment> = emptyList(),
)

@Serializable
data class Conversation(
    val id: Long = 0,
    val title: String,
    val providerId: String? = null,
    val modelId: String? = null,
    val accountId: Long? = null,
    val projectId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)