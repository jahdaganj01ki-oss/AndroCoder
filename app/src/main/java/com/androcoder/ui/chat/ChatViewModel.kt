package com.androcoder.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androcoder.core.model.Account
import com.androcoder.core.model.Attachment
import com.androcoder.core.model.ChatMessage
import com.androcoder.core.model.Conversation
import com.androcoder.core.model.Project
import com.androcoder.data.repository.AccountRepository
import com.androcoder.data.repository.ChatRepository
import com.androcoder.data.repository.ProjectRepository
import com.androcoder.data.repository.SettingsRepository
import com.androcoder.domain.chat.ChatService
import com.androcoder.domain.provider.ChatChunk
import com.androcoder.domain.provider.ModelInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val accountRepository: AccountRepository,
    private val projectRepository: ProjectRepository,
    private val settingsRepository: SettingsRepository,
    private val chatService: ChatService,
) : ViewModel() {

    private val _activeId = MutableStateFlow(0L)
    val activeId: StateFlow<Long> = _activeId.asStateFlow()

    val conversations: StateFlow<List<Conversation>> = chatRepository.observeConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<Project>> = projectRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeMessages: StateFlow<List<ChatMessage>> = _activeMessages.asStateFlow()

    private val _streaming = MutableStateFlow(false)
    val streaming: StateFlow<Boolean> = _streaming.asStateFlow()

    private val _streamText = MutableStateFlow("")
    val streamText: StateFlow<String> = _streamText.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _exportText = MutableStateFlow<String?>(null)
    val exportText: StateFlow<String?> = _exportText.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<Long?>(null)
    val selectedProjectId: StateFlow<Long?> = _selectedProjectId.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<Attachment>>(emptyList())
    val pendingAttachments: StateFlow<List<Attachment>> = _pendingAttachments.asStateFlow()

    fun addImage(uri: android.net.Uri) {
        val b64 = projectRepository.readImageBase64(uri) ?: return
        val name = projectRepository.queryName(uri) ?: "image.jpg"
        _pendingAttachments.value = _pendingAttachments.value + Attachment(
            name = name,
            uri = uri.toString(),
            mimeType = "image/jpeg",
            imageBase64 = b64,
        )
    }

    fun clearAttachments() { _pendingAttachments.value = emptyList() }

    private var job: Job? = null

    fun selectConversation(id: Long) {
        _activeId.value = id
        messagesFor(id)
        viewModelScope.launch {
            val conv = chatRepository.getConversation(id)
            _selectedProjectId.value = conv?.projectId
        }
    }

    fun selectProject(projectId: Long?) {
        _selectedProjectId.value = projectId
        val id = _activeId.value
        if (id != 0L) {
            viewModelScope.launch { chatRepository.setProject(id, projectId) }
        }
    }

    private fun messagesFor(id: Long) {
        viewModelScope.launch {
            chatRepository.observeMessages(id).collect { _activeMessages.value = it }
        }
    }

    fun newConversation(providerId: String, modelId: String, accountId: Long?, projectId: Long? = null) {
        viewModelScope.launch {
            val id = chatRepository.createConversation("Neuer Chat", providerId, modelId, accountId, projectId)
            _activeId.value = id
            _selectedProjectId.value = projectId
            messagesFor(id)
        }
    }

    fun send(
        text: String,
        providerId: String = "openai",
        modelId: String = "",
        accountId: Long? = null,
        projectId: Long? = null,
        attachments: List<Attachment> = emptyList(),
    ) {
        if (text.isBlank() || _streaming.value) return
        _streaming.value = true
        _streamText.value = ""
        _error.value = null
        val pending = attachments.ifEmpty { _pendingAttachments.value }
        _pendingAttachments.value = emptyList()
        job = viewModelScope.launch {
            var id = _activeId.value
            if (id == 0L) {
                id = chatRepository.createConversation(
                    title = text.take(40),
                    providerId = providerId,
                    modelId = modelId.takeIf { it.isNotBlank() },
                    accountId = accountId,
                    projectId = projectId,
                )
                _activeId.value = id
                _selectedProjectId.value = projectId
                messagesFor(id)
            } else if (projectId != null) {
                viewModelScope.launch { chatRepository.setProject(id, projectId) }
            }
            chatService.respond(
                id,
                text,
                overrideModel = modelId.takeIf { it.isNotBlank() },
                attachments = pending,
            ).collect { chunk ->
                when (chunk) {
                    is ChatChunk.Delta -> _streamText.value += chunk.text
                    is ChatChunk.Error -> _error.value = chunk.message
                    else -> Unit
                }
            }
            _streaming.value = false
        }
    }

    fun stop() {
        job?.cancel()
        _streaming.value = false
    }

    fun deleteConversation(id: Long) = viewModelScope.launch { chatRepository.deleteConversation(id) }

    fun exportCurrent() {
        val id = _activeId.value
        if (id == 0L) return
        viewModelScope.launch { _exportText.value = chatRepository.exportConversation(id) }
    }

    fun clearExport() { _exportText.value = null }

    fun clearError() { _error.value = null }

    fun accountsForProvider(providerId: String): StateFlow<List<Account>> {
        return accountRepository.observeAll().map { it.filter { it.providerId == providerId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    fun modelsFor(providerId: String): List<ModelInfo> = chatService.modelsFor(providerId)
}