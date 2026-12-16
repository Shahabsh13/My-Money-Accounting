package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.FinancialSummary
import com.maymoney.app.domain.model.FinancialSummaryPeriod
import com.maymoney.app.domain.model.FinancialSummarySelection
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * «خلاصه گزارش مالی» فقط-خواندنی ([FinancialSummaryRules]): اسناد «دورهٔ قبل تا پایان دورهٔ جاری» با یک خواندن محدود
 * (`BETWEEN`)، سرفصل‌های `accounts_v5` و دستهٔ سند اصلی فقط برای رسیدهای برگشت وجه بی‌گروه (تصمیم ۲). هیچ چیز نمی‌نویسد.
 */
class GetFinancialSummaryUseCase(
    private val repository: ReportsAdvancedRepository,
    private val accounts: LedgerAccountsSource,
) {
    /** سرفصل‌های `accounts_v5` (برگهٔ انتخاب و نشان ردیف‌ها). */
    suspend fun accounts(): List<Account> = accounts.accounts()

    suspend operator fun invoke(selection: FinancialSummarySelection, period: FinancialSummaryPeriod): FinancialSummary {
        val from = minOf(period.start, period.previousStart)
        val to = maxOf(period.end, period.previousEnd)
        val docs = if (from <= to) repository.documentsBetween(from, to) else emptyList()
        val refundNumbers = docs.map { it.document }
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        val refunds = refundNumbers.associateWith { repository.refundSourceCategory(it) }
        return FinancialSummaryRules.summary(selection, period, docs, accounts.accounts()) { refunds[it] }
    }
}
