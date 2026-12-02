package com.androcoder.domain.agent

sealed interface AgentEvent {
    data class Text(val delta: String) : AgentEvent
    data class ToolCall(val tool: String, val args: Map<String, String>) : AgentEvent
    data class ToolResult(val tool: String, val ok: Boolean, val output: String) : AgentEvent
    data class Step(val index: Int, val maxSteps: Int) : AgentEvent
    data class Done(val reason: String) : AgentEvent
    data class Error(val message: String) : AgentEvent
}