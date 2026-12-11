package com.maymoney.app.domain.usecase.recurring

import com.maymoney.app.domain.model.RecurringFilter
import com.maymoney.app.domain.model.RecurringPageSource
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.RecurringPageRepository

/**
 * دادهٔ فقط-خواندنی صفحهٔ دوتایی «دوره‌ای و میانبرهای سریع» (بند ۳): قواعد دوره‌ای، میانبرها و لوگوی بانک‌هایی که متن حساب
 * کارتشان «بانک X» است (069). هیچ چیز نمی‌نویسد؛ نماها را [RecurringPageRules] و [ShortcutPageRules] بدون دیتابیس می‌سازند.
 */
class GetRecurringPageUseCase(
    private val repository: RecurringPageRepository,
    private val logos: BankLogoRepository,
) {
    suspend operator fun invoke(today: String): RecurringPageSource {
        val rules = repository.getRules()
        val shortcuts = repository.getShortcuts()
        val keys = RecurringPageRules.view(rules, RecurringFilter.ALL, today).cards.mapNotNull { it.bankLogoKey }.toSet()
        val found = keys.mapNotNull { key -> logos.logo(key)?.let { key to it } }.toMap()
        return RecurringPageSource(rules = rules, shortcuts = shortcuts, today = today, bankLogos = found)
    }
}
