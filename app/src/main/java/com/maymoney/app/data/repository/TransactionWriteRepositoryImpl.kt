package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.TransactionWriteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پیاده‌سازی Room [TransactionWriteRepository] (۵د، آزمایشی): فقط جدول `transactions` پایگاه دادهٔ Native؛ سند ساده
 * ردیف `transaction_legs` ندارد.
 */
class TransactionWriteRepositoryImpl(private val dao: TransactionDao) : TransactionWriteRepository {
    override suspend fun append(transaction: Transaction): Transaction = withContext(Dispatchers.IO) {
        val placed = transaction.copy(position = dao.count())
        dao.insertAll(listOf(placed.toEntity()))
        placed
    }
}
