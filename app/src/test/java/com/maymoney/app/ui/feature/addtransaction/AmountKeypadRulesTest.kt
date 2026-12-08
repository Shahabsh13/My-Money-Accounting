package com.maymoney.app.ui.feature.addtransaction

import org.junit.Assert.assertEquals
import org.junit.Test

/** پیش‌نویس صفحه‌کلید مبلغ؛ مقادیر مرجع با اجرای همان توابع اسکریپت 214 در Node گرفته شد. */
class AmountKeypadRulesTest {
    @Test
    fun appendMatchesScript214() {
        assertEquals("0", AmountKeypadRules.append("", "000"))
        assertEquals("0", AmountKeypadRules.append("0", "00"))
        assertEquals("5000", AmountKeypadRules.append("5", "000"))
        assertEquals("7", AmountKeypadRules.append("0", "7"))
        assertEquals("0", AmountKeypadRules.append("", "0"))
        assertEquals("0", AmountKeypadRules.append("0", "0"))
        assertEquals("123456789012349", AmountKeypadRules.append("12345678901234", "99"))
        assertEquals("12", AmountKeypadRules.append("1", "۲"))
        assertEquals("1", AmountKeypadRules.append("1", ""))
    }

    @Test
    fun backspaceClearAndDisplay() {
        assertEquals("123", AmountKeypadRules.backspace("1234"))
        assertEquals("", AmountKeypadRules.backspace("1"))
        assertEquals("", AmountKeypadRules.backspace(""))
        assertEquals("۰", AmountKeypadRules.display(""))
        assertEquals("۰", AmountKeypadRules.display("0"))
        assertEquals("۱۰۰", AmountKeypadRules.display("100"))
        assertEquals("۱٬۲۳۴٬۵۶۷", AmountKeypadRules.display("1234567"))
        assertEquals("1234", AmountKeypadRules.normalize("۱,۲۳۴"))
        assertEquals(15, AmountKeypadRules.normalize("1".repeat(20)).length)
    }

    @Test
    fun palettesFollowTheThemeRule() {
        assertEquals(AmountKeypadPalette.Light, AmountKeypadPalette.forTheme("light"))
        assertEquals(AmountKeypadPalette.Dark, AmountKeypadPalette.forTheme("dark"))
        assertEquals(AmountKeypadPalette.Dark, AmountKeypadPalette.forTheme(null))
    }
}
