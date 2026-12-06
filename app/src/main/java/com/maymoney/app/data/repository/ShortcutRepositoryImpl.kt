package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.ShortcutDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.repository.ShortcutRepository

/** پیاده‌سازی Room برای [ShortcutRepository]. */
class ShortcutRepositoryImpl(
    private val dao: ShortcutDao,
    private val transactionRunner: TransactionRunner,
) : ShortcutRepository {
    override suspend fun getAll(): List<Shortcut> = dao.getAll().map { it.toDomain() }

    override suspend fun replaceAll(items: List<Shortcut>) = transactionRunner.inTransaction {
        dao.deleteAll()
        dao.insertAll(items.map { it.toEntity() })
    }

    override suspend fun count(): Int = dao.count()
}
