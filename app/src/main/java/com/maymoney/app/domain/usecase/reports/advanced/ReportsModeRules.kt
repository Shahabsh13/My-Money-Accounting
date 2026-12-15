package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.ReportsMode

/**
 * حالت اول صفحهٔ «گزارش‌ها» از `hesabno:reportsMode` (تصمیم ۸ بند ۹: Native می‌خواند و در فاز A هرگز نمی‌نویسد؛ جابه‌جایی
 * فقط در حافظه است). WebView `__safeGet(...) || "simple"` را بی‌اعتبارسنجی نگه می‌دارد: هر مقدار ناشناخته (مثلاً `foo`) منوی
 * پیشرفته را **بدون هیچ دکمهٔ فعال** «ساده/پیشرفته» نشان می‌دهد ([webViewMode]، B14). Native فقط `advanced` را پیشرفته
 * می‌داند و بقیه را «ساده» (پیش‌فرض WebView).
 */
object ReportsModeRules {
    const val KEY_REPORTS_MODE = "hesabno:reportsMode"

    fun mode(raw: String?): ReportsMode = if (raw == ReportsMode.ADVANCED.raw) ReportsMode.ADVANCED else ReportsMode.SIMPLE

    /** مقدار حالت در WebView (`raw || "simple"`). */
    fun webViewMode(raw: String?): String = if (raw.isNullOrEmpty()) ReportsMode.SIMPLE.raw else raw
}
