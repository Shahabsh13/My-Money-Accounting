package com.maymoney.app.ui.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** نمونهٔ حرکت (بند ۷): شمارش مبلغ فقط نمایش است — عدد از متن ViewModel خوانده و با همان رقم‌ها و جداکننده دوباره نوشته می‌شود. */
class MotionCountUpTest {
    @Test
    fun parsesPersianGroupedAmountsWithPrefixAndSuffix() {
        val parts = Motion.parseAmount("-۲۵,۰۰۰,۰۰۰ ریال")!!
        assertEquals(25_000_000L, parts.value)
        assertEquals("-", parts.prefix)
        assertEquals(" ریال", parts.suffix)
        assertEquals(',', parts.separator)
        assertEquals("-۱۲,۵۰۰,۰۰۰ ریال", Motion.formatAmount(parts, 12_500_000L))
        assertEquals("-۰ ریال", Motion.formatAmount(parts, 0L))
    }

    @Test
    fun keepsLatinDigitsAndArabicSeparator() {
        val parts = Motion.parseAmount("1٬234٬567")!!
        assertEquals(1_234_567L, parts.value)
        assertEquals("7٬654", Motion.formatAmount(parts, 7_654L))
    }

    @Test
    fun hiddenOrHugeAmountsAreNotAnimated() {
        assertNull(Motion.parseAmount("••••••"))
        assertNull(Motion.parseAmount("1234567890123456"))
    }
}
