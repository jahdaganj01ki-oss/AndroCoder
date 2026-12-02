package com.androcoder.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Serializable
data class AppSettings(
    val onboardingDone: Boolean = false,
    val themeMode: String = "system", // system | light | dark
    val dynamicColor: Boolean = true,
    val defaultProviderId: String = "openai",
    val defaultModel: String = "",
    val systemPrompt: String = "Du bist AndroCoder, ein hilfreicher, präziser Programmier-Assistent.",
    val agentMaxSteps: Int = 25,
    val agentTokenBudget: Int = 200_000,
    val agentSandboxShell: Boolean = true,
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val ONBOARDING = booleanPreferencesKey("onboarding_done")
        val THEME = stringPreferencesKey("theme_mode")
        val DYNAMIC = booleanPreferencesKey("dynamic_color")
        val DEF_PROVIDER = stringPreferencesKey("default_provider")
        val DEF_MODEL = stringPreferencesKey("default_model")
        val SYSTEM = stringPreferencesKey("system_prompt")
        val AGENT_STEPS = intPreferencesKey("agent_max_steps")
        val AGENT_BUDGET = intPreferencesKey("agent_token_budget")
        val AGENT_SHELL = booleanPreferencesKey("agent_sandbox_shell")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            onboardingDone = p[Keys.ONBOARDING] ?: false,
            themeMode = p[Keys.THEME] ?: "system",
            dynamicColor = p[Keys.DYNAMIC] ?: true,
            defaultProviderId = p[Keys.DEF_PROVIDER] ?: "openai",
            defaultModel = p[Keys.DEF_MODEL] ?: "",
            systemPrompt = p[Keys.SYSTEM] ?: AppSettings().systemPrompt,
            agentMaxSteps = p[Keys.AGENT_STEPS] ?: 25,
            agentTokenBudget = p[Keys.AGENT_BUDGET] ?: 200_000,
            agentSandboxShell = p[Keys.AGENT_SHELL] ?: true,
        )
    }

    suspend fun setOnboardingDone(value: Boolean) = context.dataStore.edit { it[Keys.ONBOARDING] = value }
    suspend fun setThemeMode(value: String) = context.dataStore.edit { it[Keys.THEME] = value }
    suspend fun setDynamicColor(value: Boolean) = context.dataStore.edit { it[Keys.DYNAMIC] = value }
    suspend fun setDefaultProvider(value: String) = context.dataStore.edit { it[Keys.DEF_PROVIDER] = value }
    suspend fun setDefaultModel(value: String) = context.dataStore.edit { it[Keys.DEF_MODEL] = value }
    suspend fun setSystemPrompt(value: String) = context.dataStore.edit { it[Keys.SYSTEM] = value }
    suspend fun setAgentMaxSteps(value: Int) = context.dataStore.edit { it[Keys.AGENT_STEPS] = value }
    suspend fun setAgentTokenBudget(value: Int) = context.dataStore.edit { it[Keys.AGENT_BUDGET] = value }
    suspend fun setAgentSandboxShell(value: Boolean) = context.dataStore.edit { it[Keys.AGENT_SHELL] = value }

    suspend fun snapshot(): AppSettings = context.dataStore.data.map { p ->
        AppSettings(
            onboardingDone = p[Keys.ONBOARDING] ?: false,
            themeMode = p[Keys.THEME] ?: "system",
            dynamicColor = p[Keys.DYNAMIC] ?: true,
            defaultProviderId = p[Keys.DEF_PROVIDER] ?: "openai",
            defaultModel = p[Keys.DEF_MODEL] ?: "",
            systemPrompt = p[Keys.SYSTEM] ?: AppSettings().systemPrompt,
            agentMaxSteps = p[Keys.AGENT_STEPS] ?: 25,
            agentTokenBudget = p[Keys.AGENT_BUDGET] ?: 200_000,
            agentSandboxShell = p[Keys.AGENT_SHELL] ?: true,
        )
    }.first()

    suspend fun restore(s: AppSettings) = context.dataStore.edit { p ->
        p[Keys.ONBOARDING] = s.onboardingDone
        p[Keys.THEME] = s.themeMode
        p[Keys.DYNAMIC] = s.dynamicColor
        p[Keys.DEF_PROVIDER] = s.defaultProviderId
        p[Keys.DEF_MODEL] = s.defaultModel
        p[Keys.SYSTEM] = s.systemPrompt
        p[Keys.AGENT_STEPS] = s.agentMaxSteps
        p[Keys.AGENT_BUDGET] = s.agentTokenBudget
        p[Keys.AGENT_SHELL] = s.agentSandboxShell
    }
}