package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.AccountDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.repository.AccountRepository

/** پیاده‌سازی Room برای [AccountRepository]. */
class AccountRepositoryImpl(
    private val dao: AccountDao,
    private val transactionRunner: TransactionRunner,
) : AccountRepository {
    override suspend fun getAll(): List<Account> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<Account>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()

    override suspend fun getBySource(sourceKey: String): List<Account> = dao.getBySource(sourceKey).map { it.toDomain() }
}
