package com.androcoder.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.androcoder.data.repository.AppSettings
import com.androcoder.data.repository.SettingsRepository
import com.androcoder.data.repository.UsageRepository
import com.androcoder.data.repository.UsageStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val usageRepository: UsageRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val usage: StateFlow<List<UsageStats>> = usageRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setThemeMode(value: String) = viewModelScope.launch { settingsRepository.setThemeMode(value) }
    fun setDynamicColor(value: Boolean) = viewModelScope.launch { settingsRepository.setDynamicColor(value) }
    fun setDefaultProvider(value: String) = viewModelScope.launch { settingsRepository.setDefaultProvider(value) }
    fun setDefaultModel(value: String) = viewModelScope.launch { settingsRepository.setDefaultModel(value) }
    fun setSystemPrompt(value: String) = viewModelScope.launch { settingsRepository.setSystemPrompt(value) }
    fun setAgentMaxSteps(value: Int) = viewModelScope.launch { settingsRepository.setAgentMaxSteps(value) }
    fun setAgentTokenBudget(value: Int) = viewModelScope.launch { settingsRepository.setAgentTokenBudget(value) }
    fun setAgentSandboxShell(value: Boolean) = viewModelScope.launch { settingsRepository.setAgentSandboxShell(value) }
    fun completeOnboarding() = viewModelScope.launch { settingsRepository.setOnboardingDone(true) }
}