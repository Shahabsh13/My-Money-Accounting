package com.maymoney.app.domain.usecase.fiscal

import com.maymoney.app.domain.model.FiscalWriteResult
import com.maymoney.app.domain.repository.FiscalYearWriteRepository

/**
 * نوشتن‌های صفحهٔ «سال مالی و دوره‌ها» (فاز C، C-9 بخش ۱): «ثبت دوره مالی». دوره‌ها را تازه می‌خواند، [FiscalPeriodWriteRules]
 * را اجرا می‌کند و فقط با عنوان معتبر در یک تراکنش می‌نویسد. بستن اتوماتیک/دستی و بازگشایی (`G4`/`Bq`) تا تصمیم مالک (بخش ۲)
 * این‌جا نیستند. [now] = `Date.now()`.
 */
class EditFiscalYearsUseCase(
    private val repository: FiscalYearWriteRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend fun addPeriod(title: String, startDate: String, endDate: String, notes: String, today: String): FiscalWriteResult {
        if (FiscalPeriodWriteRules.isBlankTitle(title)) return FiscalWriteResult.Refused(FiscalPeriodWriteRules.EMPTY_TITLE)
        val plan = FiscalPeriodWriteRules.plan(repository.periods(), title, startDate, endDate, notes, today, now())
            ?: return FiscalWriteResult.Refused(FiscalPeriodWriteRules.EMPTY_TITLE)
        repository.addPeriod(plan)
        return FiscalWriteResult.Saved(plan.toast)
    }
}
