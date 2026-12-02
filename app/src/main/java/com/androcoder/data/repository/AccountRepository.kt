package com.androcoder.data.repository

import com.androcoder.core.crypto.KeystoreCrypto
import com.androcoder.core.model.Account
import com.androcoder.data.db.AccountDao
import com.androcoder.data.db.Mappers.toDomain
import com.androcoder.data.db.Mappers.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountRepository @Inject constructor(
    private val dao: AccountDao,
    private val crypto: KeystoreCrypto,
) {
    fun observeAll(): Flow<List<Account>> = dao.observeAll().map { list -> list.map { it.toDomain(crypto) } }

    suspend fun getByProvider(providerId: String): List<Account> =
        dao.getByProvider(providerId).map { it.toDomain(crypto) }

    suspend fun getById(id: Long): Account? = dao.getById(id)?.toDomain(crypto)

    suspend fun upsert(account: Account): Long {
        val entity = account.toEntity(crypto)
        return if (account.id == 0L) dao.insert(entity) else { dao.update(entity); account.id }
    }

    suspend fun delete(id: Long) = dao.delete(id)
}