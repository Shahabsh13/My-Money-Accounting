package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.HomeQuickLists
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.repository.RecurringRuleRepository
import com.maymoney.app.domain.repository.ShortcutRepository

/**
 * فهرست‌های ویجت‌های «میانبرهای سریع» و «تراکنش‌های دوره‌ای و سررسیدها» (`oe`/`Te` داشبورد):
 * `a.filter(enabled)` و `u.filter(status === "active" || !status)`.
 * `enabled` غیربولی (در extraJson) فقط وقتی true است که بولی true باشد.
 */
class GetHomeQuickListsUseCase(
    private val shortcuts: ShortcutRepository,
    private val recurring: RecurringRuleRepository,
    private val loans: LoanRepository? = null,
) {
    suspend operator fun invoke(): HomeQuickLists = HomeQuickLists(
        shortcuts = shortcuts.getAll().filter { it.enabled == true },
        recurring = recurring.getAll().filter { it.status.isNullOrEmpty() || it.status == "active" },
        activeLoans = loans?.getAll()?.count { it.status.isNullOrEmpty() || it.status == "active" } ?: 0,
    )
}
