package com.androcoder.ui.agent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.androcoder.domain.agent.AgentEvent

@Composable
fun AgentScreen(modifier: Modifier = Modifier, viewModel: AgentViewModel = hiltViewModel()) {
    val events by viewModel.events.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()

    var provider by remember { mutableStateOf("openai") }
    var model by remember { mutableStateOf("gpt-4o-mini") }
    var task by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize().padding(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Agent", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (running) {
                IconButton(onClick = { viewModel.stop() }) { Icon(Icons.Filled.Stop, contentDescription = "Stopp") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(provider, { provider = it }, label = { Text("Provider-ID") }, modifier = Modifier.weight(1f))
            OutlinedTextField(model, { model = it }, label = { Text("Modell") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(
            task,
            { task = it },
            label = { Text("Aufgabe") },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            minLines = 2,
        )
        Button(
            onClick = { viewModel.run(provider, model, conversationId = 1L, task) },
            enabled = !running && task.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (running) "Läuft …" else "Agent starten") }

        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(events) { ev -> EventCard(ev) }
        }
    }
}

@Composable
private fun EventCard(ev: AgentEvent) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp)) {
            when (ev) {
                is AgentEvent.Step -> Text("Schritt ${ev.index}/${ev.maxSteps}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                is AgentEvent.Text -> Text(ev.delta, style = MaterialTheme.typography.bodyLarge)
                is AgentEvent.ToolCall -> Text("🔧 ${ev.tool} ${ev.args}", style = MaterialTheme.typography.labelSmall)
                is AgentEvent.ToolResult -> Text(if (ev.ok) "✅ ${ev.tool}" else "⚠️ ${ev.tool}", style = MaterialTheme.typography.labelSmall, color = if (ev.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                is AgentEvent.Done -> Text("🏁 ${ev.reason}", style = MaterialTheme.typography.labelSmall)
                is AgentEvent.Error -> Text("❌ ${ev.message}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}