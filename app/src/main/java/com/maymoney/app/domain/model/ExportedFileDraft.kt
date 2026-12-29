package com.maymoney.app.domain.model

/**
 * رکورد تازهٔ `hesabno:exported_files` که سازنده‌های خروجی (`X$`، `K$`، `q$`، `Y$` در 067) می‌سازند، با همان ترتیب کلیدها: `id`،
 * `title`، `filename`، `fileType`، `reportType`، `createdAt`، `timestamp`، `sizeFormatted`، سپس [tableData] (اکسل) یا [contentHtml]
 * (PDF)، `summaryStats` و `itemCount`. هر ردیف [tableData] فهرست (کلید، مقدار) است؛ مقدار null یعنی `undefined` (در JSON نوشته نمی‌شود).
 */
data class ExportedFileDraft(
    val id: String,
    val title: String,
    val filename: String,
    val fileType: String,
    val reportType: String,
    val createdAt: String,
    val timestamp: Long,
    val sizeFormatted: String,
    val tableData: List<List<Pair<String, String?>>>?,
    val contentHtml: String?,
    val summaryStats: List<Pair<String, String>>,
    val itemCount: Int,
)
