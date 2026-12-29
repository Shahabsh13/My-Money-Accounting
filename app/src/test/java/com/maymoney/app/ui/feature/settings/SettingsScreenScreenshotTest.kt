package com.maymoney.app.ui.feature.settings

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر صفحهٔ «تنظیمات پایه» (بند ۵) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع WebView (`work/ref-item5`: `settings-*.png`،
 * `settings-values-*.png`)؛ تصویرها `settings-*.png` در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class SettingsScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun state(theme: String?, scenario: String = "defaults"): SettingsUiState {
        val f = SettingsUiTestData.viewModel(theme, scenario)
        assertEquals(0, f.dao.writes + f.stored.writes)
        return f.vm.state.value
    }

    private fun capture(name: String): Bitmap {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Int, yDp: Int, expected: Long) {
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= 2 })
    }

    private fun show(state: SettingsUiState, events: MutableList<String>) {
        compose.setContent {
            SettingsScreen(state = state, onBack = { events += "back" }, onAction = { events += "action:$it" })
        }
        compose.waitForIdle()
    }

    @Test
    fun darkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state(null), events)
        compose.onNodeWithText("تنظیمات پایه").assertExists()
        compose.onNodeWithText("۲۱:۰۰ · چک وام و قسط ۳ روز").assertExists()
        // B154 (تفاوت عمدی، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴): ردیف «جداسازی ارقام» حذف شد (WebView: «واحد پول و جداسازی ارقام»).
        compose.onNodeWithText("جداسازی ارقام").assertDoesNotExist()
        compose.onNodeWithText("ویرگول فارسی").assertDoesNotExist()
        compose.onNodeWithText("واحد پول و جداسازی ارقام").assertDoesNotExist()
        assertEquals(3, state(null).view!!.rows.size)
        val bitmap = capture("settings-dark.png")
        assertPixel(bitmap, 100, 30, 0xFF181B20) // سربرگ
        assertPixel(bitmap, 150, 75, 0xFF252A32) // ردیف اول
        assertPixel(bitmap, 100, 600, 0xFF181B20) // زیر ردیف‌ها
        for (title in listOf("تنظیمات صفحه اول", "قفل امنیتی", "اعلان‌ها")) {
            compose.onNodeWithText(title).performSemanticsAction(SemanticsActions.OnClick)
        }
        compose.onNodeWithContentDescription("بازگشت").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(
            listOf("action:HOME_WIDGETS", "action:SECURITY", "action:NOTIFICATIONS", "back"),
            events,
        )
    }

    @Test
    fun lightRendersAsCards() {
        show(state("light"), mutableListOf())
        val bitmap = capture("settings-light.png")
        assertPixel(bitmap, 100, 30, 0xFFEEF3F6)
        assertPixel(bitmap, 150, 64, 0xFFEEF3F6) // فاصلهٔ ۸ بالای کارت اول
    }

    @Test
    fun valuesDark() {
        show(state(null, "values"), mutableListOf())
        compose.onNodeWithText("فعال").assertExists()
        compose.onNodeWithText("خاموش · چک وام و قسط ۷ روز").assertExists()
        compose.onNodeWithText("اسلش (/)").assertDoesNotExist() // B154: ردیف قالب ارقام حذف شد
        capture("settings-values-dark.png")
    }

    @Test
    fun valuesLight() {
        show(state("light", "values"), mutableListOf())
        capture("settings-values-light.png")
    }
}
