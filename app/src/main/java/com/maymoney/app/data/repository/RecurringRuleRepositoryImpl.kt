package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.RecurringRuleDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.repository.RecurringRuleRepository

/** پیاده‌سازی Room برای [RecurringRuleRepository]. */
class RecurringRuleRepositoryImpl(
    private val dao: RecurringRuleDao,
    private val transactionRunner: TransactionRunner,
) : RecurringRuleRepository {
    override suspend fun getAll(): List<RecurringRule> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<RecurringRule>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()
}
