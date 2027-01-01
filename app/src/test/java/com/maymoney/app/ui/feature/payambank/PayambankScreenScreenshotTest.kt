package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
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
 * رندر صفحهٔ «پیامبانک هوشمند» (۵l) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع WebView (`work/ref-5l`:
 * `sms-*.png`، `sms-empty-*.png`)؛ تصویرها `payambank-*.png` در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class PayambankScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun state(theme: String?, view: String = "sms", currency: String = "rial"): PayambankUiState {
        val f = PayambankTestData.viewModel(theme, view, currency)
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

    private fun show(state: PayambankUiState, events: MutableList<String>) {
        compose.setContent {
            PayambankScreen(
                state = state,
                onBack = { events += "back" },
                onFilter = { events += "filter:$it" },
                onUnwired = { events += "unwired:$it" },
                // فاز C (C-4b): زبانه‌ها، «ثبت تراکنش» و «بارگذاری پیامک‌های تستی شتاب» وصل شدند.
                actions = PayambankActions(
                    onTab = { events += "tab:$it" },
                    onRegister = { events += "register:$it" },
                    onLoadSamples = { events += "samples" },
                ),
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun inboxDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        val st = state(null)
        show(st, events)
        compose.onNodeWithText("پیامبانک هوشمند").assertExists()
        compose.onNodeWithText("۳ پیامک آماده ثبت").assertExists()
        compose.onNodeWithText("-۱,۴۵۰,۰۰۰").assertExists()
        compose.onNodeWithText("مانده: ۲۵,۸۰۰,۰۰۰").assertExists()
        val bitmap = capture("payambank-dark.png")
        assertPixel(bitmap, 5, 5, 0xFF181B20)
        // B223 (به‌جای B208): فقط کارت سربرگ ثابت است؛ زبانه‌ها، جست‌وجو، فیلترها و ردیف ابزار همراه کارت‌ها پیمایش می‌شوند.
        val header0 = compose.onNodeWithTag(PAYAMBANK_HEADER_TAG).fetchSemanticsNode().boundsInRoot
        val fetch0 = compose.onNodeWithText("دریافت از گوشی").fetchSemanticsNode().boundsInRoot.top
        assertTrue(fetch0 > header0.bottom)
        compose.onNodeWithTag(PAYAMBANK_LIST_TAG).performScrollToNode(hasText("سه‌شنبه، ۱۷ آذر ۱۴۰۵"))
        compose.onNodeWithText("سه‌شنبه، ۱۷ آذر ۱۴۰۵").assertExists()
        compose.onNodeWithTag(PAYAMBANK_LIST_TAG).performScrollToIndex(st.view!!.cards.size)
        compose.waitForIdle()
        capture("payambank-scrolled-dark.png")
        val header1 = compose.onNodeWithTag(PAYAMBANK_HEADER_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals(header0.top, header1.top, 0.5f)
        assertEquals(header0.bottom, header1.bottom, 0.5f)
        val fetch1 = compose.onAllNodesWithText("دریافت از گوشی").fetchSemanticsNodes()
        assertTrue("tools must scroll with the cards", fetch1.isEmpty() || fetch1[0].boundsInRoot.top < fetch0 - 1f)
        compose.onNodeWithTag(PAYAMBANK_LIST_TAG).performScrollToIndex(0)
        compose.waitForIdle()
        compose.onNodeWithText("دریافت از گوشی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("الگوهای پیامک").performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithText("ثبت تراکنش")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("آماده ثبت").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(
            listOf("unwired:FETCH_FROM_PHONE", "tab:PATTERNS", "register:0", "filter:UNREGISTERED"),
            events,
        )
    }

    @Test
    fun inboxLightRenders() {
        val events = mutableListOf<String>()
        show(state("light"), events)
        val bitmap = capture("payambank-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
        compose.onNodeWithTag(PAYAMBANK_LIST_TAG).performScrollToNode(hasText("ثبت مجدد سند"))
        compose.onAllNodesWithText("ثبت مجدد سند")[0].assertExists()
    }

    @Test
    fun emptyDarkShowsTheEmptyBox() {
        val events = mutableListOf<String>()
        show(state(null, "sms-empty", "toman"), events)
        compose.onNodeWithText("هیچ پیامکی در این دسته‌بندی یافت نشد").assertExists()
        capture("payambank-empty-dark.png")
        compose.onNodeWithText("بارگذاری پیامک‌های تستی شتاب").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("samples"), events)
    }

    @Test
    fun emptyLightRenders() {
        val events = mutableListOf<String>()
        show(state("light", "sms-empty", "toman"), events)
        val bitmap = capture("payambank-empty-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }
}
