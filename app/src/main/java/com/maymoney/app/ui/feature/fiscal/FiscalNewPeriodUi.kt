package com.maymoney.app.ui.feature.fiscal

/**
 * پنجرهٔ «تعریف دوره مالی جدید» (`Z` در `Lq`؛ فاز C، C-9): [title] (`F`)، بازه [startDate]–[endDate] (`ke`/`xe`، متن خام لاتین مثل
 * WebView)، [notes] (`ge`) و [invalid] حلقهٔ صورتی کادر عنوان (`_fs && !F.trim()`).
 */
data class FiscalNewPeriodUi(
    val title: String,
    val startDate: String,
    val endDate: String,
    val notes: String,
    val invalid: Boolean,
)
