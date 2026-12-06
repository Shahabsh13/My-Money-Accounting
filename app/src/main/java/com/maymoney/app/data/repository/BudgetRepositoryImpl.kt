package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.BudgetDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Budget
import com.maymoney.app.domain.repository.BudgetRepository

/** پیاده‌سازی Room برای [BudgetRepository]. */
class BudgetRepositoryImpl(
    private val dao: BudgetDao,
    private val transactionRunner: TransactionRunner,
) : BudgetRepository {
    override suspend fun getAll(): List<Budget> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<Budget>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()
}
