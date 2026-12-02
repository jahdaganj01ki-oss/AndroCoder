package com.androcoder.domain.chat

import com.androcoder.core.model.ChatMessage
import com.androcoder.core.model.Provider
import com.androcoder.core.model.Role
import com.androcoder.data.remote.AnthropicProvider
import com.androcoder.data.remote.GeminiProvider
import com.androcoder.data.remote.OpenAICompatibleProvider
import com.androcoder.data.repository.AccountRepository
import com.androcoder.data.repository.ChatRepository
import com.androcoder.data.repository.ProjectRepository
import com.androcoder.data.repository.SettingsRepository
import com.androcoder.domain.provider.AccountManager
import com.androcoder.domain.provider.ChatChunk
import com.androcoder.domain.provider.ChatProvider
import com.androcoder.domain.provider.ChatRequest
import com.androcoder.domain.provider.FallbackRouter
import com.androcoder.domain.provider.ModelInfo
import com.androcoder.domain.provider.ProviderModelCatalog
import com.androcoder.domain.provider.ProviderMessage
import com.androcoder.domain.provider.TokenCostTracker
import com.androcoder.domain.rag.RagService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

/** Orchestrates a chat turn: resolve provider/accounts, RAG context, stream, persist, track usage. */
@Singleton
class ChatService @Inject constructor(
    private val chatRepository: ChatRepository,
    private val accountRepository: AccountRepository,
    private val settingsRepository: SettingsRepository,
    private val projectRepository: ProjectRepository,
    private val openAICompatibleProvider: OpenAICompatibleProvider,
    private val anthropicProvider: AnthropicProvider,
    private val geminiProvider: GeminiProvider,
    private val accountManager: AccountManager,
    private val tokenCostTracker: TokenCostTracker,
    private val ragService: RagService,
) {
    private val modelCatalog = ProviderModelCatalog()
    private fun providerFor(providerId: String): ChatProvider = when (Provider.fromId(providerId).kind) {
        com.androcoder.core.model.ProviderKind.ANTHROPIC -> anthropicProvider
        com.androcoder.core.model.ProviderKind.GEMINI -> geminiProvider
        com.androcoder.core.model.ProviderKind.OPENAI_COMPATIBLE -> openAICompatibleProvider
    }

    private val router = FallbackRouter(::providerFor, accountManager)

    /**
     * Streams an assistant reply for the given conversation, persisting both user & assistant turns.
     * If the conversation is linked to a project, RAG snippets are prepended to the system prompt.
     */
    fun respond(
        conversationId: Long,
        userText: String,
        overrideModel: String? = null,
        attachments: List<com.androcoder.core.model.Attachment> = emptyList(),
    ): Flow<ChatChunk> = flow {
        val conversation = chatRepository.getConversation(conversationId)
            ?: run { emit(ChatChunk.Error("Konversation nicht gefunden.")); return@flow }
        val settings = settingsRepository.settings.first()

        val providerId = conversation.providerId ?: settings.defaultProviderId
        val accounts = accountRepository.getByProvider(providerId)
        val model = overrideModel?.takeIf { it.isNotBlank() }
            ?: conversation.modelId?.takeIf { it.isNotBlank() }
            ?: accounts.firstOrNull()?.defaultModel
            ?: settings.defaultModel
            ?: modelCatalog.defaultFor(providerId)
            ?: "gpt-4o-mini"

        // Persist the user turn (with optional image attachments).
        chatRepository.addUserMessage(conversationId, userText, attachments)

        val history = chatRepository.getMessages(conversationId)

        // RAG: prepend project context to system prompt when a project is linked.
        var systemPrompt = settings.systemPrompt
        conversation.projectId?.let { projectId ->
            projectRepository.getById(projectId)?.let { project ->
                val ragContext = ragService.contextFor(project, userText)
                if (ragContext?.isNotBlank() == true) {
                    systemPrompt = buildString {
                        append(systemPrompt)
                        append("\n\n# Relevanter Projekt-Kontext (RAG):\n")
                        append(ragContext)
                        append("\n# Ende Projekt-Kontext\n")
                    }
                }
            }
        }

        val request = ChatRequest(
            model = model,
            messages = history.map { ProviderMessage(it.role, it.content, it.attachments) },
            systemPrompt = systemPrompt,
        )

        val builder = StringBuilder()
        var inputTok: Int? = null
        var outputTok: Int? = null
        var usedAccount = accounts.firstOrNull()

        router.stream(providerId, accounts, request).collect { chunk ->
            when (chunk) {
                is ChatChunk.Delta -> {
                    builder.append(chunk.text)
                    emit(chunk)
                }
                is ChatChunk.Usage -> {
                    inputTok = chunk.inputTokens ?: inputTok
                    outputTok = chunk.outputTokens ?: outputTok
                }
                is ChatChunk.Done -> {
                    val content = builder.toString()
                    chatRepository.addMessage(
                        ChatMessage(
                            conversationId = conversationId,
                            role = Role.ASSISTANT,
                            content = content,
                            model = model,
                            providerId = providerId,
                            accountId = usedAccount?.id,
                            inputTokens = inputTok,
                            outputTokens = outputTok,
                        ),
                    )
                    usedAccount?.let { tokenCostTracker.record(providerId, model, it, inputTok, outputTok) }
                    chatRepository.updateConversation(conversation.copy(updatedAt = System.currentTimeMillis()))
                    emit(chunk)
                }
                is ChatChunk.Error -> emit(chunk)
            }
        }
    }

    /** Alle bekannten Modelle für einen Provider, sortiert nach Relevanz. */
    fun modelsFor(providerId: String): List<ModelInfo> = modelCatalog.modelsFor(providerId)
}