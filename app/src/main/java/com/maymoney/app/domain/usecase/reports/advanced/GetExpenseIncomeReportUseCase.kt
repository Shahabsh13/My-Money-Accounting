package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.ExpenseIncomeMonth
import com.maymoney.app.domain.model.ExpenseIncomeReport
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * «گزارش هزینه و درآمد» فقط-خواندنی ([ExpenseIncomeRules]): اسناد «اول ماه قبل تا پایان ماه بعد» با یک خواندن محدود (`BETWEEN`)،
 * سرفصل‌های `accounts_v5`، فیلدهای `extraJson` حساب ([extra]: bankName، customTitle، accountNumber، icon، emoji)، کلیدهای لوگوی
 * رسمی بانک و دستهٔ سند اصلی فقط برای رسیدهای برگشت وجه بی‌گروه (تصمیم ۲). هیچ چیز نمی‌نویسد.
 */
class GetExpenseIncomeReportUseCase(
    private val repository: ReportsAdvancedRepository,
    private val accounts: LedgerAccountsSource,
    private val logos: BankLogoRepository? = null,
    private val extra: (Account, String) -> String? = { _, _ -> null },
) {
    suspend fun accounts(): List<Account> = accounts.accounts()

    suspend operator fun invoke(month: ExpenseIncomeMonth): ExpenseIncomeReport {
        val previous = ExpenseIncomeRules.shift(month, -1)
        val next = ExpenseIncomeRules.shift(month, 1)
        val docs = repository.documentsBetween("${previous.key}/01", "${next.key}/31")
        val refundNumbers = docs.map { it.document }
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        val refunds = refundNumbers.associateWith { repository.refundSourceCategory(it) }
        return ExpenseIncomeRules.report(
            month, docs, accounts.accounts(), ExpenseIncomeRules.AccountText { a, k -> extra(a, k) }, logos?.keys().orEmpty(),
        ) { refunds[it] }
    }
}
