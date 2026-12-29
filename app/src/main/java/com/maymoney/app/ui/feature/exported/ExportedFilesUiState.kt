package com.maymoney.app.ui.feature.exported

import com.maymoney.app.domain.model.ExportedFileTab

/**
 * وضعیت صفحهٔ «فایل‌های خروجی و بایگانی گزارش‌ها». شمارنده‌ها واقعی‌اند (اصلاح: WebView همیشه «۰»)؛ [items] قلم‌های پس از زبانه
 * و جست‌وجو؛ [hasAny] دکمهٔ «پاکسازی تمام فایل‌ها»؛ [viewer] قلم بازشده در نمایشگر؛ [clearOpen] لایهٔ تأیید پاک‌سازی.
 */
data class ExportedFilesUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val tab: ExportedFileTab = ExportedFileTab.ALL,
    val query: String = "",
    val allLabel: String = "همه (۰)",
    val excelLabel: String = "اکسل (۰)",
    val pdfLabel: String = "PDF (۰)",
    val savedLabel: String = "۰ فایل ذخیره‌شده",
    val items: List<ExportedFileUi> = emptyList(),
    val hasAny: Boolean = false,
    val viewer: ExportedFileUi? = null,
    val clearOpen: Boolean = false,
    /** فاز C (C-9b): پیام سراسری پس از حذف/«حذف همه»/«ذخیره». */
    val toast: com.maymoney.app.ui.feature.transactions.TransactionToastUi? = null,
    /** فاز C (C-9b): فایلی که میزبان باید در دستگاه ذخیره کند (پیام پس از [ExportedFilesViewModel.saveDone]). */
    val saveRequest: com.maymoney.app.domain.model.ExportedFileSavePlan? = null,
)
