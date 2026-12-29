package com.maymoney.app.ui.feature.exported

import com.maymoney.app.domain.model.ExportedFileBadge
import com.maymoney.app.domain.model.ExportedHtmlReport

/**
 * یک قلم قالب‌خوردهٔ «فایل‌های خروجی»: [excel] برای آیکون و رنگ کاشی (`fileType === "excel"`)، [badge] نشان (اکسل، PDF یا
 * «پشتیبان JSON» فقط Native)، متن‌ها با ارقام فارسی ([meta] = «زمان ایجاد»، حجم و «N ردیف» اگر `itemCount` هست)، و برای
 * نمایشگر: [summary] (برچسب، مقدار، لوگوی بانک 069)، [headers]/[rows] جدول (تاریخ‌های سلول با برچسب 105) و [report] گزارش HTML
 * ساده‌شده. [filename] همان نام واقعی (اصلاح: WebView تاریخ نام فایل را با 105 به «امروز، …» تبدیل می‌کند).
 */
data class ExportedFileUi(
    val index: Int,
    val title: String,
    val filename: String,
    val excel: Boolean,
    val badge: ExportedFileBadge,
    val createdAt: String,
    val size: String,
    val rows: String?,
    val summary: List<Triple<String, String, ByteArray?>>,
    val headers: List<String>,
    val tableRows: List<List<String>>,
    val hasHtml: Boolean,
    val report: ExportedHtmlReport?,
    /** برچسب‌های تاریخ 105 جایگزین‌شده در زیرعنوان/کادر گزارش HTML (برای رنگ لایهٔ ارقام). */
    val reportDates: Set<String> = emptySet(),
)
