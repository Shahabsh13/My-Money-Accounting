package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.SimpleReport
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * گزارش سادهٔ فقط-خواندنی «گزارش‌ها» (`rq`): وضعیت اولیه از `hesabno:simpleReports_*` در `stored_values` و گزارش هر
 * وضعیت از اسناد بازهٔ «دوره قبل تا دوره بعد» (`getBetweenDates`؛ هرگز کل اسناد) و سرفصل‌های `accounts_v5`.
 * رسید برگشت وجه بی‌`refundCategoryGroup` دستهٔ سند اصلی را از [ledgerRepository] می‌گیرد (تصمیم صاحب پروژه
 * ۱۴۰۵/۰۹/۲۰، سؤال ۲؛ فقط برای همین رسیدها، مثل خانه). هیچ چیز نمی‌نویسد؛ کار دیتابیس روی Dispatcher خود مخزن‌هاست.
 */
class GetSimpleReportUseCase(
    private val transactions: TransactionRepository,
    private val accounts: LedgerAccountsSource,
    private val storedValues: StoredValueRepository,
    private val toLedgerDocument: (Transaction) -> LedgerDocument,
    private val ledgerRepository: LedgerRepository,
) {
    /** وضعیت اولیه برای امروز تهران [today] (`yyyy/MM/dd`). */
    suspend fun settings(today: String): SimpleReportSettings {
        val stored = ReportPeriodRules.KEYS.associateWith { storedValues.get(it)?.rawValue }
        return ReportPeriodRules.initial(today) { stored[it] }
    }

    /** گزارش [settings]. */
    suspend operator fun invoke(settings: SimpleReportSettings, today: String): SimpleReport {
        val period = ReportPeriodRules.period(settings, today)
        val ranges = listOfNotNull(period.previous, period.range, period.next)
        val from = ranges.minOf { it.start }
        val to = ranges.maxOf { it.end }
        val docs = if (from <= to) transactions.getBetweenDates(from, to).map(toLedgerDocument) else emptyList()
        val refundNumbers = docs
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        val refunds = refundNumbers.associateWith { ledgerRepository.refundSourceCategory(it) }
        return SimpleReportRules.report(settings, period, docs, accounts.accounts(), today) { refunds[it] }
    }
}
