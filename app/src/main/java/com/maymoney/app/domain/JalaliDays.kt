package com.maymoney.app.domain

/** جابه‌جایی روز در تقویم شمسی، همان `ns` هسته (روز به روز با طول ماه `rn`). */
object JalaliDays {
    /** [date] به‌علاوهٔ [offset] روز (منفی یعنی گذشته). */
    fun shift(date: JalaliDate, offset: Int): JalaliDate {
        var year = date.year
        var month = date.month
        var day = date.day
        if (offset >= 0) {
            var remaining = offset
            while (remaining > 0) {
                val length = JalaliCalendar.daysInMonth(year, month)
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
                    day = JalaliCalendar.daysInMonth(year, month)
                }
            }
        }
        return JalaliDate(year, month, day)
    }

    /** [days] روز آخر تا [today] (شامل آن) به شکل `yyyy/MM/dd`، از قدیم به جدید. */
    fun lastDays(today: JalaliDate, days: Int): List<String> = (0 until days).map { shift(today, it - (days - 1)).toStorageString() }
}
