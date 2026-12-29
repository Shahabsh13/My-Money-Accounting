package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.FiscalCloseSnapshot
import com.maymoney.app.domain.model.FiscalClosePlan
import com.maymoney.app.domain.model.FiscalNewPeriodPlan
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.model.FiscalReopenPlan

/**
 * نوشتن دوره‌های مالی در پایگاه پیش‌نمایش Native (`fiscal_years` و کلید `hesabno:active_fiscal_year_id` در `stored_values`؛ فاز C،
 * C-9). بستن/بازگشایی (بخش ۲) سرفصل‌های `hesabno:accounts_v5` و جدول‌های `transactions`/`transaction_legs` را هم در همان تراکنش می‌نویسد.
 * هرگز `kv_store` و هرگز `hesabno:currency`.
 */
interface FiscalYearWriteRepository {
    /** سطرهای `fiscal_years` به ترتیب اصلی با فیلدهای صفحه (همان `FiscalYearPageRepository.getPeriods`). */
    suspend fun periods(): List<FiscalPeriodRecord>

    /** جایگزینی اتمی همهٔ دوره‌ها با [FiscalNewPeriodPlan.periods] و نوشتن سال فعال (`Qh` + `B2`) در یک تراکنش. */
    suspend fun addPeriod(plan: FiscalNewPeriodPlan)

    /** همهٔ دادهٔ بستن/بازگشایی: دوره‌ها، سال فعال، سرفصل‌ها، اسناد زنده با ردیف‌های مرکب، مانده‌ها و بایگانی دوره‌های بسته. */
    suspend fun closeSnapshot(): FiscalCloseSnapshot = error("close is not supported by this repository")

    /** «بستن سال مالی» در یک تراکنش: دوره‌ها، سال فعال، سرفصل‌ها و پاک شدن اسناد زنده (بایگانی‌شده در سال بسته). */
    suspend fun applyClose(plan: FiscalClosePlan): Unit = error("close is not supported by this repository")

    /** «بازگشایی سال مالی» در یک تراکنش: دوره‌ها، سال فعال، سرفصل‌ها و جایگزینی اسناد زنده با اسناد بایگانی. */
    suspend fun applyReopen(plan: FiscalReopenPlan): Unit = error("reopen is not supported by this repository")
}
