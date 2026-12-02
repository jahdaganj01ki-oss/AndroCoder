package com.androcoder.core.model

/**
 * Supported AI providers. Each provider knows how it is wired (OpenAI-compatible vs native)
 * and what its default base URL is.
 */
enum class ProviderKind {
    OPENAI_COMPATIBLE,
    ANTHROPIC,
    GEMINI,
}

enum class Provider(val id: String, val displayName: String, val kind: ProviderKind, val defaultBaseUrl: String) {
    OPENAI("openai", "OpenAI", ProviderKind.OPENAI_COMPATIBLE, "https://api.openai.com/v1"),
    ANTHROPIC("anthropic", "Anthropic", ProviderKind.ANTHROPIC, "https://api.anthropic.com/v1"),
    GEMINI("gemini", "Google Gemini", ProviderKind.GEMINI, "https://generativelanguage.googleapis.com/v1beta"),
    DEEPSEEK("deepseek", "DeepSeek", ProviderKind.OPENAI_COMPATIBLE, "https://api.deepseek.com/v1"),
    OPENROUTER("openrouter", "OpenRouter", ProviderKind.OPENAI_COMPATIBLE, "https://openrouter.ai/api/v1"),
    NVIDIA_NIM("nvidia_nim", "NVIDIA NIM", ProviderKind.OPENAI_COMPATIBLE, "https://integrate.api.nvidia.com/v1"),
    KILO_GATEWAY("kilo_gateway", "Kilo Gateway", ProviderKind.OPENAI_COMPATIBLE, "https://api.kilo.ai/v1"),
    SELF_HOSTED("self_hosted", "Self-hosted", ProviderKind.OPENAI_COMPATIBLE, "http://10.0.2.2:11434/v1");

    companion object {
        fun fromId(id: String): Provider = entries.firstOrNull { it.id == id } ?: OPENAI
    }
}