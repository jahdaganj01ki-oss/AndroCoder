package com.androcoder.domain.provider

import javax.inject.Inject
import javax.inject.Singleton

/** Metadaten zu einem Modell: ID, Anzeigename, Kontextfenster, ungefähre Kosten pro 1k Token. */
data class ModelInfo(
    val id: String,
    val name: String,
    val contextWindow: Int,
    val costPer1kInputUsd: Double = 0.0,
    val costPer1kOutputUsd: Double = 0.0,
)

/**
 * Statischer Katalog bekannter Modelle pro Provider. Dient als Auswahl im UI und als
 * Fallback, wenn kein Modell explizit konfiguriert ist. IDs können jederzeit überschrieben
        werden (self-hosted / OpenRouter).
 */
@Singleton
class ProviderModelCatalog @Inject constructor() {

    private val models: Map<String, List<ModelInfo>> = mapOf(
        "openai" to listOf(
            ModelInfo("gpt-4o-mini", "GPT-4o mini", 128_000, 0.00015, 0.0006),
            ModelInfo("gpt-4o", "GPT-4o", 128_000, 0.005, 0.015),
            ModelInfo("gpt-3.5-turbo", "GPT-3.5 Turbo", 16_384, 0.0005, 0.0015),
        ),
        "anthropic" to listOf(
            ModelInfo("claude-3-5-sonnet-20241022", "Claude 3.5 Sonnet", 200_000, 0.003, 0.015),
            ModelInfo("claude-3-haiku-20240307", "Claude 3 Haiku", 200_000, 0.00025, 0.00125),
        ),
        "gemini" to listOf(
            ModelInfo("gemini-1.5-flash", "Gemini 1.5 Flash", 1_000_000, 0.000075, 0.0003),
            ModelInfo("gemini-1.5-pro", "Gemini 1.5 Pro", 2_000_000, 0.00125, 0.005),
        ),
        "deepseek" to listOf(
            ModelInfo("deepseek-chat", "DeepSeek Chat", 128_000, 0.00014, 0.00028),
            ModelInfo("deepseek-coder", "DeepSeek Coder", 128_000, 0.00014, 0.00028),
        ),
        "openrouter" to listOf(
            ModelInfo("openrouter/auto", "OpenRouter Auto (empfohlenes Modell)", 0),
            ModelInfo("anthropic/claude-3.5-sonnet", "Claude 3.5 Sonnet (via OpenRouter)", 200_000),
            ModelInfo("google/gemini-1.5-flash", "Gemini 1.5 Flash (via OpenRouter)", 1_000_000),
        ),
        "nvidia_nim" to listOf(
            ModelInfo("meta/llama-3.1-8b-instruct", "Llama 3.1 8B Instruct (NIM)", 128_000),
            ModelInfo("meta/llama-3.1-70b-instruct", "Llama 3.1 70B Instruct (NIM)", 128_000),
        ),
        "kilo_gateway" to listOf(
            ModelInfo("kilo-default", "Kilo Gateway Default", 0),
        ),
        "self_hosted" to listOf(
            ModelInfo("local-model", "Lokales Modell (Ollama / LM Studio)", 0),
        ),
    )

    fun modelsFor(providerId: String): List<ModelInfo> =
        models[providerId] ?: emptyList()

    fun defaultFor(providerId: String): String =
        modelsFor(providerId).firstOrNull()?.id ?: ""
}