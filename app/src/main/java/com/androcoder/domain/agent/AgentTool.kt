package com.androcoder.domain.agent

data class ToolResult(val ok: Boolean, val output: String)

/** A tool the agent can call. Implementations run inside the app sandbox. */
interface AgentTool {
    val name: String
    val description: String
    suspend fun execute(args: Map<String, String>): ToolResult
}