package com.androcoder.data.repository

import com.androcoder.core.model.ChatMessage
import com.androcoder.core.model.Conversation
import com.androcoder.core.model.Role
import com.androcoder.data.db.ConversationDao
import com.androcoder.data.db.Mappers.toDomain
import com.androcoder.data.db.Mappers.toEntity
import com.androcoder.data.db.MessageDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
) {
    fun observeConversations(): Flow<List<Conversation>> =
        conversationDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeMessages(conversationId: Long): Flow<List<ChatMessage>> =
        messageDao.observeForConversation(conversationId).map { list -> list.map { it.toDomain() } }

    suspend fun getConversation(id: Long): Conversation? = conversationDao.getById(id)?.toDomain()

    suspend fun createConversation(
        title: String,
        providerId: String?,
        modelId: String?,
        accountId: Long?,
        projectId: Long? = null,
    ): Long =
        conversationDao.insert(
            Conversation(
                title = title,
                providerId = providerId,
                modelId = modelId,
                accountId = accountId,
                projectId = projectId,
            ).toEntity(),
        )

    suspend fun updateConversation(conversation: Conversation) = conversationDao.update(conversation.toEntity())

    suspend fun setProject(conversationId: Long, projectId: Long?) =
        conversationDao.setProject(conversationId, projectId)

    suspend fun deleteConversation(id: Long) {
        conversationDao.deleteMessages(id)
        conversationDao.delete(id)
    }

    suspend fun addMessage(message: ChatMessage): Long = messageDao.insert(message.toEntity())

    suspend fun updateMessageContent(id: Long, content: String) = messageDao.updateContent(id, content)

    suspend fun getMessages(conversationId: Long): List<ChatMessage> =
        messageDao.getForConversation(conversationId).map { it.toDomain() }

    /** Exportiert eine Konversation als Markdown (für Share/Backup). */
    suspend fun exportConversation(conversationId: Long): String {
        val conv = getConversation(conversationId)
        val msgs = getMessages(conversationId)
        return buildString {
            append("# ").append(conv?.title ?: "Chat").append('\n')
            append("_Export: ").append(java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.GERMANY).format(java.util.Date())).append("_\n\n")
            msgs.forEach { m ->
                val who = if (m.role == Role.USER) "**Du**" else "**AndroCoder**"
                append("## ").append(who)
                if (m.model != null) append(" (`").append(m.model).append("`)")
                append('\n')
                append(m.attachments.joinToString("\n") { "> 📎 ${it.name}" }).append('\n')
                append(m.content).append("\n\n")
            }
        }
    }

    suspend fun addUserMessage(
        conversationId: Long,
        text: String,
        attachments: List<com.androcoder.core.model.Attachment> = emptyList(),
    ): Long = addMessage(
        ChatMessage(
            conversationId = conversationId,
            role = Role.USER,
            content = text,
            attachments = attachments,
        ),
    )
}