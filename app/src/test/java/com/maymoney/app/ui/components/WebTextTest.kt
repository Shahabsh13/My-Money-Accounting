package com.maymoney.app.ui.components

import androidx.compose.ui.text.style.TextMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class WebTextTest {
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
