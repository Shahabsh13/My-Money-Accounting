package com.maymoney.app.ui.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.HomeWidgetsText
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B236 (۲۰۲۷-۰۱-۰۲): سربرگ ویجت «میانبرهای سریع» بی قرص «تنظیم میانبرها ›» و بی نشان تعداد؛ چرخ‌دندهٔ هم‌اندازه و هم‌سبک «…» در همان
 * ردیف کنار آن (سمت راستش در RTL)؛ لمس ⇒ تنظیمات میانبرها. تیره و روشن در `build/home-screenshots` (artifact `native-screenshots`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class HomeShortcutsGearScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val items = listOf(
        ShortcutUi("قهوه", ShortcutKind.Expense, "۴۵,۰۰۰ ریال", true),
        ShortcutUi("حقوق ماهانه", ShortcutKind.Income, "۳۰۰ ریال", true),
        ShortcutUi("انتقال", ShortcutKind.Transfer, "میانبر", false),
    )

    private fun case(light: Boolean) {
        val actions = mutableListOf<HomeAction>()
        compose.setContent {
            CompositionLocalProvider(
                LocalHomePalette provides homePaletteFor(light),
                LocalLayoutDirection provides LayoutDirection.Rtl,
            ) {
                Box(Modifier.fillMaxSize().background(if (light) Color(0xFFDFE8EE) else Color(0xFF0B111A)).padding(15.dp)) {
                    ShortcutsWidget(items, onAction = { actions += it })
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("میانبرهای سریع").assertExists()
        compose.onNodeWithText("تنظیم میانبرها").assertDoesNotExist()
        compose.onNodeWithText("۳").assertDoesNotExist()
        val gear = compose.onNodeWithContentDescription("تنظیم میانبرها").getUnclippedBoundsInRoot()
        val menu = compose.onNodeWithContentDescription(HomeWidgetsText.MENU_TITLE).getUnclippedBoundsInRoot()
        // هم‌اندازه و هم‌ردیف (تا گرد کردن px).
        assertEquals("same width", (menu.right - menu.left).value, (gear.right - gear.left).value, 0.5f)
        assertEquals("same height", (menu.bottom - menu.top).value, (gear.bottom - gear.top).value, 0.5f)
        assertEquals("same row", menu.top.value, gear.top.value, 0.5f)
        assertTrue("gear beside «…» (to its right in RTL)", gear.left >= menu.right && gear.left - menu.right <= 8.dp)
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val name = "home-shortcuts-gear-${if (light) "light" else "dark"}"
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
        compose.onNodeWithContentDescription("تنظیم میانبرها").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(HomeAction.ShortcutSettings), actions)
    }

    @Test fun gearDark() = case(false)

    @Test fun gearLight() = case(true)
}
