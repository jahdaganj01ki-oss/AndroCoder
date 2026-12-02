package com.androcoder.data.db

import com.androcoder.core.crypto.KeystoreCrypto
import com.androcoder.core.model.Account
import com.androcoder.core.model.Attachment
import com.androcoder.core.model.ChatMessage
import com.androcoder.core.model.Conversation
import com.androcoder.core.model.Project
import com.androcoder.core.model.Role
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

object Mappers {
    private val json = Json { ignoreUnknownKeys = true }

    fun AccountEntity.toDomain(crypto: KeystoreCrypto): Account = Account(
        id = id,
        providerId = providerId,
        label = label,
        apiKey = runCatching { crypto.decrypt(apiKeyEnc) }.getOrDefault(""),
        baseUrl = baseUrl,
        defaultModel = defaultModel,
        enabled = enabled,
    )

    fun Account.toEntity(crypto: KeystoreCrypto): AccountEntity = AccountEntity(
        id = id,
        providerId = providerId,
        label = label,
        apiKeyEnc = crypto.encrypt(apiKey),
        baseUrl = baseUrl,
        defaultModel = defaultModel,
        enabled = enabled,
    )

    fun ConversationEntity.toDomain(): Conversation = Conversation(
        id = id, title = title, providerId = providerId, modelId = modelId,
        accountId = accountId, projectId = projectId, createdAt = createdAt, updatedAt = updatedAt,
    )

    fun Conversation.toEntity(): ConversationEntity = ConversationEntity(
        id = id, title = title, providerId = providerId, modelId = modelId,
        accountId = accountId, projectId = projectId, createdAt = createdAt, updatedAt = updatedAt,
    )

    fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
        id = id,
        conversationId = conversationId,
        role = runCatching { Role.valueOf(role) }.getOrDefault(Role.USER),
        content = content,
        model = model,
        providerId = providerId,
        accountId = accountId,
        inputTokens = inputTokens,
        outputTokens = outputTokens,
        createdAt = createdAt,
        attachments = attachmentsJson?.let {
            runCatching { json.decodeFromString(ListSerializer(Attachment.serializer()), it) }.getOrDefault(emptyList())
        } ?: emptyList(),
    )

    fun ChatMessage.toEntity(): MessageEntity = MessageEntity(
        id = id,
        conversationId = conversationId,
        role = role.name,
        content = content,
        model = model,
        providerId = providerId,
        accountId = accountId,
        inputTokens = inputTokens,
        outputTokens = outputTokens,
        createdAt = createdAt,
        attachmentsJson = attachments.takeIf { it.isNotEmpty() }?.let {
            json.encodeToString(ListSerializer(Attachment.serializer()), it)
        },
    )

    fun ProjectEntity.toDomain(): Project = Project(
        id = id, name = name, rootUri = rootUri, createdAt = createdAt,
    )

    fun Project.toEntity(): ProjectEntity = ProjectEntity(
        id = id, name = name, rootUri = rootUri, createdAt = createdAt,
    )
}