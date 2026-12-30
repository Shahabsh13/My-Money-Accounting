package com.maymoney.app.core.format

import com.maymoney.app.domain.JalaliCalendar

/**
 * یک‌به‌یک از `webview-reference/assets/src/domain/numbers.js` پورت شده است.
 *
 * قواعد این فایل رفتار فعلی برنامهٔ WebView است، نه یک پیاده‌سازی «بهتر»:
 * ارقام، جداکننده‌ها، گرد کردن و ناهمخوانی‌های شناخته‌شده باید عیناً حفظ شوند.
 * هر تغییر رفتاری باید ابتدا در JS و همراه با آزمون تفاضلی انجام شود.
 */
object Numbers {

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    /** هر رقم لاتین → رقم فارسی؛ نویسه‌های دیگر دست‌نخورده (هم‌رفتار با `te` در هسته). */
    fun toPersianDigits(value: String?): String {
        if (value == null) return ""
        return buildString(value.length) {
            value.forEach { char ->
                append(if (char in '0'..'9') persianDigits[char - '0'] else char)
            }
        }
    }

    /**
     * ارقام فارسی → لاتین و حذف جداکننده‌های هزارگان (هم‌رفتار با `St`).
     *
     * فقط U+06F0..U+06F9 تبدیل می‌شود و ارقام عربی (U+0660..U+0669) دست‌نخورده می‌مانند؛
     * این همان محدودیت فعلی هسته است، نه اشتباه پورت.
     */
    fun normalizeDigits(value: String?): String {
        if (value == null) return ""
        return buildString(value.length) {
            value.forEach { char ->
                when (char) {
                    in '\u06F0'..'\u06F9' -> append('0' + (char.code - '\u06F0'.code))
                    '\u066C', ',' -> Unit
                    else -> append(char)
                }
            }
        }
    }

    /** جداکنندهٔ هزارگان بر اساس تنظیمات کاربر (هم‌رفتار با `uk`). */
    fun separatorFor(format: String?): String = when (format) {
        "slash" -> "/"
        "space" -> " "
        "standard" -> ","
        else -> "،"
    }

    /** قالب‌بندی مبلغ با گرد کردن نیم‌به‌بالا و علامت منفی (هم‌رفتار با `F0`). */
    fun formatAmount(value: Double?, format: String?): String {
        if (value == null || value.isNaN()) return "۰"
        val negative = value < 0
        val rounded = kotlin.math.floor(kotlin.math.abs(value) + 0.5)
        val separator = separatorFor(format)
        val grouped = groupDigits(rounded.toLong().toString(), separator)
        val digits = toPersianDigits(grouped)
        return if (negative) "-$digits" else digits
    }

    /**
     * برچسب واحد پول Native. تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): تنظیم ریال/تومان حذف شد و Native کاملاً ریالی است؛ مبلغ
     * همان مقدار ذخیره‌شده با «ریال» است (بدون ×۱۰ یا ÷۱۰ و بدون تبدیل داده). مقدار `hesabno:currency` پاک نمی‌شود، فقط
     * خوانده نمی‌شود.
     */
    const val CURRENCY_LABEL = "ریال"

    /** مبلغ + «ریال» (Native؛ `mg` بدون تنظیم ارز). */
    fun formatMoney(value: Double?, format: String?): String = formatAmount(value, format) + " " + CURRENCY_LABEL

    /** فقط سند رفتار WebView (`Kr`): «تومان» برای `toman` یا نبود مقدار. Native هرگز صدا نمی‌زند. */
    fun webViewCurrencyLabel(currency: String?): String =
        if (currency == null || currency == "toman") "تومان" else "ریال"

    /** فقط سند رفتار WebView (`mg`)؛ آزمون‌های مرجع با آن خروجی WebView را بازسازی می‌کنند. */
    fun webViewFormatMoney(value: Double?, currency: String?, format: String?): String =
        formatAmount(value, format) + " " + webViewCurrencyLabel(currency)

    /** ورودی کاربر → نمایش گروه‌بندی‌شده؛ منفی و خالی رد می‌شود (هم‌رفتار با `Ot`). */
    fun parseAmountInput(raw: String?, format: String?): String {
        if (raw == null) return ""
        val normalized = normalizeDigits(raw)
        if (normalized.any { it == '-' || it == '\u2212' }) return ""
        val digits = normalized.filter { it in '0'..'9' }
        if (digits.isEmpty()) return ""
        return toPersianDigits(groupDigits(digits, separatorFor(format)))
    }

    /**
     * کبیسه‌بودن سال جلالی — همان الگوریتم هستهٔ JS (جدول چرخه‌ها) از طریق `JalaliCalendar`.
     *
     * قاعدهٔ سادهٔ «سال٪۳۳ در {…}» در ۱۴۰۷/۱۴۰۸ اختلاف می‌سازد.
     */
    fun isLeapYear(year: Int): Boolean = JalaliCalendar.isLeapYear(year)

    /** تعداد روزهای ماه جلالی — همان `rn` هسته، با همان بازگشت ۲۹ برای ماه خارج از بازه. */
    fun daysInMonth(year: Int, month: Int): Int = when {
        month in 1..6 -> 31
        month in 7..11 || isLeapYear(year) -> 30
        else -> 29
    }

    /**
     * جمع/تفریق ماه روی تاریخ جلالی «YYYY/MM/DD» با همان قاعدهٔ روز-پایان-ماه (`lr`).
     *
     * ورودی نامعتبر یا ناقص دست‌نخورده برمی‌گردد؛ رفتار عمداً همان رفتار JS است.
     */
    fun addMonths(jalaliDate: String?, months: Int): String {
        if (jalaliDate.isNullOrEmpty()) return ""
        val parts = normalizeDigits(jalaliDate).replace('-', '/').split('/')
        if (parts.size < 3) return jalaliDate
        val year = parts[0].toIntOrNull() ?: return jalaliDate
        val month = parts[1].toIntOrNull() ?: return jalaliDate
        val day = parts[2].toIntOrNull() ?: return jalaliDate
        val total = year * 12 + (month - 1) + months
        val nextYear = kotlin.math.floor(total / 12.0).toInt()
        val nextMonth = (total % 12) + 1
        val limit = daysInMonth(nextYear, nextMonth)
        val nextDay = if (day > limit) limit else day
        return "$nextYear/${pad2(nextMonth)}/${pad2(nextDay)}"
    }

    private fun pad2(value: Int): String = if (value in 0..9) "0$value" else value.toString()

    /** هم‌رفتار با `replace(/\B(?=(\d{3})+(?!\d))/g, separator)`. */
    private fun groupDigits(digits: String, separator: String): String {
        if (digits.length <= 3) return digits
        val firstGroup = digits.length % 3
        return buildString(digits.length + digits.length / 3) {
            var index = 0
            if (firstGroup > 0) {
                append(digits, 0, firstGroup)
                index = firstGroup
            }
            while (index < digits.length) {
                if (isNotEmpty()) append(separator)
                append(digits, index, index + 3)
                index += 3
            }
        }
    }
}
