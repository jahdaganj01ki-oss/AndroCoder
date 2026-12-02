package com.androcoder.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.androcoder.ui.accounts.AccountsScreen
import com.androcoder.ui.agent.AgentScreen
import com.androcoder.ui.chat.ChatScreen
import com.androcoder.ui.onboarding.OnboardingScreen
import com.androcoder.ui.projects.ProjectsScreen
import com.androcoder.ui.settings.SettingsScreen
import com.androcoder.ui.settings.SettingsViewModel

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun AndroCoderRoot() {
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

    if (!settings.onboardingDone) {
        OnboardingScreen(onDone = settingsViewModel::completeOnboarding)
        return
    }

    val tabs = listOf(
        Tab("chat", "Chat", Icons.Filled.Chat),
        Tab("projects", "Projekte", Icons.Filled.Folder),
        Tab("agent", "Agent", Icons.Filled.SmartToy),
        Tab("accounts", "Accounts", Icons.Filled.AutoAwesome),
        Tab("settings", "Einstellungen", Icons.Filled.Settings),
    )
    var selected by rememberSaveable { mutableStateOf("chat") }
    val current = selected

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = current == tab.route,
                        onClick = { selected = tab.route },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        val mod = Modifier.padding(padding)
        when (current) {
            "chat" -> ChatScreen(modifier = mod)
            "projects" -> ProjectsScreen(modifier = mod)
            "agent" -> AgentScreen(modifier = mod)
            "accounts" -> AccountsScreen(modifier = mod)
            "settings" -> SettingsScreen(modifier = mod, viewModel = settingsViewModel)
            else -> ChatScreen(modifier = mod)
        }
    }
}