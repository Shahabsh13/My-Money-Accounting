package com.maymoney.app.domain.usecase.budgets

import com.maymoney.app.domain.model.BudgetPageSource
import com.maymoney.app.domain.repository.BudgetPageRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * دادهٔ فقط-خواندنی صفحهٔ «بودجه‌بندی هوشمند» (۵k): بودجه‌ها، اسناد ماه امروز ([today]، `Rt` تهران) و سرفصل‌ها.
 * هیچ چیز نمی‌نویسد؛ نما را [BudgetPageRules.view] بدون دیتابیس می‌سازد. کار دیتابیس روی Dispatcher خود مخزن‌هاست.
 */
class GetBudgetPageUseCase(
    private val repository: BudgetPageRepository,
    private val accounts: LedgerAccountsSource,
) {
    suspend operator fun invoke(today: String): BudgetPageSource {
        val period = BudgetPageRules.period(today)
        return BudgetPageSource(
            budgets = repository.getBudgets(),
            documents = repository.getMonthDocuments(period.prefix),
            accounts = accounts.accounts(),
            today = today,
        )
    }
}
