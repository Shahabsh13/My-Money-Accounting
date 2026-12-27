package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.ReportsMode
import com.maymoney.app.domain.repository.ReportsAdvancedRepository

/** حالت اول «گزارش‌ها» از `hesabno:reportsMode` (تصمیم ۸ بند ۹؛ نوشتن با لمس «ساده»/«پیشرفته» از فاز C، C-8b3، در `EditReportsPreferencesUseCase`). */
class GetReportsModeUseCase(private val repository: ReportsAdvancedRepository) {
    suspend operator fun invoke(): ReportsMode = ReportsModeRules.mode(repository.storedValue(ReportsModeRules.KEY_REPORTS_MODE))
}
