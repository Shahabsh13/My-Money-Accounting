package com.maymoney.app.ui.feature.fiscal

/**
 * پنجرهٔ چهارمرحله‌ای «بستن دستی سال مالی» (`P` در `Lq`؛ فاز C، C-9 بخش ۲). [step] `U` (۱…۴)؛ [headerText] «بستن دستی سال مالی · مرحله N از
 * ۴» (B137: WebView روی گوشی همیشه «۱» نشان می‌دهد چون لایهٔ ارقام متن React را جا می‌گذارد)؛ گام ۱ [closingDate] (`V`) و [notes] (`B`)؛ گام ۲
 * جمع‌ها ([incomeText]/[expenseText]/[netText]) و [destination] (`C`) با برچسب گزینهٔ انتخاب‌شده [destinationLabel]؛ گام ۳ [permanentRows]؛
 * گام ۴ [title] (`ce`) و بازه [startDate]–[endDate] (`K`/`he`).
 */
data class FiscalManualCloseUi(
    val step: Int,
    val headerText: String,
    val closingDate: String,
    val notes: String,
    val destination: String,
    val destinationLabel: String,
    val incomeText: String,
    val expenseText: String,
    val netText: String,
    val netPositive: Boolean,
    val permanentRows: List<FiscalManualRowUi>,
    val title: String,
    val startDate: String,
    val endDate: String,
) {
    companion object {
        /** گزینه‌های ثابت `select` «حساب مقصد سود/زیان:» (مقدار به برچسب). */
        val DESTINATIONS = listOf(
            "سود (زیان) انباشته" to "سود (زیان) انباشته (استاندارد)",
            "سرمایه اولیه" to "سرمایه اولیه",
            "آورده نقدی" to "آورده نقدی",
        )
    }
}
