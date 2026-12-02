package com.androcoder.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androcoder.data.repository.AppSettings
import com.androcoder.data.repository.BackupManager
import com.androcoder.data.repository.SettingsRepository
import com.androcoder.data.repository.UsageRepository
import com.androcoder.data.repository.UsageStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val usageRepository: UsageRepository,
    private val backupManager: BackupManager,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val usage: StateFlow<List<UsageStats>> = usageRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _backupJson = MutableStateFlow<String?>(null)
    val backupJson: StateFlow<String?> = _backupJson.asStateFlow()

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

    fun setThemeMode(value: String) = viewModelScope.launch { settingsRepository.setThemeMode(value) }
    fun setDynamicColor(value: Boolean) = viewModelScope.launch { settingsRepository.setDynamicColor(value) }
    fun setDefaultProvider(value: String) = viewModelScope.launch { settingsRepository.setDefaultProvider(value) }
    fun setDefaultModel(value: String) = viewModelScope.launch { settingsRepository.setDefaultModel(value) }
    fun setSystemPrompt(value: String) = viewModelScope.launch { settingsRepository.setSystemPrompt(value) }
    fun setAgentMaxSteps(value: Int) = viewModelScope.launch { settingsRepository.setAgentMaxSteps(value) }
    fun setAgentTokenBudget(value: Int) = viewModelScope.launch { settingsRepository.setAgentTokenBudget(value) }
    fun setAgentSandboxShell(value: Boolean) = viewModelScope.launch { settingsRepository.setAgentSandboxShell(value) }
    fun completeOnboarding() = viewModelScope.launch { settingsRepository.setOnboardingDone(true) }

    fun exportBackup() = viewModelScope.launch {
        _backupJson.value = backupManager.export()
        _backupStatus.value = "Backup erstellt."
    }

    fun importBackup(json: String) = viewModelScope.launch {
        val count = backupManager.import(json).getOrNull()
        _backupStatus.value = if (count != null) "$count Accounts importiert." else "Import fehlgeschlagen."
    }

    fun clearBackup() { _backupJson.value = null; _backupStatus.value = null }
}