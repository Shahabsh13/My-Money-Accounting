package com.maymoney.app.domain.model

/**
 * محتوای یک قلم بایگانی برای «ذخیره» (`j` در `yq`): [filename]، [title]، [contentHtml] خام اگر رشته بود، و [tableJson] متن
 * `JSON.stringify(tableData, null, 2)` اگر `tableData` مقدار راستی (truthy) بود.
 */
data class ExportedFileSaveSource(
    val filename: String,
    val title: String,
    val contentHtml: String?,
    val tableJson: String?,
)
