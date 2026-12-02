package com.androcoder.data.repository

import com.androcoder.data.db.UsageDao
import com.androcoder.data.db.UsageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class UsageStats(
    val providerId: String,
    val model: String,
    val accountId: Long,
    val inputTokens: Long,
    val outputTokens: Long,
    val requests: Long,
)

@Singleton
class UsageRepository @Inject constructor(
    private val dao: UsageDao,
) {
    fun observeAll(): Flow<List<UsageStats>> = dao.observeAll().map { list ->
        list.map {
            UsageStats(
                providerId = it.providerId,
                model = it.model,
                accountId = it.accountId,
                inputTokens = it.inputTokens,
                outputTokens = it.outputTokens,
                requests = it.requests,
            )
        }
    }

    suspend fun record(providerId: String, model: String, accountId: Long, input: Int?, output: Int?) {
        val existing = dao.get(providerId, model, accountId)
        if (existing != null) {
            dao.update(
                existing.copy(
                    inputTokens = existing.inputTokens + (input ?: 0),
                    outputTokens = existing.outputTokens + (output ?: 0),
                    requests = existing.requests + 1,
                ),
            )
        } else {
            dao.insert(
                UsageEntity(
                    providerId = providerId,
                    model = model,
                    accountId = accountId,
                    inputTokens = (input ?: 0).toLong(),
                    outputTokens = (output ?: 0).toLong(),
                    requests = 1,
                ),
            )
        }
    }
}