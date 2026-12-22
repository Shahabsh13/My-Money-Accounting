package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.domain.model.TransactionAdvancedFilter
import com.maymoney.app.ui.feature.reports.ReportRangePickerUi

/**
 * «فیلتر تراکنش» باز (`F9`، فاز C برش C-1c): [advanced] نمای کامل «فیلتر پیشرفته» به‌جای برگهٔ پایین، [draft] پیش‌نویس `x`
 * (فقط با «اعمال فیلتر» روی فهرست می‌نشیند)، گزینه‌های پروژه/عضو و انتخابگر بازهٔ باز (`ul`).
 */
data class TransactionFilterPanelUi(
    val advanced: Boolean = false,
    val draft: TransactionAdvancedFilter = TransactionAdvancedFilter.DEFAULT,
    val projects: List<String> = emptyList(),
    val members: List<String> = emptyList(),
    val picker: ReportRangePickerUi? = null,
)
