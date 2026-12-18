package com.maymoney.app.data.repository

import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.StatementDocumentMapper
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import com.maymoney.app.domain.usecase.reports.advanced.ReportsModeRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پیاده‌سازی فقط-خواندنی [ReportsAdvancedRepository] روی Room: `TransactionDao.getBetweenDates` (از طریق
 * [TransactionRepository])، `LedgerDao.refundSourceCategory` و `StoredValueDao.get`، همه روی `Dispatchers.IO`. فقط کلیدهای
 * مجاز خوانده می‌شوند.
 */
class ReportsAdvancedRepositoryImpl(
    private val transactions: TransactionRepository,
    private val ledger: LedgerRepository,
    private val storedValues: StoredValueRepository,
) : ReportsAdvancedRepository {
    override suspend fun documentsBetween(fromDate: String, toDate: String): List<ReportDocument> = withContext(Dispatchers.IO) {
        transactions.getBetweenDates(fromDate, toDate).map {
            ReportDocument(LedgerDocumentMapper.fromTransaction(it), TransactionSortKey(it.position, it.id, it.documentNumber, it.date, it.time))
        }
    }

    override suspend fun statementDocumentsBetween(fromDate: String, toDate: String): List<StatementDocument> = withContext(Dispatchers.IO) {
        transactions.getBetweenDates(fromDate, toDate).map(StatementDocumentMapper::fromTransaction)
    }

    override suspend fun refundSourceCategory(documentNumber: String): String? =
        withContext(Dispatchers.IO) { ledger.refundSourceCategory(documentNumber) }

    override suspend fun storedValue(key: String): String? {
        require(key == ReportsModeRules.KEY_REPORTS_MODE || key in ReportPeriodRules.KEYS) { "key not readable by reports: $key" }
        return withContext(Dispatchers.IO) { storedValues.get(key)?.rawValue }
    }
}
