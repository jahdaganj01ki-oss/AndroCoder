package com.androcoder.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androcoder.core.model.ChatMessage
import com.androcoder.core.model.Conversation
import com.androcoder.data.repository.ChatRepository
import com.androcoder.data.repository.SettingsRepository
import com.androcoder.domain.chat.ChatService
import com.androcoder.domain.provider.ChatChunk
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val settingsRepository: SettingsRepository,
    private val chatService: ChatService,
) : ViewModel() {

    private val _activeId = MutableStateFlow(0L)
    val activeId: StateFlow<Long> = _activeId.asStateFlow()

    val conversations: StateFlow<List<Conversation>> = chatRepository.observeConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeMessages: StateFlow<List<ChatMessage>> = _activeMessages.asStateFlow()

    private val _streaming = MutableStateFlow(false)
    val streaming: StateFlow<Boolean> = _streaming.asStateFlow()

    private val _streamText = MutableStateFlow("")
    val streamText: StateFlow<String> = _streamText.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var job: Job? = null

    fun selectConversation(id: Long) {
        _activeId.value = id
        messagesFor(id)
    }

    private fun messagesFor(id: Long) {
        viewModelScope.launch {
            chatRepository.observeMessages(id).collect { _activeMessages.value = it }
        }
    }

    fun newConversation(providerId: String, modelId: String, accountId: Long?) {
        viewModelScope.launch {
            val id = chatRepository.createConversation("Neuer Chat", providerId, modelId, accountId)
            _activeId.value = id
            messagesFor(id)
        }
    }

    fun send(text: String, providerId: String = "openai", modelId: String = "", accountId: Long? = null) {
        if (text.isBlank() || _streaming.value) return
        _streaming.value = true
        _streamText.value = ""
        _error.value = null
        job = viewModelScope.launch {
            var id = _activeId.value
            if (id == 0L) {
                id = chatRepository.createConversation(
                    title = text.take(40),
                    providerId = providerId,
                    modelId = modelId.takeIf { it.isNotBlank() },
                    accountId = accountId,
                )
                _activeId.value = id
                messagesFor(id)
            }
            chatService.respond(id, text).collect { chunk ->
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
}