package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.RecurringRuleDao
import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.RecurringWriteMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.RecurringWriteRepository
import com.maymoney.app.domain.usecase.recurring.RecurringWriteRules
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * نوشتن جدول `recurring_rules` پایگاه پیش‌نمایش Native (فاز C، C-7)، و سند «ثبت نوبت جاری» در ابتدای `transactions` (مثل `Fe`:
 * `[L, ...se]`) هم‌زمان با قاعدهٔ بعدی در یک تراکنش Room؛ هرگز `kv_store`/WebView. قلم‌های دست‌نخورده بازنویسی نمی‌شوند.
 */
class RecurringWriteRepositoryImpl(
    private val dao: RecurringRuleDao,
    private val transactions: TransactionDao,
    private val runner: TransactionRunner,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : RecurringWriteRepository {
    override suspend fun rules(): List<RecurringRule> = withContext(ioDispatcher) { dao.getAll().map { it.toDomain() } }

    override suspend fun insertFirst(rule: RecurringRule) = withContext(ioDispatcher) {
        runner.inTransaction {
            dao.shiftPositions(0, 1)
            dao.insert(RecurringWriteMapper.newRule(rule, 0).toEntity())
        }
    }

    override suspend fun replaceAt(position: Int, rule: RecurringRule, carried: Set<String>): Boolean = withContext(ioDispatcher) {
        var done = false
        runner.inTransaction {
            val current = dao.getAt(position)
            if (current != null) {
                val merged = RecurringWriteMapper.editRule(rule, current.toDomain(), RecurringWriteRules.FORM_KEYS, carried, position)
                dao.update(merged.toEntity().copy(rowId = current.rowId))
                done = true
            }
        }
        done
    }

    override suspend fun updateAt(position: Int, rule: RecurringRule): Boolean = withContext(ioDispatcher) {
        var done = false
        runner.inTransaction { done = update(position, rule) }
        done
    }

    private suspend fun update(position: Int, rule: RecurringRule): Boolean {
        val current = dao.getAt(position) ?: return false
        dao.update(RecurringWriteMapper.updateRule(rule, position).toEntity().copy(rowId = current.rowId))
        return true
    }

    override suspend fun deleteAt(position: Int): Boolean = withContext(ioDispatcher) {
        var done = false
        runner.inTransaction {
            if (dao.getAt(position) != null) {
                dao.deleteAt(position)
                dao.shiftPositions(position + 1, -1)
                done = true
            }
        }
        done
    }

    override suspend fun register(position: Int, rule: RecurringRule, document: Transaction): Boolean = withContext(ioDispatcher) {
        var done = false
        runner.inTransaction {
            if (dao.getAt(position) != null) {
                transactions.shiftPositions(0, 1)
                transactions.insertAll(listOf(document.copy(position = 0).toEntity()))
                done = update(position, rule)
            }
        }
        done
    }
}
