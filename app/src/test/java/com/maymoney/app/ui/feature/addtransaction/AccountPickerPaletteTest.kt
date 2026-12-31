package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** ۵ه-۳د: پالت انتخابگر درختی حساب؛ مقادیر از جفت computed style تیره/روشن همان DOM `Mr` در WebView. */
class AccountPickerPaletteTest {
    @Test
    fun themeRuleAndDarkValuesStay() {
        assertSame(AccountPickerPalette.Light, AccountPickerPalette.forTheme("light"))
        assertSame(AccountPickerPalette.Dark, AccountPickerPalette.forTheme(null))
        assertSame(AccountPickerPalette.Dark, AccountPickerPalette.forTheme("dark"))
        assertSame(AccountPickerPalette.Dark, AccountPickerPalette.forTheme("Light"))
        val dark = AccountPickerPalette.Dark
        assertEquals(Color(0xFF181B20), dark.Panel)
        assertEquals(Color(0xFF39414D), dark.Divider)
        assertEquals(Color(0xFFF8FAFC), dark.Title)
        assertEquals(Color(0xFF00BC7D), dark.TabActiveBg)
        assertEquals(Color(0xFF0C0A09), dark.TabActiveText)
        assertEquals(Color(0xFF252A32), dark.Card)
        assertEquals(Color(0x17FFFFFF), dark.CardBorder)
        assertEquals(Color(0xFF5EE9B5), dark.SelectedName)
        assertEquals(Color(0xCCFFB900), dark.Amber)
        // اصلاح‌های ۵ه-۳د؛ UI-M5 (تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۹:۴۸): نقش‌های حاشیه نرم (تیره `0x17FFFFFF`، روشن `0x1F0F2A3A`).
        assertEquals(Color(0x17FFFFFF), dark.ChipBorder)
        assertEquals(Color(0x17FFFFFF), dark.EmptyParentBorder)
        assertEquals(Color(0x17FFFFFF), dark.BankLogoBorder)
        // شفافیت‌های قبلی (`Emerald500.copy(alpha)`) بدون تغییر.
        assertEquals(Color(0xFF00BC7D).copy(alpha = 0.2f).toArgbHex(), dark.ChipSelectedBg.toArgbHex())
        assertEquals(Color(0xFF00BC7D).copy(alpha = 0.1f).toArgbHex(), dark.PinActiveBg.toArgbHex())
        assertEquals(Color(0xFF00BC7D).copy(alpha = 0.05f).toArgbHex(), dark.AddChildBg.toArgbHex())
        assertEquals(Color(0xFF00BC7D).copy(alpha = 0.4f).toArgbHex(), dark.AddChildBorder.toArgbHex())
        assertEquals(FontWeight.Bold, dark.LabelWeight)
        assertEquals(FontWeight.Normal, dark.PlainWeight)
    }

    @Test
    fun lightValuesMatchTheWebView() {
        val light = AccountPickerPalette.Light
        assertEquals(Color(0xFFEEF3F6), light.Panel)
        assertEquals(Color(0xFFF1F5F9), light.CountBg)
        assertEquals(Color(0xFF445266), light.CountText)
        assertEquals(Color(0xFFC8D5DE), light.Divider)
        assertEquals(Color(0xFF26343E), light.Title)
        assertEquals(Color(0xFF2B8A73), light.TabActiveBg)
        assertEquals(Color.White, light.TabActiveText)
        assertEquals(Color(0xFF475569), light.TabIcon)
        assertEquals(Color(0xFF3F4C60), light.TabLabel)
        assertEquals(Color(0xFFF8FAFB), light.SearchBg)
        assertEquals(Color(0x1F0F2A3A), light.SearchBorder)
        assertEquals(Color(0xFFE1E8ED), light.Card)
        assertEquals(Color(0xFFD5E0E6), light.FlatCard)
        assertEquals(Color(0xFFE2E8F0), light.PictureBox)
        assertEquals(Color(0xFFE6EDF1), light.PinnedBox)
        assertEquals(Color(0xFF055838), light.PinnedLabel)
        assertEquals(Color(0xFFE3F1EB), light.ChipSelectedBg)
        assertEquals(Color(0xFF9BCFBA), light.ChildSelectedBorder)
        assertEquals(Color(0xFF065337), light.SelectedName)
        assertEquals(Color(0xFF2B8A73), light.CheckBg)
        assertEquals(Color(0xFF007B40), light.Accent)
        assertEquals(Color(0xFF8796A3), light.Chevron)
        assertEquals(Color(0xFF455060), light.FaintText)
        assertEquals(Color(0xFF57481D), light.Amber)
        assertEquals(FontWeight.Medium, light.LabelWeight)
        assertEquals(FontWeight.Medium, light.PlainWeight)
    }

    private fun Color.toArgbHex(): String = "%08X".format(
        ((alpha * 255 + 0.5f).toInt() shl 24) or ((red * 255 + 0.5f).toInt() shl 16) or ((green * 255 + 0.5f).toInt() shl 8) or (blue * 255 + 0.5f).toInt(),
    )
}
