package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.InstallmentDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.repository.InstallmentRepository

/** پیاده‌سازی Room برای [InstallmentRepository]. */
class InstallmentRepositoryImpl(
    private val dao: InstallmentDao,
    private val transactionRunner: TransactionRunner,
) : InstallmentRepository {
    override suspend fun getAll(): List<Installment> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<Installment>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()

    override suspend fun getForLoan(loanId: LegacyId): List<Installment> =
        dao.getForLoan(loanId.text, loanId.isNumber).map { it.toDomain() }
}
