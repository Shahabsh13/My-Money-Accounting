package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.HomeQuickLists
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.repository.RecurringRuleRepository
import com.maymoney.app.domain.repository.ShortcutRepository

/**
 * فهرست‌های ویجت‌های «میانبرهای سریع» و «تراکنش‌های دوره‌ای و سررسیدها» (`oe`/`Te` داشبورد):
 * همهٔ میانبرها و `u.filter(status === "active" || !status)`.
 * B237 (۲۰۲۷-۰۱-۰۲): کلید فعال/غیرفعال میانبر برداشته شد ⇒ فیلد `enabled` نادیده گرفته می‌شود (در پایگاه و پشتیبان دست‌نخورده می‌ماند
 * تا قالب پشتیبان سازگار بماند) و میانبرهای غیرفعال پیشین هم در داشبورد دیده می‌شوند (WebView: `a.filter(enabled)`).
 */
class GetHomeQuickListsUseCase(
    private val shortcuts: ShortcutRepository,
    private val recurring: RecurringRuleRepository,
    private val loans: LoanRepository? = null,
) {
    suspend operator fun invoke(): HomeQuickLists = HomeQuickLists(
        shortcuts = shortcuts.getAll(),
        recurring = recurring.getAll().filter { it.status.isNullOrEmpty() || it.status == "active" },
        activeLoans = loans?.getAll()?.count { it.status.isNullOrEmpty() || it.status == "active" } ?: 0,
    )
}
