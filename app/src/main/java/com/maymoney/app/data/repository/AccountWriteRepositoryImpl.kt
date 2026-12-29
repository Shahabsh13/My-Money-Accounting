package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.AccountWriteDao
import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.AccountRecordMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountRecord
import com.maymoney.app.domain.repository.AccountWriteRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * نوشتن سرفصل‌های `hesabno:accounts_v5` در پایگاه پیش‌نمایش Native (فاز C، C-3)؛ هرگز `kv_store`/WebView. هر نوشتن در یک
 * تراکنش Room؛ حذف و «برگرداندن» کل کلید را با ترتیب پیوسته بازنویسی می‌کنند (فهرست سرفصل‌ها کوچک است). کلیدهای دیگر جدول
 * (`hesabno:accounts` قدیمی) دست نمی‌خورند.
 */
class AccountWriteRepositoryImpl(
    private val dao: AccountWriteDao,
    private val runner: TransactionRunner,
    /** آزمون‌های ViewModel همان dispatcher اصلی را می‌دهند تا نوشتن هم‌گام بماند (مثل [BudgetWriteRepositoryImpl]). */
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val sourceKey: String = LedgerAccountsSource.ACCOUNTS_KEY,
    /**
     * B155: با تغییر نام سرفصل، اسناد پیوندخورده با **شناسهٔ** آن نام تازه را می‌گیرند (null فقط در آزمون‌های JVM بی جدول اسناد؛ آن‌جا
     * رفتار پیشین).
     */
    private val linker: AccountLinker? = null,
) : AccountWriteRepository {
    override suspend fun records(): List<AccountRecord> =
        withContext(ioDispatcher) { dao.getBySource(sourceKey).map { AccountRecordMapper.record(it.toDomain()) } }

    override suspend fun replace(position: Int, record: AccountRecord): Boolean = withContext(ioDispatcher) {
        var replaced = false
        runner.inTransaction { replaced = replaceOne(position, record) }
        replaced
    }

    override suspend fun update(records: List<AccountRecord>, keys: Set<String>) = withContext(ioDispatcher) {
        runner.inTransaction { records.forEach { replaceOne(it.position, it, keys) } }
    }

    private suspend fun replaceOne(position: Int, record: AccountRecord, keys: Collection<String> = AccountRecordMapper.FORM_KEYS): Boolean {
        val current = dao.getAt(sourceKey, position) ?: return false
        val account = AccountRecordMapper.account(record, position, sourceKey, current.toDomain(), keys)
        val write: suspend () -> Unit = { dao.update(account.toEntity().copy(rowId = current.rowId)) }
        if (linker != null && sourceKey == LedgerAccountsSource.ACCOUNTS_KEY && current.name != account.name) {
            linker.rename(current.jsId, account.name, write)
        } else {
            write()
        }
        return true
    }

    override suspend fun append(record: AccountRecord): Int = withContext(ioDispatcher) {
        var position = 0
        runner.inTransaction {
            position = dao.countBySource(sourceKey)
            dao.insert(AccountRecordMapper.account(record, position, sourceKey).toEntity())
        }
        position
    }

    override suspend fun delete(positions: List<Int>): List<Account> = withContext(ioDispatcher) {
        var removed: List<Account> = emptyList()
        runner.inTransaction {
            val all = dao.getBySource(sourceKey).map { it.toDomain() }
            removed = all.filter { it.position in positions }
            if (removed.isNotEmpty()) rewrite(all.filter { it.position !in positions })
        }
        removed
    }

    override suspend fun restore(removed: List<Account>) = withContext(ioDispatcher) {
        runner.inTransaction {
            val list = dao.getBySource(sourceKey).map { it.toDomain() }.toMutableList()
            removed.sortedBy { it.position }.forEach { list.add(it.position.coerceIn(0, list.size), it) }
            rewrite(list)
        }
    }

    private suspend fun rewrite(items: List<Account>) {
        dao.deleteBySource(sourceKey)
        dao.insertAll(items.mapIndexed { i, a -> a.copy(position = i, sourceKey = sourceKey).toEntity() })
    }

    override suspend fun usedNames(): Set<String> = withContext(ioDispatcher) { dao.usedNames().toSet() }
}
