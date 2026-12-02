package com.androcoder.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.androcoder.ui.chat.components.MessageBubble
import com.androcoder.ui.chat.components.StreamingBubble

@Composable
fun ChatScreen(modifier: Modifier = Modifier, viewModel: ChatViewModel = hiltViewModel()) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val streaming by viewModel.streaming.collectAsStateWithLifecycle()
    val streamText by viewModel.streamText.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val activeId by viewModel.activeId.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val selectedProjectId by viewModel.selectedProjectId.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    var selectedProvider by remember { mutableStateOf("openai") }
    var selectedModel by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()

    val activeConversation = conversations.firstOrNull { it.id == activeId }
    val providerModels = viewModel.modelsFor(selectedProvider)
    val accountsForProvider by viewModel.accountsForProvider(selectedProvider).collectAsStateWithLifecycle(emptyList())

    LaunchedEffect(messages.size, streamText.length) {
        if (messages.isNotEmpty() || streamText.isNotEmpty()) {
            listState.animateScrollToItem((messages.size + 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(activeId, conversations.size) {
        if (activeId == 0L && conversations.isNotEmpty()) {
            viewModel.selectConversation(conversations.first().id)
        }
    }

    // Initialise defaults from the active conversation.
    LaunchedEffect(activeConversation) {
        selectedProvider = activeConversation?.providerId ?: "openai"
        selectedModel = activeConversation?.modelId ?: ""
        selectedAccountId = activeConversation?.accountId
    }

    // Re-select project when conversation changes.
    LaunchedEffect(activeId) {
        viewModel.selectProject(activeConversation?.projectId)
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        // ---- Provider / model / account / project toolbar ----
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProviderDropdown(selectedProvider) { selectedProvider = it }
            ModelDropdown(selectedProvider, selectedModel, providerModels) { selectedModel = it }
            AccountDropdown(selectedProvider, selectedAccountId, accountsForProvider) { selectedAccountId = it }
            ProjectDropdown(projects, selectedProjectId) { viewModel.selectProject(it) }
            IconButton(onClick = {
                viewModel.newConversation(
                    providerId = selectedProvider,
                    modelId = selectedModel,
                    accountId = selectedAccountId,
                    projectId = selectedProjectId,
                )
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Neuer Chat")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = activeConversation?.title ?: "Chat",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            if (selectedProjectId != null) {
                Text(
                    text = "📎 RAG: ${projects.firstOrNull { it.id == selectedProjectId }?.name ?: ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // ---- Messages ----
        Box(modifier = Modifier.weight(1f)) {
            if (messages.isEmpty() && streamText.isEmpty()) {
                Text(
                    "Starte eine Unterhaltung. Wähle oben Provider, Modell, Account und optional ein Projekt für RAG-Kontext.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(messages, key = { it.id }) { msg -> MessageBubble(msg) }
                    if (streaming || streamText.isNotEmpty()) {
                        item { StreamingBubble(streamText) }
                    }
                }
            }
        }

        error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }

        // ---- Input ----
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Nachricht an die KI …") },
            )
            if (streaming) {
                IconButton(onClick = { viewModel.stop() }) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stopp")
                }
            } else {
                IconButton(onClick = {
                    val text = input.trim()
                    if (text.isNotEmpty()) {
                        input = ""
                        viewModel.send(
                            text,
                            providerId = selectedProvider,
                            modelId = selectedModel,
                            accountId = selectedAccountId,
                            projectId = selectedProjectId,
                        )
                    }
                }) {
                    Icon(Icons.Filled.Send, contentDescription = "Senden")
                }
            }
        }
    }
}

/* ---------- Dropdown helpers ---------- */

@Composable
private fun ProviderDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = Provider.fromId(selected).displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Provider") },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Provider wählen")
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Provider.entries.forEach { p ->
                DropdownMenuItem(
                    text = { Text(p.displayName) },
                    onClick = { onSelect(p.id); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun ModelDropdown(
    providerId: String,
    selected: String,
    models: List<com.androcoder.domain.provider.ModelInfo>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val display = models.firstOrNull { it.id == selected }?.name ?: selected.ifBlank { "Modell" }
    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = display,
            onValueChange = {},
            readOnly = true,
            label = { Text("Modell") },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Modell wählen")
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (models.isEmpty()) {
                DropdownMenuItem(text = { Text("(keine Modelle)") }, onClick = { expanded = false }, enabled = false)
            } else {
                models.forEach { m ->
                    DropdownMenuItem(
                        text = { Text("${m.name} (${m.contextWindow.toString().takeIf { it != "0" } ?: "∞"} ctx)") },
                        onClick = { onSelect(m.id); expanded = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountDropdown(
    providerId: String,
    selected: Long?,
    accounts: List<com.androcoder.domain.provider.Account>,
    onSelect: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val display = accounts.firstOrNull { it.id == selected }?.label ?: "Account"
    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = display,
            onValueChange = {},
            readOnly = true,
            label = { Text("Account") },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Account wählen")
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("(kein / Standard)") },
                onClick = { onSelect(null); expanded = false },
            )
            accounts.forEach { a ->
                DropdownMenuItem(
                    text = { Text(a.label) },
                    onClick = { onSelect(a.id); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun ProjectDropdown(
    projects: List<com.androcoder.core.model.Project>,
    selected: Long?,
    onSelect: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val display = projects.firstOrNull { it.id == selected }?.name ?: "Projekt"
    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = display,
            onValueChange = {},
            readOnly = true,
            label = { Text("Projekt (RAG)") },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Projekt wählen")
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("(kein Projekt)") },
                onClick = { onSelect(null); expanded = false },
            )
            projects.forEach { p ->
                DropdownMenuItem(
                    text = { Text(p.name) },
                    onClick = { onSelect(p.id); expanded = false },
                )
            }
        }
    }
}

private object Provider {
    fun fromId(id: String) = com.androcoder.core.model.Provider.fromId(id)
    val entries = com.androcoder.core.model.Provider.entries
}