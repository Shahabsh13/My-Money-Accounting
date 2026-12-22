package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.BudgetDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.BudgetEntryMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.BudgetEntry
import com.maymoney.app.domain.repository.BudgetWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * نوشتن جدول `budgets` پایگاه پیش‌نمایش Native (فاز C، C-6)؛ هرگز `kv_store`/WebView. هر تغییر چندسطری در یک تراکنش Room؛
 * قلم‌های دست‌نخورده بازنویسی نمی‌شوند و ترتیب‌ها پیوسته می‌مانند.
 */
class BudgetWriteRepositoryImpl(
    private val dao: BudgetDao,
    private val runner: TransactionRunner,
    /** آزمون‌های ViewModel همان dispatcher اصلی را می‌دهند تا نوشتن هم‌گام بماند (مثل [LedgerRepositoryImpl]). */
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BudgetWriteRepository {
    override suspend fun entries(): List<BudgetEntry> =
        withContext(ioDispatcher) { dao.getAll().map { BudgetEntryMapper.entry(it.toDomain()) } }

    override suspend fun insertFirst(entry: BudgetEntry) = withContext(ioDispatcher) {
        runner.inTransaction {
            dao.shiftPositions(0, 1)
            dao.insert(BudgetEntryMapper.budget(entry, 0).toEntity())
        }
    }

    override suspend fun replaceAt(position: Int, entry: BudgetEntry): Boolean = withContext(ioDispatcher) {
        var replaced = false
        runner.inTransaction {
            val current = dao.getAt(position)
            if (current != null) {
                dao.update(BudgetEntryMapper.budget(entry, position, current.toDomain()).toEntity().copy(rowId = current.rowId))
                replaced = true
            }
        }
        replaced
    }

    override suspend fun deleteAt(position: Int): Boolean = withContext(ioDispatcher) {
        var deleted = false
        runner.inTransaction {
            if (dao.getAt(position) != null) {
                dao.deleteAt(position)
                dao.shiftPositions(position + 1, -1)
                deleted = true
            }
        }
        deleted
    }

    override suspend fun replaceMonth(removePositions: List<Int>, append: List<BudgetEntry>) = withContext(ioDispatcher) {
        runner.inTransaction {
            for (position in removePositions.distinct().sortedDescending()) {
                if (dao.getAt(position) == null) continue
                dao.deleteAt(position)
                dao.shiftPositions(position + 1, -1)
            }
            val start = dao.count()
            append.forEachIndexed { i, entry -> dao.insert(BudgetEntryMapper.budget(entry, start + i).toEntity()) }
        }
    }

    override suspend fun incomeTotal(): Long = withContext(ioDispatcher) { dao.incomeTotal() }
}
