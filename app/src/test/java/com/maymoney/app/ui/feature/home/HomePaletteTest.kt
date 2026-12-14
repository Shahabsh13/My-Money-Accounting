package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * پالت دو تم خانه (۵ب-۵). مقادیر روشن از computed style صفحهٔ WebView با `hesabno:theme` = "light"
 * (Chromium، ۳۹۳px، seed8/seed9، پس از اسکریپت 901) و مقادیر تیره همان رنگ‌های مراحل قبل‌اند.
 */
class HomePaletteTest {
    private fun hex(color: Color) = "#%08X".format(color.toArgb())

    @Test
    fun themeFollowsTheWebViewRule() {
        // `pg`: فقط "light" روشن است؛ نبود مقدار یا هر مقدار دیگر تیره.
        assertSame(HomePalette.Light, HomePalette.forTheme("light"))
        assertSame(HomePalette.Dark, HomePalette.forTheme(null))
        assertSame(HomePalette.Dark, HomePalette.forTheme("dark"))
        assertSame(HomePalette.Dark, HomePalette.forTheme("Light"))
        assertSame(HomePalette.Dark, HomePalette.forTheme(""))
        assertTrue(HomeSettings(themeRaw = "light").isLightTheme)
        assertFalse(HomeSettings().isLightTheme)
        assertEquals("hesabno:theme", HomeSettings.KEY_THEME)
        assertTrue(HomePalette.Light.isLight)
        assertFalse(HomePalette.Dark.isLight)
    }

    @Test
    fun darkPaletteKeepsThePreviousColors() {
        val dark = HomePalette.Dark
        assertEquals("#FF0B111A", hex(dark.MainBackground))
        assertEquals("#FF181B20", hex(dark.WidgetSurface))
        assertEquals("#FF39414D", hex(dark.Border))
        assertEquals("#FFF8FAFC", hex(dark.TextPrimary))
        assertEquals("#FF94A3B8", hex(dark.TextMuted))
        assertEquals("#FFF2D18A", hex(dark.DateText))
        // شفافیت کلاس‌های Tailwind (`bg-rose-500/15`، `border-rose-500/30`) در تم تیره حفظ می‌شود.
        assertEquals(Color(0xFFFF2056).copy(alpha = 0.15f), dark.Rose.soft(0.15f))
        assertEquals(Color(0xFFFF2056).copy(alpha = 0.3f), dark.Rose.softBorder(0.3f))
        assertEquals(Color(0xFF00BC7D).copy(alpha = 0.1f), dark.ActionIncome.background)
        assertEquals(dark.ActionIncome.boxStart, dark.ActionIncome.boxEnd)
        assertEquals(listOf(Color(0xFF072126), Color(0xFF092D34), Color(0xFF072428)), dark.HeroGradient)
        assertEquals(FontWeight.Black, dark.FixedCardTitleWeight)
        assertEquals(FontWeight.Normal, dark.InheritedWeight)
        assertFalse(dark.NavFramed)
        assertEquals(null, dark.NavItemBorder)
    }

    @Test
    fun lightPaletteMatchesTheWebViewComputedStyle() {
        val light = HomePalette.Light
        assertEquals("#FFDFE8EE", hex(light.MainBackground))
        assertEquals("#FFEEF3F6", hex(light.HeaderBackground))
        assertEquals("#FFEEF3F6", hex(light.WidgetSurface))
        assertEquals("#FFC8D5DE", hex(light.Border))
        assertEquals("#FF26343E", hex(light.TextPrimary))
        assertEquals("#FF475569", hex(light.TextMuted))
        assertEquals("#FF244B59", hex(light.DateText))
        // hero یکدست سبز و دکمه‌های ثبت با گرادیان ۱۳۵ درجه.
        assertEquals(List(3) { Color(0xFF2B806B) }, light.HeroGradient)
        assertEquals("#FF10B981", hex(light.ActionIncome.boxStart))
        assertEquals("#FF059669", hex(light.ActionIncome.boxEnd))
        assertEquals("#FFE3F1EB", hex(light.ActionIncome.background))
        // در تم روشن هر شفافیتی یک رنگ مات است.
        assertEquals("#FFF7E8E9", hex(light.Rose.soft(0.15f)))
        assertEquals("#FFF7E8E9", hex(light.Rose.soft(0.2f)))
        assertEquals("#FFE2B4BA", hex(light.Rose.softBorder(0.25f)))
        assertEquals("#FFA41B34", hex(light.Rose.amount))
        assertEquals("#FF04623B", hex(light.Emerald.amount))
        assertEquals("#FF79618F", hex(light.TabActive))
        // فیروزه‌ای نمودار دایره‌ای در WebView روشن تغییر نمی‌کند.
        assertEquals(HomePalette.Dark.Cyan.soft(0.15f), light.Cyan.soft(0.15f))
        assertEquals(HomePalette.Dark.Cyan.icon, light.Cyan.icon)
        assertEquals(HomePalette.Dark.DonutTrack, light.DonutTrack)
        // وزن‌هایی که تم روشن WebView عوض می‌کند.
        assertEquals(FontWeight.Medium, light.FixedCardTitleWeight)
        assertEquals(FontWeight.Medium, light.FixedCardLabelWeight)
        assertEquals(FontWeight.Medium, light.InheritedWeight)
        assertEquals(FontWeight.Medium, light.ModeTabActiveWeight)
        // نوار پایین: حاشیه دورتادور و حاشیهٔ دکمه‌ها.
        assertTrue(light.NavFramed)
        assertEquals("#FF86BFA8", hex(light.NavActiveBorder!!))
        assertEquals("#FFCBD8E1", hex(light.NavItemBorder!!))
    }

    @Test
    fun everyLightColorIsOpaqueExceptTheWebViewTranslucentOnes() {
        val light = HomePalette.Light
        // رنگ‌های نیمه‌شفاف روشن فقط همان‌هایی‌اند که WebView هم نیمه‌شفاف دارد (روی hero سبز و نشان بانک).
        val translucent = listOf(light.HeroIncomeCircle, light.HeroIncomeCircleBorder, light.HeroDivider, light.BankMarkBorder)
        translucent.forEach { assertTrue(it.alpha < 1f) }
        listOf(light.WidgetSurface, light.Chip, light.WidgetMenuButton, light.ListRowBackground, light.TodayRowBackground, light.RecentLogoBg)
            .forEach { assertEquals(1f, it.alpha) }
    }

    /**
     * گذر میانی: اسکریپت 240 WebView نشان پیچیده‌شده به سطر دوم («۱ وام فعال») را تا ۷px کوچک می‌کند چون `flex-wrap` را نمی‌بیند
     * (سند رفتار WebView)؛ Native نشان را همیشه با قلم ۱۰px خود CSS (`text-[10px]`) می‌کشد.
     */
    @Test
    fun wrappedWidgetBadgeKeepsItsCssSizeUnlikeTheWebViewAutoFit() {
        assertEquals(7f, WEBVIEW_WRAPPED_BADGE_FONT_PX)
        assertEquals(10f, WIDGET_BADGE_FONT_PX)
        assertTrue(WIDGET_BADGE_FONT_PX > WEBVIEW_WRAPPED_BADGE_FONT_PX)
    }
}
