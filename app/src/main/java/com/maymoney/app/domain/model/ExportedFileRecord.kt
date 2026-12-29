package com.maymoney.app.domain.model

/**
 * یک قلم `hesabno:exported_files` (بند ۷، صفحهٔ `yq`). فیلدهای متنی گم‌شده null می‌مانند (WebView با آن‌ها در جست‌وجو
 * می‌شکند؛ Native نه). [itemCount] متن `String(itemCount)` وقتی کلید هست؛ [summaryStats] به ترتیب `Object.entries`؛
 * [tableHeaders] کلیدهای ردیف اول و [tableRows] مقدارهای هر ردیف (`Object.values(row).map(String)`)؛ [report] گزارش HTML
 * ساخت‌یافته اگر `contentHtml` بود ([hasContentHtml]). [position] جای قلم در آرایهٔ ذخیره‌شده (فاز C، C-9b: حذف و «ذخیره» همان قلم).
 */
data class ExportedFileRecord(
    val id: String,
    val title: String?,
    val filename: String?,
    val fileType: String?,
    val reportType: String?,
    val createdAt: String?,
    val sizeFormatted: String?,
    val itemCount: String?,
    val summaryStats: List<Pair<String, String>>,
    val tableHeaders: List<String>,
    val tableRows: List<List<String>>,
    val hasContentHtml: Boolean,
    val report: ExportedHtmlReport?,
    val position: Int = -1,
)
