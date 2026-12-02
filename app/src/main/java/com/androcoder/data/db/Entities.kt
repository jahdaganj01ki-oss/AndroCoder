package com.androcoder.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: String,
    val label: String,
    val apiKeyEnc: String,
    val baseUrl: String?,
    val defaultModel: String?,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val providerId: String?,
    val modelId: String?,
    val accountId: Long?,
    val projectId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String,
    val content: String,
    val model: String?,
    val providerId: String?,
    val accountId: Long?,
    val inputTokens: Int?,
    val outputTokens: Int?,
    val createdAt: Long = System.currentTimeMillis(),
    val attachmentsJson: String? = null,
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rootUri: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "usage")
data class UsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: String,
    val model: String,
    val accountId: Long,
    var inputTokens: Long = 0,
    var outputTokens: Long = 0,
    var requests: Long = 0,
    val lastUpdated: Long = System.currentTimeMillis(),
)