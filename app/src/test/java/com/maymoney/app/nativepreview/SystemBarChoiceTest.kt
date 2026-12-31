package com.maymoney.app.nativepreview

import androidx.compose.ui.graphics.Color
import com.maymoney.app.ui.feature.home.HomePalette
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B193 (N16، UI-M4): گزارش‌های تمام‌صفحهٔ بی نوار زبانه (ترازنامهٔ آزمایشی، مانده‌ها، اعضا و پروژه‌ها) نوار پایین سیستم را هم‌رنگ
 * پایین خودشان می‌گیرند (D1)، نه رنگ نوار زبانه‌ها؛ صفحه‌های دارای نوار زبانه همان رنگ نوار.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SystemBarChoiceTest {
    @Test
    fun fullPageReportsHideTheTabBarAndColourTheNavigationBarLikeTheirPage() {
        assertEquals(setOf("trialBalance", "balances", "family"), FullPageReports.ids)
        val trialDark = FullPageReports.bottom("trialBalance", null)
        assertEquals(Color(0xFF0B111A), trialDark)
        assertEquals(Color(0xFFDFE8EE), FullPageReports.bottom("trialBalance", "light"))
        assertEquals(Color(0xFF101214), FullPageReports.bottom("balances", null))
        assertEquals(Color(0xFF20262D), FullPageReports.bottom("family", null))
        assertEquals(Color(0xFFDFE8EE), FullPageReports.bottom("family", "light"))
        // بی نوار زبانه ⇒ رنگ پایین صفحه؛ با نوار زبانه ⇒ رنگ نوار (رنگ پایین صفحه نادیده).
        assertEquals(trialDark, SystemBarChoice.styleFor(themeRaw = null, tabBar = false, bottom = trialDark).bottom)
        assertEquals(HomePalette.forTheme(null).NavSurface, SystemBarChoice.styleFor(themeRaw = null, tabBar = true, bottom = trialDark).bottom)
        assertEquals(HomePalette.forTheme(null).ShellBackground, SystemBarChoice.styleFor(themeRaw = null, tabBar = false).bottom)
    }
}
