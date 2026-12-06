package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.FiscalYearDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.repository.FiscalYearRepository

/** پیاده‌سازی Room برای [FiscalYearRepository]. */
class FiscalYearRepositoryImpl(
    private val dao: FiscalYearDao,
    private val transactionRunner: TransactionRunner,
) : FiscalYearRepository {
    override suspend fun getAll(): List<FiscalYear> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<FiscalYear>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()
}
