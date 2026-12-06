package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.LoanDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.repository.LoanRepository

/** پیاده‌سازی Room برای [LoanRepository]. */
class LoanRepositoryImpl(
    private val dao: LoanDao,
    private val transactionRunner: TransactionRunner,
) : LoanRepository {
    override suspend fun getAll(): List<Loan> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<Loan>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()
}
