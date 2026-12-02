package com.androcoder.ui.agent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androcoder.domain.agent.AgentEvent
import com.androcoder.domain.agent.ApprovalManager
import com.androcoder.domain.agent.AgentEngine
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
class AgentViewModel @Inject constructor(
    private val agentEngine: AgentEngine,
    private val approvalManager: ApprovalManager,
) : ViewModel() {

    private val _events = MutableStateFlow<List<AgentEvent>>(emptyList())
    val events: StateFlow<List<AgentEvent>> = _events.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    val pendingApproval: StateFlow<ApprovalManager.Request?> = approvalManager.requests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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

    fun approve() {
        pendingApproval.value?.let {
            approvalManager.resolve(ApprovalManager.Result(it.id, true))
        }
    }

    fun reject() {
        pendingApproval.value?.let {
            approvalManager.resolve(ApprovalManager.Result(it.id, false))
        }
    }

    fun stop() {
        job?.cancel()
        _running.value = false
    }
}