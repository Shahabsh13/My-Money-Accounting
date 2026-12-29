package com.maymoney.app.core.format

/**
 * تنظیم «جداسازی ارقام» برای نمایش مبالغ (فاز C، C-8b2).
 *
 * - [resolve] همان خواندن `uk` در 067 است: `__safeGet("hesabno:numFormat") || __safeGet("hesabno:number_format")`؛ رشتهٔ خالی
 *   `numFormat` هم به کلید قدیمی می‌رسد (نه فقط null).
 * - [separator] = `uk()`: slash «/»، space « »، standard «,»، هر مقدار دیگر (و نبودن) «،».
 * - [localeSeparator] (B122): جاهایی که WebView مبلغ را با `toLocaleString("fa-IR")` / `Intl.NumberFormat("fa-IR")` می‌نویسد
 *   تنظیم کاربر را نادیده می‌گیرند و همیشه «٬» می‌کشند. Native وقتی قالبی ذخیره شده همان `uk()` را می‌کشد (تنظیم بر همهٔ مبالغ)
 *   و فقط وقتی هیچ قالبی ذخیره نشده «٬» همان WebView می‌ماند (کاربر بی تنظیم همان صفحهٔ WebView را می‌بیند).
 */
object NumberFormatPreference {
    /**
     * B154 (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴): ردیف «جداسازی ارقام» از تنظیمات حذف شد و برنامه همه‌جا جداکنندهٔ استاندارد «,» را
     * می‌کشد؛ قالب ذخیره‌شده دیگر خوانده یا نوشته نمی‌شود. [resolve]/[localeSeparator] فقط سند رفتار WebView (`uk`، B122) می‌مانند.
     */
    const val STANDARD = "standard"

    const val KEY_NUM_FORMAT = "hesabno:numFormat"
    const val KEY_NUMBER_FORMAT = "hesabno:number_format"

    /** جداکنندهٔ `toLocaleString("fa-IR")`. */
    const val FA_LOCALE_SEPARATOR = "٬"

    /** `numFormat || number_format` (مقدار خام؛ null وقتی هیچ‌کدام مقدار ندارد). */
    fun resolve(numFormat: String?, numberFormat: String?): String? = when {
        !numFormat.isNullOrEmpty() -> numFormat
        !numberFormat.isNullOrEmpty() -> numberFormat
        else -> null
    }

    /** `uk()`. */
    fun separator(raw: String?): String = Numbers.separatorFor(raw)

    /** B122: جداکنندهٔ جاهای `toLocaleString("fa-IR")` WebView. */
    fun localeSeparator(raw: String?): String = if (raw.isNullOrEmpty()) FA_LOCALE_SEPARATOR else Numbers.separatorFor(raw)

    /** گروه‌بندی سه‌تایی ارقام لاتین نامنفی با [separator] (`replace(/\B(?=(\d{3})+(?!\d))/g, sep)`)؛ خروجی لاتین. */
    fun group(digits: String, separator: String): String =
        digits.reversed().chunked(3).joinToString(separator.reversed()).reversed()
}
