package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** ۵ه-۳ج: پالت فرم ثبت؛ مقادیر روشن از computed style همان DOM فرم WebView در تم روشن. */
class AddTransactionPaletteTest {
    @Test
    fun themeRuleAndDarkValuesStay() {
        assertSame(AddTransactionPalette.Light, AddTransactionPalette.forTheme("light"))
        assertSame(AddTransactionPalette.Dark, AddTransactionPalette.forTheme(null))
        assertSame(AddTransactionPalette.Dark, AddTransactionPalette.forTheme("dark"))
        val dark = AddTransactionPalette.Dark
        assertEquals(Color(0xFF0B111A), dark.Main)
        assertEquals(Color(0xFFFF2056), dark.solid("expense"))
        assertEquals(Color(0xFF00BC7D), dark.solid("income"))
        assertEquals(Color(0xFF00A6F4), dark.solid("transfer"))
        // زبانه/دکمهٔ «دریافت» تیره در WebView متن `stone-950` دارد.
        assertEquals(Color(0xFF0C0A09), dark.onSolid("income"))
        assertEquals(Color.White, dark.onSolid("expense"))
        assertEquals(FontWeight.Black, dark.StrongWeight)
    }

    @Test
    fun lightValuesMatchTheWebView() {
        val light = AddTransactionPalette.Light
        assertEquals(Color(0xFFDFE8EE), light.Main)
        assertEquals(Color(0xFFEEF3F6), light.Header)
        assertEquals(Color(0xFF26343E), light.Title)
        assertEquals(Color(0xFFE1E8ED), light.Panel)
        assertEquals(Color(0x1F0F2A3A), light.PanelBorder)  // UI-M5: حاشیهٔ نرم
        assertEquals(Color(0xFFEEF3F6), light.FieldBg)
        assertEquals(Color(0xFFF8FAFB), light.InputBg)
        assertEquals(Color(0xFF0F172A), light.MethodActive)
        assertEquals(Color(0xFFC75C6C), light.solid("expense"))
        assertEquals(Color(0xFF2B8A73), light.solid("income"))
        assertEquals(Color(0xFF5C90AC), light.solid("transfer"))
        assertEquals(Color.White, light.onSolid("income"))
        assertEquals(Color(0xFFC91C36), light.accent("expense"))
        assertEquals(Color(0xFF007B40), light.accent("income"))
        assertEquals(Color(0xFF2E6786), light.accent("transfer"))
        assertEquals(FontWeight.Medium, light.StrongWeight)
        assertEquals(FontWeight.Medium, light.LabelWeight)
    }
}
