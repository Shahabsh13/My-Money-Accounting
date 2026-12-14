package com.maymoney.app.ui.feature.backup

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * بند ۷-۲، اصلاح موقت فقط Native: دکمهٔ «تغییر مسیر» کارت درایو در تم روشن.
 * WebView (سند): متن slate-600 روی زمینهٔ تیرهٔ `bg-stone-700/80` (computed style مرجع `backup-connected-light.txt`) ⇒ کنتراست ~۱٫۳:۱.
 * Native: متن تم تیره روی همان زمینه ⇒ کنتراست ≥ ۴٫۵:۱ (WCAG AA)؛ زمینه و تم تیره بی‌تغییر.
 */
class BackupPaletteTest {
    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private val lightBg = BackupPalette.Light.ChangeBg.compositeOver(BackupPalette.Light.DriveBg)

    @Test
    fun webViewLightChangeRouteTextIsUnreadable() {
        assertEquals(Color(0xFF475569), BackupPalette.WEBVIEW_LIGHT_CHANGE_TEXT)
        assertTrue(contrast(BackupPalette.WEBVIEW_LIGHT_CHANGE_TEXT, lightBg) < 2f)
    }

    @Test
    fun nativeLightChangeRouteTextIsReadableOnTheSameBackground() {
        assertEquals(BackupPalette.Dark.ChangeBg, BackupPalette.Light.ChangeBg)
        assertEquals(BackupPalette.Dark.ChangeText, BackupPalette.Light.ChangeText)
        assertTrue(contrast(BackupPalette.Light.ChangeText, lightBg) >= 4.5f)
    }
}
