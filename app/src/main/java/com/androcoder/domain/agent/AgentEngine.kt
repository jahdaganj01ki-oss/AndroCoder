package com.androcoder.domain.agent

import com.androcoder.core.model.Role
import com.androcoder.data.remote.AnthropicProvider
import com.androcoder.data.remote.GeminiProvider
import com.androcoder.data.remote.OpenAICompatibleProvider
import com.androcoder.data.repository.AccountRepository
import com.androcoder.data.repository.SettingsRepository
import com.androcoder.domain.provider.AccountManager
import com.androcoder.domain.provider.ChatChunk
import com.androcoder.domain.provider.ChatProvider
import com.androcoder.domain.provider.ChatRequest
import com.androcoder.domain.provider.FallbackRouter
import com.androcoder.domain.provider.ProviderMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Autonomous agent loop. The model is asked to emit a single ```action {json}``` block per step;
 * the engine parses it, runs the matching sandbox tool, and feeds the result back. Runs until the
 * model emits ```final``` or the step/token budget is exhausted.
 */
@Singleton
class AgentEngine @Inject constructor(
    private val accountRepository: AccountRepository,
    private val settingsRepository: SettingsRepository,
    private val sandboxTools: SandboxTools,
    private val openAICompatibleProvider: OpenAICompatibleProvider,
    private val anthropicProvider: AnthropicProvider,
    private val geminiProvider: GeminiProvider,
    private val accountManager: AccountManager,
    private val approvalManager: ApprovalManager,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun providerFor(providerId: String): ChatProvider = when (
        com.androcoder.core.model.Provider.fromId(providerId).kind
    ) {
        com.androcoder.core.model.ProviderKind.ANTHROPIC -> anthropicProvider
        com.androcoder.core.model.ProviderKind.GEMINI -> geminiProvider
        com.androcoder.core.model.ProviderKind.OPENAI_COMPATIBLE -> openAICompatibleProvider
    }

    fun run(
        providerId: String,
        modelId: String,
        conversationId: Long,
        task: String,
    ): Flow<AgentEvent> = flow {
        val settings = settingsRepository.settings.first()
        val accounts = accountRepository.getByProvider(providerId)
        if (accounts.isEmpty()) {
            emit(AgentEvent.Error("Keine Konten für '$providerId' konfiguriert."))
            return@flow
        }
        val root = sandboxTools.rootFor(conversationId)
        val tools: List<AgentTool> = buildList {
            add(SandboxTools.ListDir(root))
            add(SandboxTools.ReadFile(root))
            add(SandboxTools.WriteFile(root))
            add(SandboxTools.UndoFile(root))
            if (settings.agentSandboxShell) add(SandboxTools.Shell(root, true))
        }
        val router = FallbackRouter(::providerFor, accountManager)

        val system = buildString {
            append(settings.systemPrompt).append('\n')
            append("Du arbeitest autonom im Sandbox-Verzeichnis. ")
            append("Verfügbare Tools: ")
            append(tools.joinToString(", ") { "${it.name}: ${it.description}" }).append('\n')
            append("Antworte pro Schritt mit genau einem Block:\n")
            append("```action {\"tool\": \"<name>\", \"args\": {...}} ```\n")
            append("Wenn fertig, antworte mit: ```final <Zusammenfassung>```")
        }

        val messages = mutableListOf(
            ProviderMessage(Role.SYSTEM, system),
            ProviderMessage(Role.USER, task),
        )
        val maxSteps = settings.agentMaxSteps
        var usedTokens = 0

        for (step in 1..maxSteps) {
            emit(AgentEvent.Step(step, maxSteps))
            val request = ChatRequest(model = modelId, messages = messages, temperature = 0.2)
            val builder = StringBuilder()
            var stepError: String? = null
            router.stream(providerId, accounts, request).collect { chunk ->
                when (chunk) {
                    is ChatChunk.Delta -> { builder.append(chunk.text); emit(AgentEvent.Text(chunk.text)) }
                    is ChatChunk.Usage -> usedTokens += (chunk.inputTokens ?: 0) + (chunk.outputTokens ?: 0)
                    is ChatChunk.Error -> stepError = chunk.message
                    is ChatChunk.Done -> Unit
                }
            }
            if (stepError != null) { emit(AgentEvent.Error(stepError!!)); return@flow }
            if (usedTokens > settings.agentTokenBudget) {
                emit(AgentEvent.Done("Token-Budget erreicht")); return@flow
            }

            val output = builder.toString()
            messages += ProviderMessage(Role.ASSISTANT, output)

            if (output.contains("```final")) {
                emit(AgentEvent.Done("Finale Antwort erreicht")); return@flow
            }
            val action = parseAction(output)
            if (action == null) {
                messages += ProviderMessage(Role.USER, "Kein gültiger ```action```-Block. Bitte einen Block senden oder ```final```.")
                continue
            }
            val tool = tools.firstOrNull { it.name == action.tool }
            if (tool == null) {
                messages += ProviderMessage(Role.USER, "Unbekanntes Tool '${action.tool}'. Nutze: ${tools.joinToString { it.name }}")
                continue
            }
            emit(AgentEvent.ToolCall(tool.name, action.args))
            val result = if (tool.name == "write_file") {
                // Human-in-the-loop: show a diff and wait for approval before applying.
                val path = action.args["path"] ?: "(unbekannt)"
                val target = java.io.File(root, path)
                val oldContent = if (target.exists()) runCatching { target.readText() }.getOrDefault("") else ""
                val newContent = action.args["content"] ?: ""
                val approved = approvalManager.requestAndWait(
                    ApprovalManager.Request(
                        tool = tool.name,
                        path = path,
                        oldContent = oldContent,
                        newContent = newContent,
                    ),
                )
                if (approved) tool.execute(action.args)
                else ToolResult(false, "Änderung an '$path' vom Nutzer abgelehnt.")
            } else {
                tool.execute(action.args)
            }
            emit(AgentEvent.ToolResult(tool.name, result.ok, result.output))
            messages += ProviderMessage(Role.USER, "Tool '${tool.name}' Ergebnis:\n${result.output}")
        }
        emit(AgentEvent.Done("Maximale Schrittzahl erreicht"))
    }

    private data class Action(val tool: String, val args: Map<String, String>)

    private fun parseAction(text: String): Action? {
        val start = text.indexOf("```action")
        if (start < 0) return null
        val jsonStart = text.indexOf('{', start)
        val jsonEnd = text.indexOf('}', jsonStart)
        val closing = text.indexOf("```", start + 8)
        if (jsonStart < 0) return null
        val end = if (closing > jsonStart) minOf(jsonEnd, closing) else jsonEnd
        val jsonPart = text.substring(jsonStart, end + 1)
        return runCatching {
            val obj = json.parseToJsonElement(jsonPart) as JsonObject
            val tool = obj["tool"]?.jsonPrimitive?.content ?: return null
            val args = (obj["args"] as? JsonObject)?.entries?.associate { it.key to it.value.jsonPrimitive.content } ?: emptyMap()
            Action(tool, args)
        }.getOrNull()
    }
}