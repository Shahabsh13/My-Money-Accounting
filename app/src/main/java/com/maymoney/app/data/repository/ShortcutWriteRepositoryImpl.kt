package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.ShortcutDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.RecurringWriteMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.repository.ShortcutEditRepository
import com.maymoney.app.domain.repository.ShortcutWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * میانبرها فقط در جدول `shortcuts` پایگاه دادهٔ Native؛ هرگز `kv_store`: «ذخیره به عنوان میانبر در داشبورد» فرم سند (فاز C،
 * C-2) و نوشتن‌های صفحهٔ «مدیریت میانبرها» (C-7، هر تغییر چندسطری در یک تراکنش [runner]).
 */
class ShortcutWriteRepositoryImpl(
    private val dao: ShortcutDao,
    private val runner: TransactionRunner? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ShortcutWriteRepository, ShortcutEditRepository {
    override suspend fun count(): Int = withContext(ioDispatcher) { dao.count() }

    override suspend fun append(shortcut: Shortcut) = withContext(ioDispatcher) {
        dao.insertAll(listOf(shortcut.toEntity()))
        Unit
    }

    private suspend fun atomic(block: suspend () -> Unit) {
        val r = runner
        if (r != null) r.inTransaction(block) else block()
    }

    override suspend fun shortcuts(): List<Shortcut> =
        withContext(ioDispatcher) { dao.getAll().map { RecurringWriteMapper.shortcutForForm(it.toDomain()) } }

    override suspend fun replaceAt(position: Int, shortcut: Shortcut): Boolean = withContext(ioDispatcher) {
        var done = false
        atomic {
            val current = dao.getAt(position)
            if (current != null) {
                val merged = RecurringWriteMapper.editShortcut(shortcut, current.toDomain(), position)
                dao.update(merged.toEntity().copy(rowId = current.rowId))
                done = true
            }
        }
        done
    }

    override suspend fun toggleAt(position: Int): Boolean = withContext(ioDispatcher) {
        var done = false
        atomic {
            val current = dao.getAt(position)
            if (current != null) {
                dao.update(RecurringWriteMapper.toggleShortcut(current.toDomain(), position).toEntity().copy(rowId = current.rowId))
                done = true
            }
        }
        done
    }

    override suspend fun move(position: Int, delta: Int): Boolean = withContext(ioDispatcher) {
        var done = false
        atomic {
            val a = dao.getAt(position)
            val b = dao.getAt(position + delta)
            if (a != null && b != null && delta != 0) {
                dao.update(a.copy(position = position + delta))
                dao.update(b.copy(position = position))
                done = true
            }
        }
        done
    }

    override suspend fun deleteAt(position: Int): Boolean = withContext(ioDispatcher) {
        var done = false
        atomic {
            if (dao.getAt(position) != null) {
                dao.deleteAt(position)
                dao.shiftPositions(position + 1, -1)
                done = true
            }
        }
        done
    }
}
