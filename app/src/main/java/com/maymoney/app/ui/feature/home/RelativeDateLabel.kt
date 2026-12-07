package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays

/**
 * `window.__hesabnoDateLabel` (اسکریپت 105): «امروز، ۱۶ آذر ۱۴۰۵»، «دیروز، …» یا «شنبه، …»؛ تاریخ نامعتبر همان متن با
 * ارقام فارسی. «امروز» در منطقهٔ زمانی دستگاه است (`new Date()` با `Intl`).
 */
object RelativeDateLabel {
    private val months = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")

    /** نام روزهای هفته از شنبه، همان خروجی `Intl.DateTimeFormat("fa-IR", { weekday: "long" })`. */
    private val weekdays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه\u200cشنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    private val pattern = Regex("^(\\d{4})/(\\d{1,2})/(\\d{1,2})$")

    fun label(raw: String?, today: JalaliDate): String {
        val text = clean(raw)
        return format(text, today) ?: toFa(text)
    }

    private fun format(raw: String, today: JalaliDate): String? {
        val match = pattern.matchEntire(normalizeDigits(raw).replace('-', '/')) ?: return null
        val year = match.groupValues[1].toInt()
        val month = match.groupValues[2].toInt()
        val day = match.groupValues[3].toInt()
        if (year == 0 || month < 1 || month > 12 || day < 1 || day > 31) return null
        val key = "%04d/%02d/%02d".format(java.util.Locale.ROOT, year, month, day)
        val full = toFa(day.toString()) + " " + months[month - 1] + " " + toFa(year.toString())
        if (key == today.toStorageString()) return "امروز، $full"
        if (key == JalaliDays.shift(today, -1).toStorageString()) return "دیروز، $full"
        return weekdays[weekdayIndex(year, month, day)] + "، " + full
    }

    /** شمارش روز `jalaliToGregorian` اسکریپت (بدون اعتبارسنجی روز)؛ باقی‌ماندهٔ ۷ از شنبه. */
    private fun weekdayIndex(jy: Int, jm: Int, jd: Int): Int {
        val y = jy + 1595L
        val days = -355_668L + 365L * y + Math.floorDiv(y, 33L) * 8L + Math.floorDiv(Math.floorMod(y, 33L) + 3L, 4L) + jd +
            if (jm < 7) (jm - 1) * 31L else (jm - 1) * 30L + 6L
        return Math.floorMod(days, 7L).toInt()
    }

    private fun clean(value: String?): String = (value ?: "").replace(Regex("\\s+"), " ").trim()

    private fun normalizeDigits(value: String): String = buildString {
        value.forEach { c -> append(if (c in '\u06F0'..'\u06F9') '0' + (c - '\u06F0') else c) }
    }

    private fun toFa(value: String): String = buildString {
        value.forEach { c -> append(if (c in '0'..'9') '\u06F0' + (c - '0') else c) }
    }
}
