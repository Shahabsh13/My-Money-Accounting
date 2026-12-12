package com.maymoney.app.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * بردارهای طلایی این فایل با اجرای واقعی `src/domain/numbers.js` تولید شده‌اند
 * (نود، ۲۰۲۶-۱۱-۲۹) تا پورت Kotlin با رفتار فعلی برنامه برابر باشد، نه با برداشت ما از آن.
 */
class NumbersTest {

    @Test
    fun formatAmountMatchesTheJsDomainForEverySeparator() {
        val cases = listOf(
            Triple(0.0, null, "۰"),
            Triple(1.0, "standard", "۱"),
            Triple(999.0, "slash", "۹۹۹"),
            Triple(1000.0, null, "۱،۰۰۰"),
            Triple(1000.0, "standard", "۱,۰۰۰"),
            Triple(1000.0, "slash", "۱/۰۰۰"),
            Triple(1000.0, "space", "۱ ۰۰۰"),
            Triple(1000.0, "persian", "۱،۰۰۰"),
            Triple(1234.5, "standard", "۱,۲۳۵"),
            Triple(12.5, "standard", "۱۳"),
            Triple(1234567.0, "slash", "۱/۲۳۴/۵۶۷"),
            Triple(-45000.0, "space", "-۴۵ ۰۰۰"),
            Triple(-0.4, null, "-۰"),
            Triple(-1000.0, "persian", "-۱،۰۰۰"),
            Triple(999999999.0, "persian", "۹۹۹،۹۹۹،۹۹۹"),
            Triple(1000000000.0, "standard", "۱,۰۰۰,۰۰۰,۰۰۰"),
        )
        cases.forEach { (value, format, expected) ->
            assertEquals("formatAmount($value, $format)", expected, Numbers.formatAmount(value, format))
        }
    }

    @Test
    fun formatAmountRejectsNonNumbers() {
        assertEquals("۰", Numbers.formatAmount(Double.NaN, "standard"))
        assertEquals("۰", Numbers.formatAmount(null, "standard"))
    }

    @Test
    fun parseAmountInputMatchesTheJsDomain() {
        val cases = listOf(
            "" to "",
            "۱۲۳۴۵۶" to "۱۲۳,۴۵۶",
            "1,234,567" to "۱,۲۳۴,۵۶۷",
            "-500" to "",
            "−۵۰۰" to "",
            "12 345" to "۱۲,۳۴۵",
            "abc" to "",
            "۰۰۷" to "۰۰۷",
            "۱۲،۳۴۵" to "۱۲,۳۴۵",
        )
        cases.forEach { (raw, expected) ->
            assertEquals("parseAmountInput($raw)", expected, Numbers.parseAmountInput(raw, "standard"))
        }
        assertEquals("", Numbers.parseAmountInput(null, "standard"))
    }

    @Test
    fun addMonthsMatchesTheJsDomainIncludingInvalidInput() {
        assertEquals("1404/01/30", Numbers.addMonths("1403/12/30", 1))
        assertEquals("1402/11/30", Numbers.addMonths("1403/12/30", -13))
        assertEquals("1403/07/30", Numbers.addMonths("1403/06/31", 1))
        assertEquals("1404/02/01", Numbers.addMonths("1404/01/01", 1))
        assertEquals("1403/01/29", Numbers.addMonths("1402/12/29", 1))
        assertEquals("1404/01/30", Numbers.addMonths("۱۴۰۳/۱۲/۳۰", 1))
        assertEquals("bad", Numbers.addMonths("bad", 1))
        assertEquals("1403/12", Numbers.addMonths("1403/12", 1))
        assertEquals("", Numbers.addMonths("", 1))
        assertEquals("", Numbers.addMonths(null, 1))
    }

    @Test
    fun leapYearAndMonthLengthFollowTheCoreCycleTable() {
        val cases = listOf(
            Triple(1300, true, 30),
            Triple(1403, true, 30),
            Triple(1404, false, 29),
            Triple(1407, true, 30),
            Triple(1408, false, 29),
            Triple(1450, false, 29),
        )
        cases.forEach { (year, leap, esfand) ->
            assertEquals("isLeapYear($year)", leap, Numbers.isLeapYear(year))
            assertEquals("daysInMonth($year, 12)", esfand, Numbers.daysInMonth(year, 12))
        }
        assertEquals(31, Numbers.daysInMonth(1403, 1))
        assertEquals(30, Numbers.daysInMonth(1403, 7))
        // JS `rn` falls through to the leap rule for out-of-range months:
        // daysInMonth(1403, 13) === 30 (leap year), daysInMonth(1404, 13) === 29.
        assertEquals(30, Numbers.daysInMonth(1403, 13))
        assertEquals(29, Numbers.daysInMonth(1404, 13))
    }

    @Test
    fun digitsSeparatorsAndMoneyLabelsMatchTheJsDomain() {
        assertEquals("۱۲۳۴۵۶۷۸۹۰", Numbers.toPersianDigits("1234567890"))
        assertEquals("123456789", Numbers.normalizeDigits("۱۲۳٬۴۵۶,۷۸۹"))
        assertEquals("،", Numbers.separatorFor("persian"))
        assertEquals("،", Numbers.separatorFor(null))
        // رفتار WebView (`Kr`/`mg`) به‌عنوان سند.
        assertEquals("ریال", Numbers.webViewCurrencyLabel("rial"))
        assertEquals("تومان", Numbers.webViewCurrencyLabel("toman"))
        assertEquals("تومان", Numbers.webViewCurrencyLabel(null))
        assertEquals("۲،۵۰۰ تومان", Numbers.webViewFormatMoney(2500.0, "toman", "persian"))
    }

    @Test
    fun nativeIsAlwaysRialWithTheStoredValue() {
        // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): تنظیم ریال/تومان حذف شد؛ مقدار ذخیره‌شده بدون ضریب و با «ریال».
        assertEquals("ریال", Numbers.CURRENCY_LABEL)
        assertEquals("۲،۵۰۰ ریال", Numbers.formatMoney(2500.0, "persian"))
        assertEquals("2,500 ریال", Numbers.formatMoney(2500.0, "standard"))
        assertEquals("۰ ریال", Numbers.formatMoney(null, null))
    }
}
