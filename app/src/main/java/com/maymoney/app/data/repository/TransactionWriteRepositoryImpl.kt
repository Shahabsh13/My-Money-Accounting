package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پیاده‌سازی Room [TransactionWriteRepository] و [TransactionEditRepository] (۵د و فاز C): فقط جدول `transactions` پایگاه دادهٔ
 * Native؛ سند ساده ردیف `transaction_legs` ندارد. هر تغییر چندسطری در یک تراکنش [runner] است.
 */
class TransactionWriteRepositoryImpl(
    private val dao: TransactionDao,
    private val runner: TransactionRunner = DirectRunner,
) : TransactionWriteRepository, TransactionEditRepository {
    /**
     * سند تازه مثل `Fe` در `App` (`re(se => [L, ...se])`) **در ابتدای** آرایه می‌نشیند: ترتیب بقیه یکی زیاد و سند تازه ترتیب ۰
     * می‌گیرد (۵د آن را به انتها می‌افزود؛ اصلاح C-1).
     */
    override suspend fun append(transaction: Transaction): Transaction = withContext(Dispatchers.IO) {
        val placed = transaction.copy(position = 0)
        runner.inTransaction {
            dao.shiftPositions(0, 1)
            dao.insertAll(listOf(placed.toEntity()))
        }
        placed
    }

    /** بدون ردیف‌های سند مرکب (C-1 فقط سند ساده را ویرایش یا حذف می‌کند). */
    override suspend fun getAt(position: Int): Transaction? = withContext(Dispatchers.IO) { dao.getAt(position)?.toDomain() }

    override suspend fun getReferenceCandidates(): List<Transaction> = withContext(Dispatchers.IO) {
        dao.getReferenceCandidates().map { it.toDomain() }
    }

    override suspend fun getByDocumentKeys(keys: List<String>): List<Transaction> = withContext(Dispatchers.IO) {
        keys.distinct().chunked(MAX_KEYS).flatMap { dao.getByDocumentKeys(it, it) }.distinctBy { it.rowId }.sortedBy { it.position }.map { it.toDomain() }
    }

    override suspend fun replaceAt(position: Int, transaction: Transaction): Transaction = withContext(Dispatchers.IO) {
        val placed = transaction.copy(position = position)
        runner.inTransaction {
            val existing = checkNotNull(dao.getAt(position)) { "no document at $position" }
            check(existing.compoundSourcesLegCount == null && existing.compoundDestinationsLegCount == null) {
                "compound documents are not editable from the simple form"
            }
            dao.update(placed.toEntity().copy(rowId = existing.rowId))
        }
        placed
    }

    override suspend fun deleteAt(position: Int, updated: List<Transaction>) = withContext(Dispatchers.IO) {
        runner.inTransaction {
            for (t in updated) {
                val row = dao.getAt(t.position) ?: continue
                dao.update(t.toEntity().copy(rowId = row.rowId, compoundSourcesLegCount = row.compoundSourcesLegCount,
                    compoundDestinationsLegCount = row.compoundDestinationsLegCount, compoundSourcesJson = row.compoundSourcesJson,
                    compoundDestinationsJson = row.compoundDestinationsJson))
            }
            dao.deleteAt(position)
            dao.shiftPositions(position + 1, -1)
        }
    }

    /** اجرای مستقیم (آزمون‌های JVM بدون Room). */
    private object DirectRunner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    private companion object {
        /** دو فهرست هم‌اندازه در یک کوئری؛ زیر سقف ۹۹۹ پارامتر SQLite. */
        const val MAX_KEYS = 400
    }
}
