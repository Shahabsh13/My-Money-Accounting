package com.maymoney.app.ui.feature.budgets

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
 * رندر صفحهٔ «بودجه‌بندی هوشمند» (۵k) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع WebView (`work/ref-5k`:
 * `budget-*.png`، `budget-empty-*.png`)؛ تصویرها `budget-*.png` در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class BudgetsScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun state(theme: String?, view: String = "budget", currency: String = "rial"): BudgetsUiState {
        val f = BudgetsTestData.viewModel(theme, view, currency)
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

    private fun show(state: BudgetsUiState, events: MutableList<String>) {
        compose.setContent {
            BudgetsScreen(state = state, onBack = { events += "back" }, onUnwired = { events += "unwired:$it" })
        }
        compose.waitForIdle()
    }

    @Test
    fun budgetDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state(null), events)
        compose.onNodeWithText("بودجه‌بندی هوشمند").assertExists()
        compose.onNodeWithText("آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("نیاز به مدیریت (", substring = true).assertExists()
        compose.onNodeWithText("۷۵۲،۳۶۴ ریال / روز").assertExists()
        compose.onNodeWithText("۷ مورد").assertExists() // WebView «۶ مورد»؛ اصلاح ۱ (دورهٔ عددی)
        compose.onNodeWithText("سرفصل: کل هزینه‌ها").assertExists()
        val bitmap = capture("budget-dark.png")
        assertPixel(bitmap, 5, 5, 0xFF0B111A)
        compose.onNodeWithText("افزودن").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("مدل ", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithText("ثبت هزینه در این سرفصل")[0].performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:ADD", "unwired:MODEL_50_30_20", "unwired:ADD_EXPENSE"), events)
    }

    @Test
    fun budgetLightRenders() {
        val events = mutableListOf<String>()
        show(state("light"), events)
        compose.onNodeWithText("وضعیت کل بودجه ماه").assertExists()
        compose.onNodeWithText("چرخشی 🔄").assertExists()
        val bitmap = capture("budget-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }

    @Test
    fun budgetEmptyDarkShowsTheEmptyBox() {
        val events = mutableListOf<String>()
        show(state(null, "budget-empty", "toman"), events)
        compose.onNodeWithText("هیچ بودجه‌ای برای این ماه تعریف نشده است").assertExists()
        compose.onNodeWithText("ایمن و کنترل‌شده (", substring = true).assertExists()
        capture("budget-empty-dark.png")
        compose.onNodeWithText("تعریف سرفصل بودجه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:DEFINE_FIRST"), events)
    }

    @Test
    fun budgetEmptyLightRenders() {
        val events = mutableListOf<String>()
        show(state("light", "budget-empty", "toman"), events)
        compose.onNodeWithText("۰ مورد").assertExists()
        val bitmap = capture("budget-empty-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }
}
