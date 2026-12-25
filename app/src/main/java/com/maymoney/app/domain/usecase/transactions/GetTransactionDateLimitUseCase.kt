package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.repository.FiscalYearRepository
import com.maymoney.app.domain.repository.StoredValueRepository

/**
 * حد بالای تاریخ سند فرم ثبت (۵ه-۳، فقط-خواندنی): «امروز» یا پایان سال مالی فعال اگر زودتر است
 * ([TransactionDateLimitRules]، معادل `__hesabnoTransactionDateLimit`). سال‌ها از `fiscal_years` و شناسهٔ فعال از
 * `hesabno:active_fiscal_year_id` در `stored_values` پایگاه دادهٔ Native خوانده می‌شوند؛ هیچ نوشتنی نیست (برخلاف `vS`
 * که فهرست پیش‌فرض را ذخیره می‌کند).
 */
class GetTransactionDateLimitUseCase(
    private val fiscalYears: FiscalYearRepository,
    private val storedValues: StoredValueRepository,
) {
    suspend operator fun invoke(today: JalaliDate): JalaliDate {
        val years = fiscalYears.getAll()
        val activeId = storedValues.get(ACTIVE_FISCAL_YEAR_KEY)?.rawValue
        val end = TransactionDateLimitRules.activeFiscalEnd(years, activeId, today)
        val key = TransactionDateLimitRules.limitKey(TransactionDateLimitRules.fiscalDateKey(today.toStorageString()), end)
        return TransactionDateLimitRules.lastDayNotAfter(key) ?: today
    }

    /** C-5: کلید پایان سال مالی فعال (`__hesabnoActiveFiscalEndDate`)؛ "" یعنی بی سقف (سال بسته/ناموجود). */
    suspend fun fiscalEnd(today: JalaliDate): String =
        TransactionDateLimitRules.activeFiscalEnd(fiscalYears.getAll(), storedValues.get(ACTIVE_FISCAL_YEAR_KEY)?.rawValue, today)

    private companion object {
        const val ACTIVE_FISCAL_YEAR_KEY = "hesabno:active_fiscal_year_id"
    }
}
