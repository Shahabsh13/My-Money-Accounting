package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.ChequeDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Cheque
import com.maymoney.app.domain.repository.ChequeRepository

/** پیاده‌سازی Room برای [ChequeRepository]. */
class ChequeRepositoryImpl(
    private val dao: ChequeDao,
    private val transactionRunner: TransactionRunner,
) : ChequeRepository {
    override suspend fun getAll(): List<Cheque> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<Cheque>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()
}
