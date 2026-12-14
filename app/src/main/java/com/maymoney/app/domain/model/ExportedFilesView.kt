package com.maymoney.app.domain.model

/**
 * نمای صفحهٔ «فایل‌های خروجی» (بند ۷): شمار واقعی هر زبانه ([allCount]، [excelCount]، [pdfCount])، قلم‌های پس از زبانه و
 * جست‌وجو ([visible])، و [hasAny] (دکمهٔ «پاکسازی تمام فایل‌ها» فقط با فهرست ناخالی).
 */
data class ExportedFilesView(
    val allCount: Int,
    val excelCount: Int,
    val pdfCount: Int,
    val visible: List<ExportedFileRecord>,
    val hasAny: Boolean,
)
