package com.androcoder.ui.agent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.androcoder.R
import com.androcoder.core.model.Provider
import com.androcoder.domain.agent.AgentEvent
import com.androcoder.domain.provider.ProviderModelCatalog

@Composable
fun AgentScreen(modifier: Modifier = Modifier, viewModel: AgentViewModel = hiltViewModel()) {
    val events by viewModel.events.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val pendingApproval by viewModel.pendingApproval.collectAsStateWithLifecycle()
    val catalog = remember { ProviderModelCatalog() }

    var provider by remember { mutableStateOf("openai") }
    var model by remember { mutableStateOf(catalog.defaultFor("openai")) }
    var task by remember { mutableStateOf("") }
    val models = catalog.modelsFor(provider)

    Column(modifier = modifier.fillMaxSize().padding(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.nav_agent), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (running) {
                IconButton(onClick = { viewModel.stop() }) { Icon(Icons.Filled.Stop, contentDescription = stringResource(R.string.cd_stop)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            var providerExpanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = Provider.fromId(provider).displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_provider)) },
                    trailingIcon = {
                        IconButton(onClick = { providerExpanded = !providerExpanded }) {
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Provider wählen")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownMenu(expanded = providerExpanded, onDismissRequest = { providerExpanded = false }) {
                    Provider.entries.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.displayName) },
                            onClick = { provider = p.id; model = catalog.defaultFor(p.id); providerExpanded = false },
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                var modelExpanded by remember { mutableStateOf(false) }
                OutlinedTextField(
                    value = models.firstOrNull { it.id == model }?.name ?: model,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_model)) },
                    trailingIcon = {
                        IconButton(onClick = { modelExpanded = !modelExpanded }) {
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Modell wählen")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownMenu(expanded = modelExpanded, onDismissRequest = { modelExpanded = false }) {
                    models.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.name) },
                            onClick = { model = m.id; modelExpanded = false },
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            task,
            { task = it },
            label = { Text(stringResource(R.string.hint_task)) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            minLines = 2,
        )
        Button(
            onClick = { viewModel.run(provider, model, conversationId = 1L, task) },
            enabled = !running && task.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (running) stringResource(R.string.action_running) else stringResource(R.string.action_start_agent)) }

        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(events) { ev -> EventCard(ev) }
        }
    }

    pendingApproval?.let { req ->
        AlertDialog(
            onDismissRequest = { viewModel.reject() },
            title = { Text(stringResource(R.string.title_approval)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Datei: ${req.path}", style = MaterialTheme.typography.labelSmall)
                    Text(stringResource(R.string.label_old), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    Text(req.oldContent.take(800), style = MaterialTheme.typography.labelSmall)
                    Text(stringResource(R.string.label_new), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(req.newContent.take(800), style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.approve() }) { Text(stringResource(R.string.action_confirm)) } },
            dismissButton = { TextButton(onClick = { viewModel.reject() }) { Text(stringResource(R.string.action_reject)) } },
        )
    }
}

@Composable
private fun EventCard(ev: AgentEvent) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp)) {
            when (ev) {
                is AgentEvent.Step -> Text(stringResource(R.string.agent_step, ev.index, ev.maxSteps), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                is AgentEvent.Text -> Text(ev.delta, style = MaterialTheme.typography.bodyLarge)
                is AgentEvent.ToolCall -> Text("🔧 ${ev.tool} ${ev.args}", style = MaterialTheme.typography.labelSmall)
                is AgentEvent.ToolResult -> Text(if (ev.ok) "✅ ${ev.tool}" else "⚠️ ${ev.tool}", style = MaterialTheme.typography.labelSmall, color = if (ev.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                is AgentEvent.Done -> Text(stringResource(R.string.agent_done, ev.reason), style = MaterialTheme.typography.labelSmall)
                is AgentEvent.Error -> Text(stringResource(R.string.agent_error, ev.message), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}