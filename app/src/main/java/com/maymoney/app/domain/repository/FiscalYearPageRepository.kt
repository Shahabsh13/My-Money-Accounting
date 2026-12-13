package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.FiscalPeriodRecord

/**
 * خواندن فقط-خواندنی دادهٔ صفحهٔ «سال مالی و دوره‌ها» (بند ۶). هیچ متد نوشتنی ندارد: برخلاف `vS` در WebView، فهرست
 * پیش‌فرض هرگز ذخیره نمی‌شود و `hesabno:currency` خوانده نمی‌شود.
 */
interface FiscalYearPageRepository {
    /** سطرهای `fiscal_years` به ترتیب اصلی با فیلدهای صفحه. */
    suspend fun getPeriods(): List<FiscalPeriodRecord>

    /** `hesabno:active_fiscal_year_id`. */
    suspend fun getActiveFiscalYearId(): String?

    /** `hesabno:numFormat || hesabno:number_format`. */
    suspend fun getNumberFormat(): String?

    /** تعداد کل اسناد (`hesabno:transactions.length`). */
    suspend fun getDocumentCount(): Int
}
