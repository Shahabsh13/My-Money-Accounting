package com.maymoney.app.ui.feature.budgets

/**
 * فرم تمام‌صفحهٔ «تعریف بودجه‌بندی جدید» / «ویرایش بودجه‌بندی» (`Dq`، فاز C، C-6) با متن‌های آماده: [suggestions] فقط در فرم
 * تازه (`!o`)، سرفصل ([categoryLabel] null ⇒ متن «انتخاب سرفصل هزینه...»، [categoryPicture] شکلک حساب یا null ⇒ «🏷️»)، سقف
 * قالب‌بندی‌شده (`Ot`)، دوره، آستانه و حلقهٔ خطای پس از «ثبت» ([titleInvalid]، [limitInvalid]؛ B50: WebView حلقهٔ سقف را نشان
 * نمی‌دهد).
 */
data class BudgetFormUiState(
    val editing: Boolean,
    val suggestions: List<String>,
    val title: String,
    val titleInvalid: Boolean,
    val categoryLabel: String?,
    val categoryPicture: String?,
    val limitText: String,
    val limitInvalid: Boolean,
    /** monthly / quarterly / yearly. */
    val period: String,
    val periodLabel: String,
    /** «01»…«12». */
    val month: String,
    val monthLabel: String,
    val year: String,
    val threshold: Long,
    /** «۸۰٪». */
    val thresholdText: String,
    /** «۸۰» داخل توضیح آستانه. */
    val thresholdNumber: String,
    val rollover: Boolean,
    val notes: String,
) {
    val headerTitle: String get() = if (editing) "ویرایش بودجه‌بندی" else "تعریف بودجه‌بندی جدید"
    val submitLabel: String get() = if (editing) "ذخیره تغییرات بودجه" else "ثبت و اعمال بودجه‌بندی"

    companion object {
        const val SUBTITLE = "تعیین سقف هزینه و کنترل مخارج ماهانه"
        const val CATEGORY_PLACEHOLDER = "انتخاب سرفصل هزینه..."
        const val ALL_EXPENSES_LABEL = "🌐 کل هزینه‌ها (سقف کلی ماهانه)"
        const val PICKER_TITLE = "انتخاب سرفصل هزینه برای بودجه‌بندی"
        const val PICKER_SUBTITLE = "سرفصل مورد نظر جهت تعیین سقف مصرف ماهانه را انتخاب کنید"
        const val SPECIAL_DESCRIPTION = "بودجه‌بندی کلی بر روی مجموع تمامی مصارف و هزینه‌ها"
        val PERIOD_LABELS: Map<String, String> = linkedMapOf("monthly" to "ماهانه", "quarterly" to "فصلی", "yearly" to "سالانه")
        val MONTHS: List<String> = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
    }
}
