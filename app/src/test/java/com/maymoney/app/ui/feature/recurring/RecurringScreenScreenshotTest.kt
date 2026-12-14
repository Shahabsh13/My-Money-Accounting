package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
 * رندر صفحهٔ «دوره‌ای و میانبرهای سریع» (بند ۳) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع WebView (`work/ref-item3`:
 * `recurring-*.png`، `shortcuts-*.png`، `*-empty-*.png`)؛ تصویرها `recurring-*.png`/`shortcuts-*.png` در
 * `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class RecurringScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun state(theme: String?, tab: RecurringTab, empty: Boolean = false, currency: String = "rial"): RecurringUiState {
        val f = RecurringTestData.viewModel(theme, empty, currency)
        f.vm.selectTab(tab)
        assertEquals(0, f.stored.writes)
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

    private fun show(state: RecurringUiState, events: MutableList<String>) {
        compose.setContent {
            RecurringScreen(
                state = state,
                onBack = { events += "back" },
                onTab = { events += "tab:$it" },
                onFilter = { events += "filter:$it" },
                onUnwired = { events += "unwired:$it" },
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun recurringDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state(null, RecurringTab.RECURRING), events)
        compose.onNodeWithText("تراکنش‌های دوره‌ای").assertExists()
        compose.onNodeWithText("۲۷،۱۰۰،۰۰۰ ریال").assertExists()
        compose.onNodeWithText("همه (۱۲)").assertExists()
        compose.onNodeWithText("− ۱۵،۰۰۰،۰۰۰ ریال").assertExists()
        compose.onNodeWithText("اجرا شده: ۳ از ۱۲").assertExists()
        val bitmap = capture("recurring-dark.png")
        assertPixel(bitmap, 5, 5, 0xFF0B111A)
        compose.onNodeWithText("تعریف جدید").performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithText("ثبت نوبت جاری")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("هزینه‌ها (۶)").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("میانبرهای سریع").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(
            listOf("unwired:ADD_RULE", "unwired:REGISTER", "filter:EXPENSE", "tab:SHORTCUTS"),
            events,
        )
    }

    @Test
    fun recurringLightRenders() {
        val events = mutableListOf<String>()
        show(state("light", RecurringTab.RECURRING), events)
        compose.onNodeWithText("۴۸،۱۶۶،۶۶۹ ریال").assertExists()
        val bitmap = capture("recurring-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }

    @Test
    fun shortcutsDarkAndLight() {
        val events = mutableListOf<String>()
        show(state(null, RecurringTab.SHORTCUTS), events)
        compose.onNodeWithText("مدیریت میانبرها").assertExists()
        compose.onNodeWithText("۱۵۰،۰۰۰ ریال · سرفصل: نان و لبنیات · حساب: بانک ملت").assertExists()
        compose.onNodeWithText("انتقال").assertExists()
        // میانبر بی‌نوع: نشان «میانبر» کهربایی مثل ویجت خانه (تصمیم صاحب پروژه)، نه «هزینه».
        compose.onNodeWithText("میانبر").assertExists()
        capture("shortcuts-dark.png")
        compose.onNodeWithText("میانبر جدید").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("دوره‌ای").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:ADD_SHORTCUT", "tab:RECURRING"), events)
    }

    @Test
    fun shortcutsLightRenders() {
        val events = mutableListOf<String>()
        show(state("light", RecurringTab.SHORTCUTS), events)
        val bitmap = capture("shortcuts-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }

    @Test
    fun emptyStates() {
        val events = mutableListOf<String>()
        show(state(null, RecurringTab.RECURRING, empty = true, currency = "toman"), events)
        compose.onNodeWithText("هیچ تراکنش دوره‌ای در این فیلتر یافت نشد").assertExists()
        capture("recurring-empty-dark.png")
        compose.onNodeWithText("تعریف اولین تراکنش دوره‌ای").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:ADD_RULE"), events)
    }

    @Test
    fun emptyLightRenders() {
        val events = mutableListOf<String>()
        show(state("light", RecurringTab.RECURRING, empty = true, currency = "toman"), events)
        capture("recurring-empty-light.png")
    }

    @Test
    fun shortcutsEmptyDarkRenders() {
        val events = mutableListOf<String>()
        show(state(null, RecurringTab.SHORTCUTS, empty = true, currency = "toman"), events)
        compose.onNodeWithText("میانبری تعریف نشده است").assertExists()
        capture("shortcuts-empty-dark.png")
    }

    @Test
    fun shortcutsEmptyLightRenders() {
        val events = mutableListOf<String>()
        show(state("light", RecurringTab.SHORTCUTS, empty = true, currency = "toman"), events)
        capture("shortcuts-empty-light.png")
    }
}
