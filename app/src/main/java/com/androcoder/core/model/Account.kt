package com.androcoder.core.model

import kotlinx.serialization.Serializable

/** A single configured account (API key) for a provider. Secrets are stored encrypted. */
@Serializable
data class Account(
    val id: Long = 0,
    val providerId: String,
    val label: String,
    val apiKey: String,
    val baseUrl: String? = null,
    val defaultModel: String? = null,
    val enabled: Boolean = true,
    // Runtime rotation state (not persisted encrypted; reset on process start).
    val cooldownUntil: Long = 0L,
    val requestCount: Long = 0L,
    val errorCount: Long = 0L,
)