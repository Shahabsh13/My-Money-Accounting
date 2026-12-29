package com.maymoney.app.domain.model

/**
 * یک خانهٔ جدول گزارش HTML: متن، `colspan`/`rowspan`، چینش (`center` | `left` | null = آغاز سطر راست‌به‌چپ)، رنگ ARGB سبک درون‌خطی،
 * پررنگ (`th`، `<strong>`، `font-weight: bold` یا ردیف جمع)، `font-family: monospace` ([mono]) و ردیف جمع (`tr.total-row`، [total]).
 */
data class ExportedHtmlCell(
    val text: String,
    val colspan: Int = 1,
    val rowspan: Int = 1,
    val align: String? = null,
    val color: Long? = null,
    val bold: Boolean = false,
    val mono: Boolean = false,
    val total: Boolean = false,
)
