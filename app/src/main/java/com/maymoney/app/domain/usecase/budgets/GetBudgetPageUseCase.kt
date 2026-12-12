package com.maymoney.app.domain.usecase.budgets

import com.maymoney.app.domain.model.BudgetPageSource
import com.maymoney.app.domain.repository.BudgetPageRepository
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * دادهٔ فقط-خواندنی صفحهٔ «بودجه‌بندی هوشمند» (۵k): بودجه‌ها، اسناد ماه امروز ([today]، `Rt` تهران) و سرفصل‌ها.
 * دستهٔ سند اصلی رسیدهای برگشت وجه بی‌گروه از [ledgerRepository] (تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۰، سؤال ۲). هیچ چیز نمی‌نویسد؛ نما را [BudgetPageRules.view] بدون دیتابیس می‌سازد. کار دیتابیس روی Dispatcher خود مخزن‌هاست.
 */
class GetBudgetPageUseCase(
    private val repository: BudgetPageRepository,
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
) {
    suspend operator fun invoke(today: String): BudgetPageSource {
        val period = BudgetPageRules.period(today)
        val documents = repository.getMonthDocuments(period.prefix)
        val refundNumbers = documents
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        return BudgetPageSource(
            budgets = repository.getBudgets(),
            documents = documents,
            accounts = accounts.accounts(),
            today = today,
            refundCategories = refundNumbers.associateWith { ledgerRepository.refundSourceCategory(it) },
        )
    }
}
