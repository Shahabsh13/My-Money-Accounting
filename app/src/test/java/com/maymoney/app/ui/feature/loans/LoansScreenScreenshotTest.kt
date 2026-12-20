package com.maymoney.app.ui.feature.loans

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LoanPageTab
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
 * رندر صفحهٔ «وام‌ها و تسهیلات» (۵j) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع WebView (`work/ref-5j`:
 * `loans-*.png`، `purchases-*.png`، `loan-schedule-*.png`)؛ تصویرها `loans-*.png` در `app/build/home-screenshots`
 * (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class LoansScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun state(theme: String?, tab: LoanPageTab = LoanPageTab.LOANS, schedule: LegacyId? = null): LoansUiState {
        val (vm, _, stored) = LoansTestData.viewModel(theme)
        vm.selectTab(tab)
        if (schedule != null) vm.openSchedule(schedule)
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

    private fun show(state: LoansUiState, events: MutableList<String>) {
        compose.setContent {
            LoansScreen(
                state = state,
                onBack = { events += "back" },
                onTab = { events += "tab:$it" },
                onFilter = { events += "filter:$it" },
                onOpenSchedule = { events += "schedule:${it?.text}" },
                onCloseSchedule = { events += "close" },
                onScheduleStatus = { events += "status:$it" },
                onScheduleLoan = { events += "loan:${it?.text}" },
                onUnwired = { events += "unwired:$it" },
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun loansDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state(null), events)
        compose.onNodeWithText("وام‌ها و تسهیلات").assertExists()
        compose.onNodeWithText("در حال پرداخت (۲)").assertExists()
        compose.onNodeWithText("وام مسکن").assertExists()
        compose.onNodeWithText("قسط معوقه دارد").assertExists()
        compose.onNodeWithText("تاریخ دریافت: دوشنبه، ۱۰ فروردین ۱۴۰۵ • ۱۲ قسط").assertExists()
        compose.onNodeWithText("۵۰،۰۰۰،۰۰۰ ریال (۵ قسط)").assertExists()
        val bitmap = capture("loans-dark.png")
        assertPixel(bitmap, 5, 5, 0xFF0B111A)
        compose.onNodeWithText("ثبت وام جدید").performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithText("مشاهده و تسویه اقساط این وام")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("تسویه شده (۱)").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("خرید و اقساط").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:ADD", "schedule:1", "filter:COMPLETED", "tab:PURCHASES"), events)
    }

    @Test
    fun loansLightMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state("light"), events)
        compose.onNodeWithText("کارمزد اولیه کسر شده توسط بانک:").assertExists()
        val bitmap = capture("loans-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }

    @Test
    fun purchasesDarkShowsLotteryAndSeller() {
        val events = mutableListOf<String>()
        show(state(null, LoanPageTab.PURCHASES), events)
        compose.onNodeWithText("خلاصه وضعیت خریدها و تعهدات اقساطی").assertExists()
        compose.onNodeWithText("دیجی‌کالا").assertExists()
        compose.onNodeWithText("نوبت: دور سوم").assertExists()
        compose.onNodeWithText("وجه قرعه‌کشی دریافت شده است").assertExists()
        // پرسش ۱۴ (A-3): خانهٔ دوم کارت قرعه‌کشی «مبلغ کل سهم:» با مبلغ کل (صندوق فامیلی ۶۰ میلیون).
        compose.onAllNodesWithText("مبلغ کل سهم:")[0].assertExists()
        compose.onAllNodesWithText("۶۰،۰۰۰،۰۰۰ ریال")[0].assertExists()
        capture("purchases-dark.png")
        compose.onNodeWithText("ثبت دریافت وجه قرعه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:LOTTERY_RECEIVED"), events)
    }

    @Test
    fun purchasesLightRenders() {
        val events = mutableListOf<String>()
        show(state("light", LoanPageTab.PURCHASES), events)
        compose.onNodeWithText("ثبت قسط جدید").assertExists()
        val bitmap = capture("purchases-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }

    @Test
    fun loanScheduleDarkShowsBannerChipsAndRows() {
        val events = mutableListOf<String>()
        show(state(null, schedule = LegacyId("1", true)), events)
        compose.onNodeWithText("بازگشت به فهرست وام‌ها").assertExists()
        compose.onNodeWithText("شما ۳ قسط وام سررسید گذشته دارید!").assertExists()
        compose.onNodeWithText("همه اقساط (۲۲)").assertExists()
        compose.onAllNodesWithText("قسط ۶ از ۱۲")[0].assertExists()
        capture("loan-schedule-dark.png")
        compose.onAllNodesWithText("پرداخت")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("نمایش معوقه‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("بازگشت به فهرست وام‌ها").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:PAY", "status:OVERDUE", "close"), events)
    }

    @Test
    fun loanScheduleLightRenders() {
        val events = mutableListOf<String>()
        show(state("light", schedule = LegacyId("1", true)), events)
        compose.onAllNodesWithText("وام مسکن")[0].assertExists()
        val bitmap = capture("loan-schedule-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
    }
}
