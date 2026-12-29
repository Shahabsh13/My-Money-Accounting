package com.maymoney.app.domain.model

/**
 * درخواست «بستن سال مالی» (`G4` در `067-inline.js`؛ فاز C، C-9 بخش ۲). [mode] `"auto"` («بستن و ایجاد دوره جدید») یا `"manual"` («تایید و
 * صدور اسناد» پنجرهٔ چهارمرحله‌ای). مقدار خالی یا null مثل `c || g.closingDate` در WebView به پیش‌فرض پیش‌نمایش برمی‌گردد.
 */
data class FiscalCloseRequest(
    val mode: String,
    val closingDate: String? = null,
    val closingNotes: String? = null,
    val profitDestinationAccount: String? = null,
    val newYearTitle: String? = null,
    val newYearStartDate: String? = null,
    val newYearEndDate: String? = null,
) {
    companion object {
        const val AUTO = "auto"
        const val MANUAL = "manual"
    }
}
