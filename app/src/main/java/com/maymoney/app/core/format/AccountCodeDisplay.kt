package com.maymoney.app.core.format

/**
 * B197 (N21): کد حساب **هیچ‌جا** به کاربر نشان داده نمی‌شود (قاعدهٔ ثابت مالک، لایه‌های 099/182 WebView): نه در فهرست‌ها و
 * انتخابگرها، نه در فرم‌ها، گزارش‌ها و صورتحساب‌ها. کد فقط شناسهٔ داخلی داده (و پشتیبان/خروجی فایل) است.
 *
 * [visible] برگردان قاعدهٔ متنی 099 برای متن‌هایی است که از قواعد هم‌ارز WebView می‌آیند:
 * - شمارش «N حساب تفصیلی» / «N زیرمجموعه» (N ≥ ۱) ⇒ «تفصیلی N»؛
 * - برچسب «کد …» / «کد ریشه …» / «کدینگ سرفصل: …» (با یا بی شمارش «• N زیرمجموعه» و «(فاقد حساب تفصیلی)») ⇒ null (پنهان)؛
 *   برخلاف 099 برچسب «کد» بی‌مقدار (حساب بی‌کد، مثلاً «کد • ۰ زیرمجموعه») هم پنهان است؛
 * - هر متن دیگر بی تغییر.
 */
object AccountCodeDisplay {
    private const val DIGITS = "0-9۰-۹٠-٩"

    private val COUNT = Regex("([$DIGITS]+)\\s+(?:حساب تفصیلی|زیرمجموعه)(?:\\s|$)")

    private val CODE_LABEL = Regex(
        "^کد(?:ینگ)?(?:\\s+(?:ریشه|سرفصل|تفصیلی))?\\s*[:：]?\\s*[${DIGITS}A-Za-z_-]*" +
            "(?:\\s*/\\s*[$DIGITS]+)?" +
            "(?:\\s*[·•|]\\s*[$DIGITS]+\\s+(?:حساب تفصیلی|زیرمجموعه))?" +
            "(?:\\s*\\(فاقد حساب تفصیلی\\))?$",
    )

    private fun ascii(value: String): String = buildString {
        value.forEach { c ->
            append(
                when (c) {
                    in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0')
                    in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
                    else -> c
                },
            )
        }
    }

    /** شمار زیرحساب‌ها به شکل WebView: «تفصیلی N» (ارقام فارسی). */
    fun detailCount(count: Int): String = "تفصیلی " + Numbers.toPersianDigits(count.toString())

    /** متنی که کاربر می‌بیند، یا null وقتی متن فقط برچسب کد حساب است. */
    fun visible(text: String?): String? {
        if (text == null) return null
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) return text
        COUNT.find(clean)?.let { m ->
            val n = ascii(m.groupValues[1]).toIntOrNull() ?: 0
            if (n >= 1) return detailCount(n)
        }
        if (CODE_LABEL.matches(clean)) return null
        return text
    }
}
