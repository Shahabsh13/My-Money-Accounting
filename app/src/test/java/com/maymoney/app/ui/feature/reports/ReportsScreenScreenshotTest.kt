package com.maymoney.app.ui.feature.reports

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ReportBreakdownView
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.ui.feature.home.HomeAction
import com.maymoney.app.ui.feature.home.HomeSettings
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر صفحهٔ «گزارش‌ها» (۵h-2) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع ۵h-1 و آذر ۱۴۰۵، مثل عکس‌های WebView
 * (`ui-m09-exp-{dark,light}.png` و `ui-m09-exp-daily-chart-{dark,light}.png` در `work/ref-5h`)؛ خروجی در
 * `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ReportsScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = JalaliDate(1405, 9, 19)

    private fun state(theme: String?, chart: ReportChartMode, view: ReportBreakdownView): ReportsUiState = runBlocking {
        val stored = ReportsTestData.Stored(mutableMapOf("hesabno:simpleReports_year" to "1405", "hesabno:simpleReports_month" to "9"))
        val useCase = ReportsTestData.useCase(ReportsTestData.Transactions(ReportsTestData.transactions), stored)
        val settings = useCase.settings(today.toStorageString()).copy(chartMode = chart, breakdownView = view)
        ReportsViewModel.state(useCase(settings, today.toStorageString()), HomeSettings(numberFormatRaw = "standard", themeRaw = theme), today)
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

    private fun show(state: ReportsUiState, events: MutableList<String>) {
        compose.setContent {
            ReportsScreen(
                state = state,
                onPrevious = { events += "previous" },
                onNext = { events += "next" },
                onOpenSheet = { events += "sheet" },
                onSide = { events += "side:$it" },
                onChartMode = { events += "chart:$it" },
                onBreakdown = { events += "view:$it" },
                onAdvanced = { events += "advanced" },
                onCategory = { events += "category:$it" },
                onAction = { events += "action:$it" },
                onHome = { events += "home" },
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun reportsDarkMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        show(state(null, ReportChartMode.COMPARE, ReportBreakdownView.LIST), events)
        compose.onNodeWithText("آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("۲۰,۹۲۴,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("اختلاف با ماه قبل").assertExists()
        compose.onNodeWithText("پولم کجا خرج شده؟").assertExists()
        compose.onNodeWithText("اجاره خانه").assertExists()
        val bitmap = capture("reports-dark.png")
        // زمینهٔ `main` (#0B111A) و زمینهٔ کارت نمودار (#20242B) نزدیک لبهٔ راست آن.
        assertPixel(bitmap, 5, 5, 0xFF0B111A)
        assertPixel(bitmap, 365, 300, 0xFF20242B)
        // زبانهٔ فعال «هزینه»: rose-500/15 روی #0B111A (نه سفید زیر زمینهٔ نیمه‌شفاف).
        val density = compose.activity.resources.displayMetrics.density
        val tab = bitmap.getPixel((230 * density).toInt(), (155 * density).toInt())
        assertTrue(Integer.toHexString(tab), (tab shr 16) and 0xFF < 0x60)

        compose.onNodeWithContentDescription("دوره قبل").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("دوره بعد").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("آذر ۱۴۰۵").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("درآمد").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("روزانه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("نمودار تفکیکی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("پیشرفته").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("اجاره خانه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("تراکنش‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("خانه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(
            listOf(
                "previous", "next", "sheet", "side:${ReportSide.INCOME}", "chart:${ReportChartMode.DAILY}", "view:${ReportBreakdownView.CHART}",
                "advanced", "category:اجاره خانه", "action:${HomeAction.TabTransactions}", "home",
            ),
            events,
        )
    }

    /** B162: در نمای «مقایسه» لمس ستون دورهٔ قبل/بعد (دکمه‌های `H`/`ke` WebView) همان دورهٔ قبل/بعد را انتخاب می‌کند. */
    @Test
    fun compareSideBarsSelectThePreviousAndNextPeriod() {
        val events = mutableListOf<String>()
        val st = state(null, ReportChartMode.COMPARE, ReportBreakdownView.LIST)
        show(st, events)
        if (st.previousHeight != null) compose.onNodeWithContentDescription("مشاهده دوره قبل").performSemanticsAction(SemanticsActions.OnClick)
        if (st.nextHeight != null) compose.onNodeWithContentDescription("مشاهده دوره بعد").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue("نمودار مقایسه دست‌کم یک ستون کناری دارد", st.previousHeight != null || st.nextHeight != null)
        assertEquals(listOfNotNull(st.previousHeight?.let { "previous" }, st.nextHeight?.let { "next" }), events)
    }

    /**
     * تصمیم صاحب پروژه (سؤال ۷): روز ۱۶ آذر، درآمد با جمع منفی (فقط «حقوق» −۱۳۰٬۰۰۰) در نمای «نمودار تفکیکی»: Native نه
     * دایره رسم می‌کند نه نشان درصد و نوار سهم؛ فقط ردیف با نام و مبلغ (`reports-negative-dark.png`).
     */
    @Test
    fun reportsNegativeTotalHidesDonutAndPercentages() {
        val stored = ReportsTestData.Stored(
            mutableMapOf(
                "hesabno:simpleReports_periodType" to "daily",
                "hesabno:simpleReports_currentDateStr" to "1405/09/16",
                "hesabno:simpleReports_activeTab" to "income",
                "hesabno:simpleReports_breakdownView" to "chart",
            ),
        )
        val ui = runBlocking {
            val useCase = ReportsTestData.useCase(ReportsTestData.Transactions(ReportsTestData.transactions), stored)
            ReportsViewModel.state(useCase(useCase.settings(today.toStorageString()), today.toStorageString()), HomeSettings(numberFormatRaw = "standard"), today)
        }
        show(ui, mutableListOf())
        assertTrue(compose.onAllNodesWithText("حقوق").fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText("-۱۳۰,۰۰۰ ریال").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("%۱۰۰.۰").assertDoesNotExist()
        capture("reports-negative-dark.png")
    }

    @Test
    fun reportsLightMatchesTheWebViewReference() {
        show(state("light", ReportChartMode.COMPARE, ReportBreakdownView.LIST), mutableListOf())
        compose.onNodeWithText("۲۰,۹۲۴,۰۰۰ ریال").assertExists()
        val bitmap = capture("reports-light.png")
        assertPixel(bitmap, 5, 5, 0xFFDFE8EE)
        assertPixel(bitmap, 365, 300, 0xFFFFFFFF) // UI-M5: کارت نرم روشن سفید (قبلاً #E6EDF1)
    }

    @Test
    fun dailyChartAndDonutDark() {
        show(state(null, ReportChartMode.DAILY, ReportBreakdownView.CHART), mutableListOf())
        compose.onNodeWithText("میانگین هزینه روزانه", substring = true).assertExists()
        compose.onNodeWithText("۶۹۷,۴۶۷ ریال").assertExists()
        compose.onNodeWithText("۳۰ آذر").assertExists()
        capture("reports-daily-chart-dark.png")
    }

    @Test
    fun dailyChartAndDonutLight() {
        show(state("light", ReportChartMode.DAILY, ReportBreakdownView.CHART), mutableListOf())
        compose.onNodeWithText("۱ آذر").assertExists()
        capture("reports-daily-chart-light.png")
    }
}
