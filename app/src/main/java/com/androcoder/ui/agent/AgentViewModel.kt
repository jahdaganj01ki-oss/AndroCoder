package com.androcoder.ui.agent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androcoder.domain.agent.AgentEngine
import com.androcoder.domain.agent.AgentEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AgentViewModel @Inject constructor(
    private val agentEngine: AgentEngine,
) : ViewModel() {

    private val _events = MutableStateFlow<List<AgentEvent>>(emptyList())
    val events: StateFlow<List<AgentEvent>> = _events.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private var job: Job? = null

    fun run(providerId: String, modelId: String, conversationId: Long, task: String) {
        if (_running.value || task.isBlank()) return
        _running.value = true
        _events.value = emptyList()
        job = viewModelScope.launch {
            agentEngine.run(providerId, modelId, conversationId, task).collect { ev ->
                _events.value = _events.value + ev
                if (ev is AgentEvent.Done || ev is AgentEvent.Error) _running.value = false
            }
            _running.value = false
        }
    }

    fun stop() {
        job?.cancel()
        _running.value = false
    }
}