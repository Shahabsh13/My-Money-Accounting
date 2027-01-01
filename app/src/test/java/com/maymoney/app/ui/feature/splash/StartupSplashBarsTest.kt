package com.maymoney.app.ui.feature.splash

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.maymoney.app.ui.components.SystemBarStyle
import com.maymoney.app.ui.feature.home.HomePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B230 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱): نوارهای سیستم دنبال پردهٔ آغاز سبز؛ در محو پرده هم‌گام با آن به رنگ صفحه می‌روند (نه پس از آن).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StartupSplashBarsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun barsBlendFromSplashToPageInBothThemes() {
        val splash = SystemBarStyle.Default
        for (theme in listOf(null, "light")) {
            val home = HomePalette.forTheme(theme)
            val page = SystemBarStyle(home.HeaderBackground, home.NavSurface)
            assertEquals(splash, SystemBarStyle.blend(page, splash, 1f))
            assertEquals(page, SystemBarStyle.blend(page, splash, 0f))
            val mid = SystemBarStyle.blend(page, splash, 0.5f)
            assertTrue(mid != page && mid != splash)
        }
        // روشن: پس از پرده آیکون تیره روی نوار روشن؛ روی پرده آیکون روشن.
        val light = HomePalette.forTheme("light")
        assertTrue(SystemBarStyle.blend(SystemBarStyle(light.HeaderBackground, light.NavSurface), splash, 0f).darkStatusIcons)
        assertFalse(splash.darkStatusIcons)
        assertEquals(Color(0xFF0C1F1D), splash.top)
    }

    @Test
    fun splashReportsItsAlphaEveryFadeFrameAndZeroWhenGone() {
        val alpha = mutableFloatStateOf(1f)
        var gone = 0
        val seen = mutableListOf<Float>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalSplashAlpha provides alpha, LocalSplashGone provides { gone++ }) {
                StartupSplash(ready = true)
            }
        }
        var t = 0
        while (t < 10_000 && gone == 0) {
            compose.mainClock.advanceTimeBy(16)
            compose.waitForIdle()
            seen += alpha.floatValue
            t += 16
        }
        assertTrue("splash never left", gone > 0)
        assertEquals(0f, alpha.floatValue, 0f)
        // در محو دست‌کم یک قاب با کدری میانی دیده شد (نوارها آمیخته، نه پرش ۱→۰).
        assertTrue(seen.toString(), seen.any { it in 0.05f..0.95f })
    }
}
