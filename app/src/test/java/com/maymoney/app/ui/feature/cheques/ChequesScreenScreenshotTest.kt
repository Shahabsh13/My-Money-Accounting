package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeTypeFilter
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
 * رندر صفحهٔ «مدیریت چک‌ها» (۵i) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع WebView (`work/ref-5i`:
 * `v-all-{dark,light}.png`، `v-bounced-dark.png`، `v-search-none-*.png`)؛ تصویرها `cheques-*.png` در
 * `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ChequesScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun state(theme: String?, status: ChequeStatusFilter = ChequeStatusFilter.ALL, query: String = ""): ChequesUiState {
        val values = mutableMapOf("hesabno:currency" to "rial")
        if (theme != null) values["hesabno:theme"] = theme
        val stored = ChequesTestData.Stored(values)
        val vm = ChequesViewModel(ChequesTestData.useCase(ChequesTestData.Repo(), stored), stored)
        vm.selectStatus(status)
        vm.setQuery(query)
        assertEquals(0, stored.writes)
        return vm.state.value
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

    private fun show(state: ChequesUiState, events: MutableList<String>) {
        compose.setContent {
            ChequesScreen(
                state = state,
                onBack = { events += "back" },
                onType = { events += "type:$it" },
                onStatus = { events += "status:$it" },
                onQuery = { events += "query:$it" },
                onUnwired = { action, position -> events += "unwired:$action:$position" },
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun chequesDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        val state = state(null)
        show(state, events)
        compose.onNodeWithText("مدیریت چک‌ها").assertExists()
        compose.onNodeWithText("در جریان وصول (۴)").assertExists()
        compose.onNodeWithText("چک فروش به علی").assertExists()
        compose.onNodeWithText("شناسه صیاد: ۱۲۳۴۵۶۷۸۹۰۱۲۳۴۵۶").assertExists()
        compose.onNodeWithText("+ ۲۵،۰۰۰،۰۰۰ ریال").assertExists()
        compose.onAllNodesWithText("اسناد دریافتنی", useUnmergedTree = true)[0].assertExists()
        val bitmap = capture("cheques-dark.png")
        // زمینهٔ `main` (#0B111A) و زمینهٔ کارت «در جریان» (#342F22) در padding کارت اول.
        assertPixel(bitmap, 5, 5, 0xFF0B111A)
        assertPixel(bitmap, 22, 330, 0xFF342F22)

        compose.onAllNodesWithText("برگشت چک")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithText("تایید وصول به حساب")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("دریافتی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("برگشتی").performSemanticsAction(SemanticsActions.OnClick)
        val first = state.cards[0].card.position
        assertEquals(
            listOf("unwired:bounce:$first", "unwired:confirm:$first", "type:${ChequeTypeFilter.INCOME}", "status:${ChequeStatusFilter.BOUNCED}"),
            events,
        )
    }

    @Test
    fun chequesLightMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state("light"), events)
        compose.onNodeWithText("مدیریت چک‌ها").assertExists()
        compose.onNodeWithText("تایید پاس‌شدن و کسر از حساب").assertExists()
        val bitmap = capture("cheques-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
        assertPixel(bitmap, 22, 330, 0xFFFFF8E7)
    }

    @Test
    fun chequesBouncedDarkShowsBannerNotesAndStatus() {
        val events = mutableListOf<String>()
        show(state(null, ChequeStatusFilter.BOUNCED), events)
        compose.onNodeWithText("لغو ثبت پرداخت با حساب دیگر").assertExists()
        compose.onNodeWithText("حساب جایگزین قدیمی: صندوق", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("تسویه یا لغو مانده").assertExists()
        capture("cheques-bounced-dark.png")
        compose.onNodeWithText("تسویه یا لغو مانده").performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithText("تغییر وضعیت")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("لغو ثبت پرداخت با حساب دیگر").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:settle-remainder", "unwired:change-status", "unwired:cancel-resolution"), events.map { it.substringBeforeLast(':') })
    }

    @Test
    fun chequesEmptyLightShowsNotFoundBox() {
        val events = mutableListOf<String>()
        show(state("light", query = "zzz"), events)
        compose.onNodeWithText("چکی با این مشخصات یافت نشد").assertExists()
        capture("cheques-empty-light.png")
        compose.onNodeWithText("مدیریت چک‌ها").assertExists()
        compose.onAllNodesWithText("zzz")[0].assertExists()
    }
}
