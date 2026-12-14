package com.maymoney.app.ui.components

import androidx.compose.ui.text.style.TextMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class WebTextTest {
    @Test
    fun relativeDateLabelStaysInOnePieceLikeTheWebViewSpan() {
        assertEquals("دیروز،\u00A0۲۱\u00A0آذر\u00A0۱۴۰۵", WebText.nowrapDateLabel("دیروز، ۲۱ آذر ۱۴۰۵"))
        assertEquals("یکشنبه،\u00A0۱\u00A0آذر\u00A0۱۴۰۵", WebText.nowrapDateLabel("یکشنبه، ۱ آذر ۱۴۰۵"))
        assertEquals("بانک ملی", WebText.nowrapDateLabel("بانک ملی"))
        assertEquals("۲ سند", WebText.nowrapDateLabel("۲ سند"))
    }

    @Test
    fun hyphenBetweenLettersGetsABreakOpportunityLikeBlink() {
        assertEquals("فایل متصل: MyMoney-\u200BGoogleDrive-\u200BBackup.json", WebText.blinkHyphenBreaks("فایل متصل: MyMoney-GoogleDrive-Backup.json"))
        // پیش از/پس از رقم (UAX #14: HY × NU) و «-» تنها یا در پایان بی‌تغییر می‌مانند.
        assertEquals("1405-09-22", WebText.blinkHyphenBreaks("1405-09-22"))
        assertEquals("a - b", WebText.blinkHyphenBreaks("a - b"))
        assertEquals("a-", WebText.blinkHyphenBreaks("a-"))
        assertEquals("-a", WebText.blinkHyphenBreaks("-a"))
    }

    @Test
    fun slashBeforeTextGetsAWordJoinerLikeBlink() {
        assertEquals("خروجی اکسل/\u2060CSV", WebText.blinkLineBreaks("خروجی اکسل/CSV"))
        assertEquals("a/\u2060b/\u2060c", WebText.blinkLineBreaks("a/b/c"))
    }

    @Test
    fun slashBeforeSpaceOrAtTheEndIsUnchanged() {
        assertEquals("اسلش (/)", WebText.blinkLineBreaks("اسلش (/)"))
        assertEquals("a/ b", WebText.blinkLineBreaks("a/ b"))
        assertEquals("a/", WebText.blinkLineBreaks("a/"))
        assertEquals("بدون اسلش", WebText.blinkLineBreaks("بدون اسلش"))
        assertEquals("a/\u2060b", WebText.blinkLineBreaks("a/\u2060b"))
    }

    @Test
    fun textIsMeasuredLinearlyLikeTheWebView() {
        assertSame(TextMotion.Animated, WebText.Motion)
    }
}
