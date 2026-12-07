package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** خروجی‌ها با اجرای `__hesabnoDateLabel` (اسکریپت 105) در Chromium برای ۱۶ آذر ۱۴۰۵ یکی است. */
class RelativeDateLabelTest {
    private val today = JalaliDate(1405, 9, 16)

    @Test
    fun matchesScript105() {
        assertEquals("امروز، ۱۶ آذر ۱۴۰۵", RelativeDateLabel.label("1405/09/16", today))
        assertEquals("امروز، ۱۶ آذر ۱۴۰۵", RelativeDateLabel.label(" ۱۴۰۵-۰۹-۱۶ ", today))
        assertEquals("دیروز، ۱۵ آذر ۱۴۰۵", RelativeDateLabel.label("1405/9/15", today))
        assertEquals("شنبه، ۱۴ آذر ۱۴۰۵", RelativeDateLabel.label("1405/09/14", today))
        assertEquals("جمعه، ۱ آبان ۱۴۰۵", RelativeDateLabel.label("1405/08/01", today))
        assertEquals("دیروز، ۲۹ اسفند ۱۴۰۴", RelativeDateLabel.label("1404/12/29", JalaliDate(1405, 1, 1)))
        assertEquals("abc ۱۲", RelativeDateLabel.label(" abc  12 ", today))
        assertEquals("۱۴۰۵/۱۳/۰۱", RelativeDateLabel.label("1405/13/01", today))
        assertEquals("", RelativeDateLabel.label(null, today))
    }
}
