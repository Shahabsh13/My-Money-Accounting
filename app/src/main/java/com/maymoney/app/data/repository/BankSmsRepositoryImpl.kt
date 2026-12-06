package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.BankSmsDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.repository.BankSmsRepository

/** پیاده‌سازی Room برای [BankSmsRepository]. */
class BankSmsRepositoryImpl(
    private val dao: BankSmsDao,
    private val transactionRunner: TransactionRunner,
) : BankSmsRepository {
    override suspend fun getAll(): List<BankSms> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<BankSms>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()
}
