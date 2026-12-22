package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.query.TransactionListSql
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.legacyIdOf
import com.maymoney.app.domain.model.TransactionFilterFields
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.repository.TransactionListRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** پیاده‌سازی Room [TransactionListRepository]؛ همهٔ کوئری‌ها روی `Dispatchers.IO`. */
class TransactionListRepositoryImpl(private val dao: TransactionDao) : TransactionListRepository {
    override suspend fun getListKeys(): List<TransactionListKey> = withContext(Dispatchers.IO) {
        dao.getListKeys().map {
            TransactionListKey(
                position = it.position,
                id = legacyIdOf(it.jsId, it.jsIdIsNumber),
                documentNumber = legacyIdOf(it.documentNumber, it.documentNumberIsNumber),
                date = it.date,
                time = it.time,
                type = it.type,
                amount = it.amount,
                feeAmount = it.feeAmount,
                method = it.method,
                isReversal = it.isReversal,
                hasCheck = it.hasCheck,
                checkStatus = it.checkStatus,
                checkDebtCanceled = it.checkDebtCanceled,
            )
        }
    }

    override suspend fun searchPositions(raw: String, ascii: String, num: String): Set<Int> = withContext(Dispatchers.IO) {
        dao.searchPositions(TransactionListSql.escape(raw), TransactionListSql.escape(ascii), TransactionListSql.escape(num)).toSet()
    }

    override suspend fun getFilterFields(): List<TransactionFilterFields> = withContext(Dispatchers.IO) {
        dao.getFilterFields().map {
            TransactionFilterFields(
                position = it.position,
                type = it.type,
                method = it.method,
                hasCheck = it.hasCheck,
                account = it.account,
                destinationAccount = it.destinationAccount,
                category = it.category,
                date = it.date,
                amount = it.amount,
                title = it.title,
                description = it.description,
                project = it.project,
                familyMember = it.familyMember,
                attachment = it.attachment,
                tags = TransactionExtraFields.tags(it.extraJson),
            )
        }
    }
}
