package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.FiscalNewPeriodPlan
import com.maymoney.app.domain.model.FiscalPeriodRecord

/**
 * نوشتن دوره‌های مالی در پایگاه پیش‌نمایش Native (`fiscal_years` و کلید `hesabno:active_fiscal_year_id` در `stored_values`؛ فاز C،
 * C-9). هرگز `kv_store` و هرگز `hesabno:currency`.
 */
interface FiscalYearWriteRepository {
    /** سطرهای `fiscal_years` به ترتیب اصلی با فیلدهای صفحه (همان `FiscalYearPageRepository.getPeriods`). */
    suspend fun periods(): List<FiscalPeriodRecord>

    /** جایگزینی اتمی همهٔ دوره‌ها با [FiscalNewPeriodPlan.periods] و نوشتن سال فعال (`Qh` + `B2`) در یک تراکنش. */
    suspend fun addPeriod(plan: FiscalNewPeriodPlan)
}
