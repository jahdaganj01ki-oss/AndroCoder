package com.androcoder.data.repository

import com.androcoder.data.db.AccountDao
import com.androcoder.data.db.AccountEntity
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupAccount(
    val providerId: String,
    val label: String,
    val apiKeyEnc: String,
    val baseUrl: String?,
    val defaultModel: String?,
    val enabled: Boolean,
)

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long,
    val accounts: List<BackupAccount>,
    val settings: AppSettings,
)

/** Export/Import als JSON. API-Keys bleiben mit dem Geräte-Keystore verschlüsselt. */
@Singleton
class BackupManager @Inject constructor(
    private val accountDao: AccountDao,
    private val settingsRepository: SettingsRepository,
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun export(): String {
        val accounts = accountDao.observeAll().first().map {
            BackupAccount(it.providerId, it.label, it.apiKeyEnc, it.baseUrl, it.defaultModel, it.enabled)
        }
        return json.encodeToString(
            BackupPayload(
                exportedAt = System.currentTimeMillis(),
                accounts = accounts,
                settings = settingsRepository.snapshot(),
            ),
        )
    }

    suspend fun import(payloadJson: String): Result<Int> = runCatching {
        val payload = json.decodeFromString<BackupPayload>(payloadJson)
        payload.accounts.forEach { a ->
            accountDao.insert(
                AccountEntity(
                    providerId = a.providerId,
                    label = a.label,
                    apiKeyEnc = a.apiKeyEnc,
                    baseUrl = a.baseUrl,
                    defaultModel = a.defaultModel,
                    enabled = a.enabled,
                ),
            )
        }
        settingsRepository.restore(payload.settings)
        payload.accounts.size
    }
}