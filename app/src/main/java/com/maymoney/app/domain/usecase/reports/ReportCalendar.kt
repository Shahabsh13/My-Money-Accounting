package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.JalaliCalendar

/**
 * توابع تاریخ و عدد هستهٔ WebView که گزارش ساده به کار می‌برد، بدون اعتبارسنجی سخت‌گیرانه (مثل JS):
 * `us` (نام ماه)، `rn` (طول ماه)، `ns` (جابه‌جایی روز روی رشته)، `K0` (روز هفته از شنبه)، `te` (ارقام فارسی)،
 * `St` (ارقام لاتین و حذف «,»/«٬») و `parseInt`.
 */
object ReportCalendar {
    private val months = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
    private const val FA = "۰۱۲۳۴۵۶۷۸۹"

    /** `us`: نام ماه برای ۱..۱۲، وگرنه رشتهٔ خالی. */
    fun monthName(month: Int?): String = if (month != null && month in 1..12) months[month - 1] else ""

    /** `rn`: شش ماه ۳۱ روزه، پنج ماه ۳۰ روزه، اسفند ۳۰ فقط در سال کبیسه (`f9`). */
    fun daysInMonth(year: Int, month: Int): Int = when {
        month in 1..6 -> 31
        month in 7..11 || JalaliCalendar.isLeapYear(year) -> 30
        else -> 29
    }

    /** `te`: ارقام لاتین به فارسی. */
    fun fa(value: Any?): String {
        if (value == null) return ""
        val s = value.toString()
        val out = StringBuilder(s.length)
        for (c in s) out.append(if (c in '0'..'9') FA[c - '0'] else c)
        return out.toString()
    }

    /** `St`: ارقام فارسی به لاتین و حذف «٬» و «,». */
    fun latin(value: String?): String {
        if (value == null) return ""
        val out = StringBuilder(value.length)
        for (c in value) {
            val i = FA.indexOf(c)
            when {
                i >= 0 -> out.append('0' + i)
                c == '٬' || c == ',' -> Unit
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    /** کلید تاریخ نرمال `St(date || "").replace(/-/g, "/")`. */
    fun dateKey(date: String?): String = latin(date ?: "").replace('-', '/')

    /** `parseInt(value, 10)` جاوااسکریپت: فاصلهٔ ابتدا، علامت و پیشوند رقمی؛ null یعنی NaN. */
    fun parseInt(value: String?): Int? {
        if (value == null) return null
        var i = 0
        while (i < value.length && value[i].isJsWhitespace()) i++
        var negative = false
        if (i < value.length && (value[i] == '+' || value[i] == '-')) { negative = value[i] == '-'; i++ }
        val start = i
        while (i < value.length && value[i] in '0'..'9') i++
        if (i == start) return null
        val digits = value.substring(start, i).trimStart('0').ifEmpty { "0" }
        if (digits.length > 9) return null
        val n = digits.toInt()
        return if (negative) -n else n
    }

    private fun Char.isJsWhitespace(): Boolean = this == ' ' || this == '\t' || this == '\n' || this == '\r' ||
        this == '\u000B' || this == '\u000C' || this == '\u00A0' || this == '\uFEFF' || Character.isSpaceChar(this)

    private fun pad2(value: Int): String = value.toString().padStart(2, '0')

    /** `ns(t, s)`: [today] برای ورودی خالی؛ ورودی نامعتبر همان‌طور برمی‌گردد. */
    fun shift(date: String?, offset: Int, today: String): String {
        if (date.isNullOrEmpty()) return today
        val parts = latin(date).replace('-', '/').split('/')
        if (parts.size < 3) return date
        var year = parseInt(parts[0]) ?: return date
        var month = parseInt(parts[1]) ?: return date
        var day = parseInt(parts[2]) ?: return date
        if (offset >= 0) {
            var remaining = offset
            while (remaining > 0) {
                val length = daysInMonth(year, month)
                if (day + remaining <= length) {
                    day += remaining
                    remaining = 0
                } else {
                    remaining -= length - day + 1
                    day = 1
                    month++
                    if (month > 12) { month = 1; year++ }
                }
            }
        } else {
            var remaining = -offset
            while (remaining > 0) {
                if (day > remaining) {
                    day -= remaining
                    remaining = 0
                } else {
                    remaining -= day
                    month--
                    if (month < 1) { month = 12; year-- }
                    day = daysInMonth(year, month)
                }
            }
        }
        return "$year/${pad2(month)}/${pad2(day)}"
    }

    /** `K0(y, m, d).index`: روز هفته با شنبه = ۰ (تبدیل `x9` و `new Date(...).getDay()`). */
    fun weekdayIndex(year: Int, month: Int, day: Int): Int {
        val t = year.toLong() + 1595
        var a = -355668L + 365L * t + Math.floorDiv(t, 33L) * 8L + Math.floorDiv(Math.floorMod(t, 33L) + 3L, 4L) + day +
            (if (month < 7) (month - 1) * 31L else (month - 7) * 30L + 186L)
        var o = 400L * Math.floorDiv(a, 146097L)
        a = Math.floorMod(a, 146097L)
        if (a > 36524L) {
            a--
            o += 100L * Math.floorDiv(a, 36524L)
            a = Math.floorMod(a, 36524L)
            if (a >= 365L) a++
        }
        o += 4L * Math.floorDiv(a, 1461L)
        a = Math.floorMod(a, 1461L)
        if (a > 365L) {
            o += Math.floorDiv(a - 1L, 365L)
            a = Math.floorMod(a - 1L, 365L)
        }
        var l = a + 1L
        val leap = (o % 4L == 0L && o % 100L != 0L) || o % 400L == 0L
        val lengths = longArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var u = 0
        while (u < 13 && l > lengths[u]) { l -= lengths[u]; u++ }
        // getDay() روز میلادی (o, u, l) با Date محلی؛ سپس (getDay + 1) % 7.
        val epochDay = epochDay(o, u.toLong(), l)
        val sunday0 = Math.floorMod(epochDay + 4L, 7L)
        return ((sunday0 + 1L) % 7L).toInt()
    }

    private fun epochDay(year: Long, month: Long, day: Long): Long {
        // ماه بیرون از ۱..۱۲ مثل Date جاوااسکریپت به سال بعد/قبل می‌رود.
        val m0 = month - 1L
        val y = year + Math.floorDiv(m0, 12L)
        val m = Math.floorMod(m0, 12L) + 1L
        val adjustedYear = if (m <= 2L) y - 1L else y
        val era = Math.floorDiv(adjustedYear, 400L)
        val yearOfEra = adjustedYear - era * 400L
        val adjustedMonth = m + if (m > 2L) -3L else 9L
        val dayOfYear = (153L * adjustedMonth + 2L) / 5L
        val dayOfEra = yearOfEra * 365L + yearOfEra / 4L - yearOfEra / 100L + dayOfYear
        return era * 146097L + dayOfEra - 719468L + (day - 1L)
    }
}
