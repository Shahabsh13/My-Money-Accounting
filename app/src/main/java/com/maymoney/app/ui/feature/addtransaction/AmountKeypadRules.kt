package com.maymoney.app.ui.feature.addtransaction

/**
 * پیش‌نویس صفحه‌کلید مبلغ WebView (اسکریپت `214-hesabno-numeric-keyboard`): ارقام فقط در نمایشگر خود صفحه‌کلید
 * می‌نشینند و تا «تأیید» فیلد فرم عوض نمی‌شود؛ بستن (× یا لمس بیرون یا Back) پیش‌نویس را دور می‌ریزد.
 */
object AmountKeypadRules {
    /** سقف ارقام (`MAX_DIGITS`). */
    const val MAX_DIGITS = 15

    /** `normalizeDigits`: ارقام فارسی/عربی به لاتین، حذف غیررقم، حداکثر ۱۵ رقم. */
    fun normalize(value: String): String = buildString {
        for (c in value) {
            val d = when (c) {
                in '0'..'9' -> c
                in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0')
                in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
                else -> null
            }
            if (d != null) append(d)
        }
    }.take(MAX_DIGITS)

    /** `appendDigits`: پیش‌نویس «0» جایگزین می‌شود، صفرهای ابتدایی حذف (یک صفر می‌ماند)، بریدن به ۱۵ رقم. */
    fun append(draft: String, value: String): String {
        val add = normalize(value)
        if (add.isEmpty()) return draft
        var next = if (draft == "0") add else draft + add
        next = next.replace(Regex("^0+(?=\\d)"), "")
        if (next.isEmpty()) next = "0"
        return normalize(next)
    }

    /** `removeDigit`. */
    fun backspace(draft: String): String = normalize(draft.dropLast(1))

    /**
     * `formattedDigits`: خالی «۰»، وگرنه جداکنندهٔ «٬» هر سه رقم و ارقام فارسی. فاز C (C-8b2، B122): با قالب ذخیره‌شده
     * ([numberFormatRaw] = `numFormat || number_format`) جداکنندهٔ همان قالب (مثل کادر مبلغ زیر صفحه‌کلید)، وگرنه «٬».
     */
    fun display(draft: String, numberFormatRaw: String? = null): String {
        if (draft.isEmpty()) return "۰"
        val grouped = com.maymoney.app.core.format.NumberFormatPreference.group(
            draft,
            com.maymoney.app.core.format.NumberFormatPreference.localeSeparator(numberFormatRaw),
        )
        return grouped.map { if (it in '0'..'9') '\u06F0' + (it - '0') else it }.joinToString("")
    }
}
