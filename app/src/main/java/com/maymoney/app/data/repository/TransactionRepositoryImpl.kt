package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.TransactionRepository

/** پیاده‌سازی Room برای [TransactionRepository]. */
class TransactionRepositoryImpl(
    private val dao: TransactionDao,
    private val transactionRunner: TransactionRunner,
) : TransactionRepository {
    override suspend fun getAll(): List<Transaction> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<Transaction>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()

    override suspend fun getBetweenDates(fromDate: String, toDate: String): List<Transaction> =
        dao.getBetweenDates(fromDate, toDate).map { it.toDomain() }
}
