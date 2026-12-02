package com.androcoder.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.androcoder.R

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val usage by viewModel.usage.collectAsStateWithLifecycle()
    val backupJson by viewModel.backupJson.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var exportTriggered by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            viewModel.backupJson.value?.let { json ->
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }
        }
        exportTriggered = false
        viewModel.clearBackup()
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
            if (!text.isNullOrBlank()) viewModel.importBackup(text)
        }
    }

    LaunchedEffect(backupJson) {
        if (backupJson != null && !exportTriggered) {
            exportTriggered = true
            exportLauncher.launch("androcoder-backup.json")
        }
    }

    var systemPrompt by remember(settings.systemPrompt) { mutableStateOf(settings.systemPrompt) }
    var defModel by remember(settings.defaultModel) { mutableStateOf(settings.defaultModel) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.title_settings), style = MaterialTheme.typography.titleLarge)

        Text(stringResource(R.string.title_appearance), style = MaterialTheme.typography.titleLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val modes = listOf(
                "system" to stringResource(R.string.theme_system),
                "light" to stringResource(R.string.theme_light),
                "dark" to stringResource(R.string.theme_dark),
            )
            modes.forEachIndexed { index, (value, label) ->
                SegmentedButton(
                    selected = settings.themeMode == value,
                    onClick = { viewModel.setThemeMode(value) },
                    shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                ) { Text(label) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_dynamic_color), modifier = Modifier.weight(1f))
            Switch(settings.dynamicColor, { viewModel.setDynamicColor(it) })
        }

        Text(stringResource(R.string.title_defaults), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = defModel,
            onValueChange = { defModel = it },
            label = { Text(stringResource(R.string.settings_default_model)) },
            modifier = Modifier.fillMaxWidth(),
        )
        androidx.compose.material3.TextButton(onClick = { viewModel.setDefaultModel(defModel) }) { Text(stringResource(R.string.action_save_model)) }

        Text(stringResource(R.string.title_system_prompt), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = systemPrompt,
            onValueChange = { systemPrompt = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
        )
        androidx.compose.material3.TextButton(onClick = { viewModel.setSystemPrompt(systemPrompt) }) { Text(stringResource(R.string.action_save_prompt)) }

        Text(stringResource(R.string.title_agent), style = MaterialTheme.typography.titleLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_sandbox_shell), modifier = Modifier.weight(1f))
            Switch(settings.agentSandboxShell, { viewModel.setAgentSandboxShell(it) })
        }
        Text(stringResource(R.string.settings_max_steps, settings.agentMaxSteps), style = MaterialTheme.typography.labelSmall)
        Text(stringResource(R.string.settings_token_budget, settings.agentTokenBudget), style = MaterialTheme.typography.labelSmall)

        Text(stringResource(R.string.title_usage), style = MaterialTheme.typography.titleLarge)
        if (usage.isEmpty()) {
            Text(stringResource(R.string.empty_usage))
        } else {
            usage.forEach { u ->
                val cost = u.inputTokens * 0.00015 + u.outputTokens * 0.0006
                Text(
                    "${u.providerId} · ${u.model} · ${u.requests} Req · ↑ ${u.inputTokens} / ↓ ${u.outputTokens} Tok · ~$${"%.4f".format(cost)}",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        Text(stringResource(R.string.title_backup), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.settings_backup_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { viewModel.exportBackup() }) { Text(stringResource(R.string.action_export_backup)) }
            TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }) { Text(stringResource(R.string.action_import_backup)) }
        }
        backupStatus?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
    }
}