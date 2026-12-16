package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.ReportDrillDown
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * «ریز سرفصل» فقط-خواندنی ([ReportDrillDownRules]) برای ردیف [ReportDrillDown.name] و وضعیت دورهٔ خود صفحه: اسناد بازهٔ «دوره
 * قبل تا دوره بعد» با یک خواندن محدود، سرفصل‌های `accounts_v5` و دستهٔ سند اصلی فقط برای رسیدهای برگشت وجه بی‌گروه. هیچ چیز
 * نمی‌نویسد.
 */
class GetReportDrillDownUseCase(
    private val repository: ReportsAdvancedRepository,
    private val accounts: LedgerAccountsSource,
) {
    /** سرفصل‌های `accounts_v5` (نشان حساب ردیف‌ها، اسکریپت 139). */
    suspend fun accounts(): List<Account> = accounts.accounts()

    /** وضعیت اول صفحه از وضعیت جاری گزارش ساده. */
    fun initial(simple: SimpleReportSettings): SimpleReportSettings = ReportDrillDownRules.initial(simple)

    suspend operator fun invoke(name: String, settings: SimpleReportSettings, today: String): ReportDrillDown {
        val period = ReportPeriodRules.period(settings, today)
        val ranges = listOfNotNull(period.previous, period.range, period.next)
        val from = ranges.minOf { it.start }
        val to = ranges.maxOf { it.end }
        val docs = if (from <= to) repository.documentsBetween(from, to) else emptyList()
        val refundNumbers = docs.map { it.document }
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        val refunds = refundNumbers.associateWith { repository.refundSourceCategory(it) }
        return ReportDrillDownRules.drillDown(name, settings, period, docs, accounts.accounts(), today) { refunds[it] }
    }
}
