package com.maymoney.app.ui.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.usecase.home.HomeWidgetSettingsRules
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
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
 * منوی «…» ویجت خانه و پیام کوتاه محلی پس از «حذف» (فاز C، C-8b) روی JVM (Robolectric، ۳۹۳×۸۷۳dp)، هم‌نام با مرجع‌های WebView
 * `docs/references/phaseC/home-widget-{menu,removed}-*`. مرجع منو کارت «طلب و بدهی اشخاص» را بالای صفحه دارد (`scrollIntoView`)،
 * پس این‌جا همان کارت با پدینگ افقی ۱۵ از بالای صفحه و لایهٔ منو رسم می‌شود؛ مرجع پیام صفحهٔ اسکرول‌شده است و فقط جای پیام
 * (۷۵ بالای پایین، نیم پهنا) سنجیده می‌شود.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class HomeWidgetMenuScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
    }

    private val cards = HomeFormatter.cards(
        com.maymoney.app.domain.model.HomeCards(
            com.maymoney.app.domain.model.ChequeCounts(1, 1, 1),
            com.maymoney.app.domain.model.SmsCounts(3, 2, 1),
            12_000_000, 3_000_000, 0,
        ),
        com.maymoney.app.domain.model.ReceivablesPayables(12_000_000, 3_000_000),
        HomeSettings(numberFormatRaw = "standard"),
        hidden = false,
    )

    @Test
    fun menu() {
        var theme by mutableStateOf<String?>(null)
        var open by mutableStateOf<String?>(null)
        var managed = 0
        val removed = mutableListOf<String>()
        compose.setContent {
            val density = LocalDensity.current
            val anchors = remember { mutableStateMapOf<String, Rect>() }
            val menu = WidgetMenuState(open, onToggle = { open = if (open == it) null else it }, anchors = anchors)
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density, fontScale = 1f),
                LocalHomePalette provides HomePalette.forTheme(theme),
                LocalWebTextMetrics provides true,
                LocalWebTabularDigits provides true,
                LocalWidgetMenu provides menu,
            ) {
                Box(Modifier.fillMaxSize().background(HomeColors.MainBackground)) {
                    Column(Modifier.padding(horizontal = 15.dp)) { ReceivablesPayablesWidget(cards) {} }
                    WidgetMenuOverlay(menu, onManage = { open = null; managed++ }, onRemove = { open = null; removed += it }, onDismiss = { open = null })
                }
            }
        }
        for ((suffix, t) in listOf("dark" to null, "light" to "light")) {
            compose.runOnUiThread { theme = t; open = null }
            compose.waitForIdle()
            // لمس «…» منو را باز می‌کند.
            compose.onNodeWithText("طلب و بدهی اشخاص").assertExists()
            compose.runOnUiThread { open = "receivablesPayables" }
            compose.waitForIdle()
            compose.onNodeWithText(HomeWidgetSettingsRules.MENU_MANAGE).assertExists()
            capture("home-widget-menu-$suffix.png")
            // N8/B186: منو کنار دکمهٔ «…» (گوشهٔ چپ کارت در RTL) باز می‌شود، نه سمت راست زیر عنوان: لبهٔ چپ منو = لبهٔ چپ دکمه
            // (`absolute left-0 top-9` WebView) و منو در نیمهٔ چپ صفحه، ۳۳٫۷۵ زیر بالای دکمه.
            val density = compose.activity.resources.displayMetrics.density
            val button = compose.onNodeWithContentDescription(com.maymoney.app.domain.model.HomeWidgetsText.MENU_TITLE).fetchSemanticsNode().boundsInRoot
            val box = compose.onNodeWithTag(MENU_TAG).fetchSemanticsNode().boundsInRoot
            assertTrue("menu left ${box.left / density} vs button ${button.left / density}", kotlin.math.abs(box.left - button.left) / density <= 1f)
            assertTrue("menu right ${box.right / density}", box.right / density <= 393f / 2 + 20f)
            assertTrue("menu top ${box.top / density}", kotlin.math.abs((box.top - button.top) / density - 33.75f) <= 1f)
        }
        compose.onNodeWithText(HomeWidgetSettingsRules.MENU_REMOVE).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(listOf("receivablesPayables"), removed)
        assertEquals(null, open)
    }

    @Test
    fun removedToast() {
        var theme by mutableStateOf<String?>(null)
        val toast = HomeToastUi.of(HomeWidgetSettingsRules.TOAST_REMOVED)
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                HomeScreen(state = HomeUiState(themeRaw = theme, cards = cards, widgets = HomeWidgetConfig.parse(null).visibleWidgets()), onToggleHidden = {})
                HomeToast(toast, theme)
            }
        }
        for ((suffix, t) in listOf("dark" to null, "light" to "light")) {
            compose.runOnUiThread { theme = t }
            compose.waitForIdle()
            compose.onNodeWithText(HomeWidgetSettingsRules.TOAST_REMOVED).assertExists()
            capture("home-widget-removed-$suffix.png")
        }
    }
}
