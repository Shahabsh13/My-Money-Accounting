package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.dao.TransactionLegDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.toLegEntities
import com.maymoney.app.data.mapper.legacyIdOf
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.TransactionRepository

/** پیاده‌سازی Room برای [TransactionRepository]؛ ردیف‌های سند مرکب در `transaction_legs` نوشته و خوانده می‌شوند. */
class TransactionRepositoryImpl(
    private val dao: TransactionDao,
    private val legDao: TransactionLegDao,
    private val transactionRunner: TransactionRunner,
) : TransactionRepository {
    override suspend fun getAll(): List<Transaction> = withLegs(dao.getAll(), legDao.getAll())

    override suspend fun replaceAll(items: List<Transaction>) = transactionRunner.inTransaction {
        legDao.deleteAll()
        dao.deleteAll()
        val rowIds = dao.insertAll(items.map { it.toEntity() })
        check(rowIds.size == items.size) { "inserted ${rowIds.size} of ${items.size} transactions" }
        val legs = items.indices.flatMap { index -> items[index].toLegEntities(rowIds[index]) }
        if (legs.isNotEmpty()) legDao.insertAll(legs)
    }

    override suspend fun count(): Int = dao.count()

    override suspend fun getBetweenDates(fromDate: String, toDate: String): List<Transaction> =
        withLegsFor(dao.getBetweenDates(fromDate, toDate))

    override suspend fun getWithEmbeddedCheck(): List<Transaction> = withLegsFor(dao.getWithEmbeddedCheck())

    override suspend fun getSortKeys(): List<TransactionSortKey> = dao.getSortKeys().map {
        TransactionSortKey(it.position, legacyIdOf(it.jsId, it.jsIdIsNumber), legacyIdOf(it.documentNumber, it.documentNumberIsNumber), it.date, it.time)
    }

    override suspend fun getByPositions(positions: List<Int>): List<Transaction> =
        withLegsFor(positions.distinct().chunked(SQLITE_MAX_ARGS).flatMap { dao.getByPositions(it) }.sortedBy { it.position })

    override suspend fun findFirstNonReversalByDocumentKey(key: String): Transaction? =
        dao.findFirstNonReversalByDocumentKey(key)?.let { withLegsFor(listOf(it)).single() }

    private suspend fun withLegsFor(rows: List<TransactionEntity>): List<Transaction> {
        val ids = rows.filter { it.compoundSourcesLegCount != null || it.compoundDestinationsLegCount != null }.map { it.rowId }
        val legs = ids.chunked(SQLITE_MAX_ARGS).flatMap { legDao.getForTransactions(it) }
        return withLegs(rows, legs)
    }

    private fun withLegs(rows: List<TransactionEntity>, legs: List<TransactionLegEntity>): List<Transaction> {
        val byTransaction = legs.groupBy { it.transactionId }
        return rows.map { it.toDomain(byTransaction[it.rowId].orEmpty()) }
    }

    private companion object {
        /** سقف امن پارامترهای یک کوئری SQLite روی اندرویدهای قدیمی (۹۹۹). */
        const val SQLITE_MAX_ARGS = 900
    }
}
