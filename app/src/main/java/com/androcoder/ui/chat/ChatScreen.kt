package com.androcoder.ui.chat

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.androcoder.R
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.androcoder.core.model.Account
import com.androcoder.core.model.Conversation
import com.androcoder.core.model.Project
import com.androcoder.core.model.Provider
import com.androcoder.core.model.Role
import com.androcoder.domain.provider.ModelInfo
import com.androcoder.ui.chat.components.MessageBubble
import com.androcoder.ui.chat.components.StreamingBubble

@Composable
fun ChatScreen(modifier: Modifier = Modifier, viewModel: ChatViewModel = hiltViewModel()) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val streaming by viewModel.streaming.collectAsStateWithLifecycle()
    val streamText by viewModel.streamText.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val exportText by viewModel.exportText.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val activeId by viewModel.activeId.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shareLabel = stringResource(R.string.action_share)
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.addImage(uri)
    }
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

    LaunchedEffect(activeConversation) {
        selectedProvider = activeConversation?.providerId ?: "openai"
        selectedModel = activeConversation?.modelId ?: ""
        selectedAccountId = activeConversation?.accountId
    }

    LaunchedEffect(activeId) {
        viewModel.selectProject(activeConversation?.projectId)
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp)) {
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
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_new_chat))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = activeConversation?.title ?: stringResource(R.string.nav_chat),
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
            IconButton(onClick = { viewModel.exportCurrent() }) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.cd_export))
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (messages.isEmpty() && streamText.isEmpty()) {
                Text(
                    stringResource(R.string.empty_chat),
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

        error?.let { err ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    val lastUser = messages.lastOrNull { it.role == Role.USER }?.content
                    viewModel.clearError()
                    if (!lastUser.isNullOrBlank()) {
                        viewModel.send(
                            lastUser,
                            providerId = selectedProvider,
                            modelId = selectedModel,
                            accountId = selectedAccountId,
                            projectId = selectedProjectId,
                        )
                    }
                }) { Text(stringResource(R.string.action_retry)) }
            }
        }

        if (pendingAttachments.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                pendingAttachments.forEach { att ->
                    androidx.compose.material3.AssistChip(
                        onClick = { viewModel.clearAttachments() },
                        label = { Text("🖼 ${att.name}") },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { imagePicker.launch("image/*") }) {
                Icon(Icons.Filled.Image, contentDescription = stringResource(R.string.cd_image))
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.hint_message)) },
            )
            if (streaming) {
                IconButton(onClick = { viewModel.stop() }) {
                    Icon(Icons.Filled.Stop, contentDescription = stringResource(R.string.cd_stop))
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
                    Icon(Icons.Filled.Send, contentDescription = stringResource(R.string.action_send))
                }
            }
        }
    }

    exportText?.let { text ->
        AlertDialog(
            onDismissRequest = { viewModel.clearExport() },
            title = { Text(stringResource(R.string.title_export)) },
            text = {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(android.content.Intent.createChooser(intent, shareLabel))
                }) { Text(stringResource(R.string.action_share)) }
            },
            dismissButton = { TextButton(onClick = { viewModel.clearExport() }) { Text(stringResource(R.string.action_close)) } },
        )
    }
}

@Composable
private fun ProviderDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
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
    models: List<ModelInfo>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val display = models.firstOrNull { it.id == selected }?.name ?: selected.ifBlank { "Modell" }
    Box(modifier = Modifier.fillMaxWidth()) {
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
    accounts: List<Account>,
    onSelect: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val display = accounts.firstOrNull { it.id == selected }?.label ?: "Account"
    Box(modifier = Modifier.fillMaxWidth()) {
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
    projects: List<Project>,
    selected: Long?,
    onSelect: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val display = projects.firstOrNull { it.id == selected }?.name ?: "Projekt"
    Box(modifier = Modifier.fillMaxWidth()) {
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