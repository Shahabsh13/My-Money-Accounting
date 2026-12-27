package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.ReportsMode
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.repository.ReportsPreferencesWriteRepository
import com.maymoney.app.domain.usecase.reports.advanced.ReportsModeRules

/**
 * نوشتن ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (فاز C، برش C-8b3)، فقط در `stored_values` پایگاه پیش‌نمایش:
 * باز شدن صفحه ⇒ `hesabno:reports_dateFilter` (`aq`)؛ هر وضعیت گزارش ساده تا وقتی دیده می‌شود ⇒ `hesabno:simpleReports_*` (`rq`)؛
 * لمس «ساده»/«پیشرفته» ⇒ `hesabno:reportsMode`.
 */
class EditReportsPreferencesUseCase(private val repository: ReportsPreferencesWriteRepository) {
    /** `useEffect([p])` صفحهٔ `aq` هنگام باز شدن. */
    suspend fun openPage() {
        val stored = repository.get(ReportsPreferenceRules.KEY_DATE_FILTER)
        val value = ReportsPreferenceRules.dateFilter(stored)
        if (stored != value) repository.save(ReportsPreferenceRules.KEY_DATE_FILTER, value)
    }

    /** `useEffect` ذخیرهٔ `rq`. */
    suspend fun saveSimpleReport(settings: SimpleReportSettings) = repository.saveSimpleReports(settings)

    /** دکمهٔ «ساده»/«پیشرفته» (`__safeSet("hesabno:reportsMode", …)` حتی برای دکمهٔ فعال). */
    suspend fun saveMode(mode: ReportsMode) = repository.save(ReportsModeRules.KEY_REPORTS_MODE, mode.raw)
}
