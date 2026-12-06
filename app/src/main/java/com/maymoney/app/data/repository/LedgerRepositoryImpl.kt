package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.LedgerDao
import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.mapper.LedgerAggregateMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.domain.model.LedgerBalanceAggregates
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerSplitAggregates
import com.maymoney.app.domain.repository.LedgerRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پیاده‌سازی Room برای [LedgerRepository]: مانده و جمع‌ها با `SUM`/`GROUP BY` در SQL؛ فقط سندهای نامنظم
 * یا سندهای هدف یک صورت‌حساب به‌صورت سطر خوانده می‌شوند. همه روی [ioDispatcher].
 */
class LedgerRepositoryImpl(
    private val dao: LedgerDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LedgerRepository {
    override suspend fun balanceAggregates(): LedgerBalanceAggregates = withContext(ioDispatcher) {
        LedgerBalanceAggregates(
            simpleBuckets = dao.balanceBuckets().map(LedgerAggregateMapper::balanceBucket),
            compoundLegSums = dao.balanceLegSums().map(LedgerAggregateMapper::legSum),
            compoundSignatures = dao.compoundSignatures().map(LedgerAggregateMapper::compoundSignature),
            irregularDocuments = withLegs(dao.irregularDocuments()),
        )
    }

    override suspend fun splitAggregates(fromDate: String?, toDate: String?): LedgerSplitAggregates = withContext(ioDispatcher) {
        val ranged = fromDate != null && toDate != null
        LedgerSplitAggregates(
            buckets = (if (ranged) dao.splitBucketsBetween(fromDate!!, toDate!!) else dao.splitBuckets())
                .map(LedgerAggregateMapper::splitBucket),
            legSums = (if (ranged) dao.splitLegSumsBetween(fromDate!!, toDate!!) else dao.splitLegSums())
                .map(LedgerAggregateMapper::legSum),
            irregularDocuments = withLegs(if (ranged) dao.irregularDocumentsBetween(fromDate!!, toDate!!) else dao.irregularDocuments()),
        )
    }

    override suspend fun referencedNames(): List<String> = withContext(ioDispatcher) { dao.referencedNames() }

    override suspend fun documentsReferencing(
        rawNames: Collection<String>,
        includeCheckDocuments: Boolean,
        includePositiveFeeDocuments: Boolean,
    ): List<LedgerDocument> = withContext(ioDispatcher) {
        val byRow = LinkedHashMap<Long, TransactionEntity>()
        rawNames.distinct().chunked(NAMES_PER_QUERY).forEach { chunk -> dao.documentsReferencing(chunk).forEach { byRow[it.rowId] = it } }
        if (includeCheckDocuments) dao.checkDocuments().forEach { byRow[it.rowId] = it }
        if (includePositiveFeeDocuments) dao.positiveFeeDocuments().forEach { byRow[it.rowId] = it }
        dao.irregularDocuments().forEach { byRow[it.rowId] = it }
        withLegs(byRow.values.sortedWith(compareBy({ it.position }, { it.rowId })))
    }

    override suspend fun refundSourceCategory(documentNumber: String): String? =
        withContext(ioDispatcher) { dao.refundSourceCategory(documentNumber) }

    private suspend fun withLegs(rows: List<TransactionEntity>): List<LedgerDocument> {
        val ids = rows.filter { it.compoundSourcesLegCount != null || it.compoundDestinationsLegCount != null }.map { it.rowId }
        val legs = ids.chunked(SQLITE_MAX_ARGS).flatMap { dao.legsFor(it) }.groupBy { it.transactionId }
        return rows.map { LedgerDocumentMapper.fromEntity(it, legs[it.rowId].orEmpty()) }
    }

    private companion object {
        /** هر نام شش بار bind می‌شود؛ ۶×۱۵۰ زیر سقف ۹۹۹ پارامتر SQLite روی اندرویدهای قدیمی. */
        const val NAMES_PER_QUERY = 150
        const val SQLITE_MAX_ARGS = 900
    }
}
