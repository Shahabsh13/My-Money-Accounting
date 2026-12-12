package com.maymoney.app.domain.usecase.cheques

import com.maymoney.app.domain.model.ChequePageSource
import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeTypeFilter
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.ChequePageRepository

/**
 * دادهٔ فقط-خواندنی صفحهٔ «مدیریت چک‌ها» (۵i): اسناد دارای چک، پرداخت‌های جایگزین و لوگوی
 * بانک‌هایی که متن حسابشان «بانک X» است. `hesabno:currency` خوانده نمی‌شود (Native کاملاً ریالی، تصمیم ۱۴۰۵/۰۹/۲۱). هیچ چیز نمی‌نویسد؛ کار دیتابیس روی Dispatcher خود مخزن‌هاست.
 * نمای هر زبانه/فیلتر را [ChequePageRules.view] بدون دیتابیس از همین منبع می‌سازد.
 */
class GetChequePageUseCase(
    private val cheques: ChequePageRepository,
    private val logos: BankLogoRepository,
) {
    suspend operator fun invoke(): ChequePageSource {
        val records = cheques.getChequeRecords()
        val replacements = cheques.getReplacementPayments()
        val base = ChequePageSource(records, replacements)
        val keys = ChequePageRules.view(base, ChequeTypeFilter.ALL, ChequeStatusFilter.ALL, "").cards.mapNotNull { it.bankLogoKey }.toSet()
        val found = keys.mapNotNull { key -> logos.logo(key)?.let { key to it } }.toMap()
        return base.copy(bankLogos = found)
    }
}
