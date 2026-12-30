package com.maymoney.app.ui.datepicker

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.ui.motion.MotionSheetHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * N12/B189 (تست گوشی مالک ۲۰۲۶-۱۲-۳۰): Back سیستم با برگه/پنجرهٔ باز فقط همان لایه را می‌بندد و روی صفحهٔ مبدأ می‌ماند؛ Back بعدی صفحه
 * را برمی‌گرداند.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class OverlayBackTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun pressBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    /** انتخابگر تاریخ: Back اول برگه را می‌بندد، Back دوم در مدت فنر خروج هم به صفحه نمی‌رسد، Back بعد از بسته شدن صفحه را برمی‌گرداند. */
    @Test
    fun backClosesTheDatePickerBeforeLeavingTheScreen() {
        val today = JalaliDate(1405, 9, 16)
        var picker by mutableStateOf<JalaliDate?>(null)
        var screenBacks = 0
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                BackHandler { screenBacks++ }
                MotionSheetHost(picker) { v ->
                    JalaliDatePickerSheet(value = v, today = today, onDateSelected = { picker = null }, onDismiss = { picker = null })
                }
            }
        }
        compose.waitForIdle()
        compose.runOnUiThread { picker = today }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        pressBack()
        compose.mainClock.advanceTimeByFrame()
        assertNull(picker)
        assertEquals(0, screenBacks)
        // هنوز در فنر خروج: Back گرفته می‌شود و صفحه نمی‌رود.
        pressBack()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(0, screenBacks)
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        pressBack()
        compose.waitForIdle()
        assertEquals(1, screenBacks)
    }

    /**
     * لایه‌ای که میزبان روی هر صفحه می‌گذارد (پنجرهٔ قفل اسناد مرتبط، منوی «…» و …) و صفحه‌ای که **پس از** میزبان باز شده: handler لایه
     * فقط هنگام باز بودن ساخته می‌شود (قاعدهٔ N12)، پس پس از handler صفحه ثبت می‌شود و Back فقط لایه را می‌بندد.
     */
    @Test
    fun hostOverlayOpenedOverALaterScreenClosesFirst() {
        var screen by mutableIntStateOf(0)
        var overlay by mutableStateOf(false)
        val navigation = mutableListOf<Int>()
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                androidx.compose.runtime.key(screen) {
                    if (screen > 0) BackHandler { navigation += screen; screen = 0 }
                }
                if (overlay) BackHandler { overlay = false }
            }
        }
        compose.waitForIdle()
        // صفحه پس از نخستین ترکیب میزبان باز می‌شود (handler آن دیرتر از جای لایه ساخته می‌شود)، سپس لایه.
        compose.runOnUiThread { screen = 5 }
        compose.waitForIdle()
        compose.runOnUiThread { overlay = true }
        compose.waitForIdle()
        pressBack()
        compose.waitForIdle()
        assertEquals(false, overlay)
        assertEquals(5, screen)
        assertEquals(emptyList<Int>(), navigation)
        pressBack()
        compose.waitForIdle()
        assertEquals(0, screen)
        assertEquals(listOf(5), navigation)
    }
}
