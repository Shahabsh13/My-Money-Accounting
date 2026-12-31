package com.maymoney.app.ui.feature.reports

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportRangeStep
import com.maymoney.app.reports.AdvancedReportsTestData
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlin.math.abs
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
 * رندر بند ۹-۲ «گزارش‌ها» روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ ساختگی مرجع بند ۹، هم‌نام مرجع‌های موبایل WebView در
 * `docs/references/item9`: `reports-{drill,drill-daily,drill-income,custom-sheet,custom,tooltip,tooltip-first,tooltip-last,adv-menu}-
 * {dark,light}.png` (۱۸ عکس + `*.bounds.txt` در `app/build/home-screenshots`، artifact `native-screenshots`). وضعیت هر نما با همان
 * لمس‌های اسکریپت مرجع از [ReportsViewModel] ساخته می‌شود.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ReportsAdvancedScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val density get() = compose.activity.resources.displayMetrics.density

    private fun capture(name: String): Bitmap {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, density, name)
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Float, yDp: Float, expected: Long, tolerance: Int = 3) {
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(
            Integer.toHexString(pixel) + " != " + java.lang.Long.toHexString(expected),
            listOf(16, 8, 0).all { s -> abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= tolerance },
        )
    }

    private fun show(state: ReportsUiState, events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            ReportsScreen(
                state = state,
                onAdvanced = { events += "advanced" },
                onSimple = { events += "simple" },
                onAdvancedEntry = { events += "entry:$it" },
                onCategory = { events += "category:$it" },
                onDay = { events += "day:$it" },
                onDrillBack = { events += "back" },
                onDrillPrevious = { events += "drillPrevious" },
                onDrillNext = { events += "drillNext" },
                onDrillOpenSheet = { events += "drillSheet" },
                onDrillChartMode = { events += "drillChart:$it" },
                onDocument = { events += "document:$it" },
                onPickerStep = { events += "step:$it" },
                onPickerPreviousMonth = { events += "previousMonth" },
                onPickerNextMonth = { events += "nextMonth" },
                onPickerDay = { events += "pickDay:$it" },
                onPickerToday = { events += "today" },
                onPickerMonthStart = { events += "monthStart" },
                onPickerYearStart = { events += "yearStart" },
                onPickerConfirm = { events += "confirm" },
                onPickerCancel = { events += "cancel" },
            )
        }
        compose.waitForIdle()
    }

    private fun theme(dark: Boolean): String? = if (dark) null else "light"

    private fun vm(extra: Map<String, String> = emptyMap(), dark: Boolean = true, items: List<com.maymoney.app.domain.model.Transaction> = AdvancedReportsTestData.transactions) =
        ReportsAdvancedUiTestData.viewModel(ReportsAdvancedUiTestData.m09(extra), items, theme(dark)).viewModel

    private fun drill(dark: Boolean): Bitmap {
        val vm = vm(dark = dark)
        vm.openDrill("خوراک")
        val events = mutableListOf<String>()
        show(vm.state.value, events)
        compose.onNodeWithText("تراکنش‌های «خوراک»").assertExists()
        compose.onNodeWithText("هزینه آذر ۱۴۰۵").assertExists()
        assertEquals(2, compose.onAllNodesWithText("۱,۳۷۰,۰۰۰ ریال").fetchSemanticsNodes().size)
        // UI-M4 (نمونهٔ طراحی ۴): سرگروه تاریخ (۱۰۵، با روز هفته) سربرگ روز چسبان قالب صورتحساب است (پیش‌تر واژه به واژه).
        val dayHeaders = compose.onAllNodesWithTag(DAY_HEADER_TAG, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue(dayHeaders.isNotEmpty())
        compose.onNode(hasContentDescription("تاریخ دوشنبه،", substring = true), useUnmergedTree = true).assertExists()
        compose.onNodeWithText("سند 29").assertExists()
        val bitmap = capture("reports-drill-${if (dark) "dark" else "light"}")
        if (dark) {
            compose.onNodeWithText("بازگشت").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithContentDescription("دوره قبل").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithContentDescription("دوره بعد").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("آذر ۱۴۰۵").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("روزانه").performSemanticsAction(SemanticsActions.OnClick)
            compose.onAllNodesWithText("سند 29")[0].performSemanticsAction(SemanticsActions.OnClick)
            val position = vm.state.value.drill!!.rows.first().position
            assertEquals(listOf("back", "drillPrevious", "drillNext", "drillSheet", "drillChart:${ReportChartMode.DAILY}", "document:$position"), events)
        }
        return bitmap
    }

    /** UI-M4: پیکسل سطح کارت روز (سطح [com.maymoney.app.ui.feature.home.homeCard]) درون نخستین ردیف سند، نزدیک لبهٔ راست. */
    private fun rowSurface(bitmap: Bitmap, expected: Long) {
        val density = compose.activity.resources.displayMetrics.density
        val row = compose.onAllNodesWithTag("statement-row", useUnmergedTree = true).fetchSemanticsNodes().first().boundsInRoot
        assertPixel(bitmap, row.right / density - 4f, (row.top + row.bottom) / 2f / density, expected)
    }

    @Test
    fun drillDark() {
        val bitmap = drill(true)
        assertPixel(bitmap, 5f, 5f, 0xFF0B111A)
        // UI-M4: ردیف‌ها روی کارت روز قالب صورتحساب (سطح کارت تیره #19202A؛ پیش‌تر کارت فهرست #202833).
        rowSurface(bitmap, 0xFF19202A)
    }

    @Test
    fun drillLight() {
        val bitmap = drill(false)
        assertPixel(bitmap, 5f, 5f, 0xFFDFE8EE)
        rowSurface(bitmap, 0xFFFFFFFF)
    }

    private fun drillDaily(dark: Boolean) {
        val vm = vm(dark = dark)
        vm.openDrill("خوراک")
        vm.drillChartMode(ReportChartMode.DAILY)
        show(vm.state.value)
        compose.onNodeWithText("میانگین روزانه ", substring = true).assertExists()
        compose.onNodeWithText("۴۵۶,۶۶۷ ریال").assertExists()
        capture("reports-drill-daily-${if (dark) "dark" else "light"}")
    }

    @Test fun drillDailyDark() = drillDaily(true)

    @Test fun drillDailyLight() = drillDaily(false)

    private fun drillIncome(dark: Boolean) {
        val vm = vm(mapOf("activeTab" to "income"), dark)
        vm.openDrill("حقوق")
        show(vm.state.value)
        compose.onNodeWithText("تراکنش‌های «حقوق»").assertExists()
        compose.onNodeWithText("-۱۳۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("اصلاح حقوق").assertExists()
        capture("reports-drill-income-${if (dark) "dark" else "light"}")
    }

    @Test fun drillIncomeDark() = drillIncome(true)

    @Test fun drillIncomeLight() = drillIncome(false)

    private fun customSheet(dark: Boolean) {
        val vm = vm(dark = dark)
        vm.openSheet()
        vm.selectPeriodType(ReportPeriodType.CUSTOM)
        val events = mutableListOf<String>()
        show(vm.state.value, events)
        compose.onNodeWithText("مرحله ۱ از ۲: انتخاب «از تاریخ»").assertExists()
        compose.onNodeWithText("یکشنبه، ۱ آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("امروز، ۱۹ آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("تأیید و اعمال بازه").assertExists()
        val bitmap = capture("reports-custom-sheet-${if (dark) "dark" else "light"}")
        // لایهٔ تمام‌صفحه: زمینهٔ برگه روی نوار پایین.
        assertPixel(bitmap, 200f, 840f, if (dark) 0xFF181B20 else 0xFFEEF3F6)
        if (dark) {
            compose.onNodeWithText(". تا تاریخ (پایان)").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithContentDescription("ماه قبل").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithContentDescription("ماه بعد").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("۲۵").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("امروز").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("از اول ماه جاری").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("از اول امسال").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("تأیید و اعمال بازه").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("انصراف").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithContentDescription("بستن").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(
                listOf("step:${ReportRangeStep.END}", "previousMonth", "nextMonth", "pickDay:25", "today", "monthStart", "yearStart", "confirm", "cancel", "cancel"),
                events,
            )
        }
    }

    @Test fun customSheetDark() = customSheet(true)

    @Test fun customSheetLight() = customSheet(false)

    private fun custom(dark: Boolean) {
        val vm = vm(mapOf("periodType" to "custom", "customRange" to "{\"start\":\"1405/09/05\",\"end\":\"1405/09/15\"}"), dark)
        show(vm.state.value)
        assertEquals("۰۹/۰۵ تا ۰۹/۱۵", vm.state.value.periodLabel)
        // جمع و اختلاف با دورهٔ قبل (صفر) یک متن‌اند.
        assertEquals(2, compose.onAllNodesWithText("۵,۴۷۲,۰۰۰ ریال").fetchSemanticsNodes().size)
        capture("reports-custom-${if (dark) "dark" else "light"}")
    }

    @Test fun customDark() = custom(true)

    @Test fun customLight() = custom(false)

    private fun tooltip(name: String, extra: Map<String, String>, day: String, label: String, amount: String, dark: Boolean): Bitmap {
        val vm = vm(extra + ("chartMode" to "daily"), dark)
        vm.selectDay(day)
        show(vm.state.value)
        // برچسب حباب ممکن است با برچسب محور («۱ آذر»، «۳۰ آذر») یکی باشد.
        assertTrue(compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText(amount).fetchSemanticsNodes().isNotEmpty())
        return capture("$name-${if (dark) "dark" else "light"}")
    }

    @Test fun tooltipDark() { tooltip("reports-tooltip", emptyMap(), "1405/09/03", "۳ آذر", "۱,۲۰۰,۰۰۰ ریال", true) }

    /** لمس ستون سوم نمودار (dir=ltr: روز اول در چپ) همان روز را می‌دهد. */
    @Test
    fun dayColumnTap() {
        val events = mutableListOf<String>()
        show(vm(mapOf("chartMode" to "daily")).state.value, events)
        compose.onNodeWithTag(DAILY_CHART_TAG).performTouchInput { click(Offset(width * 0.0786f, height / 2f)) }
        assertEquals(listOf("day:1405/09/03"), events)
    }

    @Test fun tooltipLight() { tooltip("reports-tooltip", emptyMap(), "1405/09/03", "۳ آذر", "۱,۲۰۰,۰۰۰ ریال", false) }

    @Test fun tooltipFirstDark() { tooltip("reports-tooltip-first", emptyMap(), "1405/09/01", "۱ آذر", "۰", true) }

    @Test fun tooltipFirstLight() { tooltip("reports-tooltip-first", emptyMap(), "1405/09/01", "۱ آذر", "۰", false) }

    @Test fun tooltipLastDark() { tooltip("reports-tooltip-last", mapOf("activeTab" to "income"), "1405/09/30", "۳۰ آذر", "۰", true) }

    @Test fun tooltipLastLight() { tooltip("reports-tooltip-last", mapOf("activeTab" to "income"), "1405/09/30", "۳۰ آذر", "۰", false) }

    private fun menu(dark: Boolean): Bitmap = menuOf(
        ReportsAdvancedUiTestData.viewModel(ReportsAdvancedUiTestData.m09().apply { put("hesabno:reportsMode", "advanced") }, theme = theme(dark)).viewModel,
        dark,
    )

    private fun menuOf(vm: ReportsViewModel, dark: Boolean): Bitmap {
        val events = mutableListOf<String>()
        show(vm.state.value, events)
        compose.onNodeWithText("خلاصه گزارش مالی").assertExists()
        compose.onNodeWithText("ترازنامه آزمایشی استاندارد").assertExists()
        compose.onNodeWithText("تراز ۴ ستونی").assertExists()
        compose.onNodeWithText("آذر ۱۴۰۵").assertDoesNotExist()
        val bitmap = capture("reports-adv-menu-${if (dark) "dark" else "light"}")
        compose.onNodeWithText("خلاصه گزارش مالی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ساده").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("entry:summary", "simple"), events)
        return bitmap
    }

    /** N22 (UI-M6): هر ردیف منو کارت نرم جدا روی صفحه (تیره سطح کارت خانه #19202A، روشن سفید)؛ بی قاب دربرگیرنده. */
    private fun menuRowSurface(bitmap: Bitmap, expected: Long) {
        val density = compose.activity.resources.displayMetrics.density
        val title = compose.onNodeWithText("خلاصه گزارش مالی").fetchSemanticsNode().boundsInRoot
        assertPixel(bitmap, 393f - 15f - 4f, (title.top + title.bottom) / 2f / density, expected)
        // لبهٔ چپ کارت‌ها (۱۵dp) بیرونش زمینهٔ صفحه است، نه قاب دربرگیرنده.
        assertPixel(bitmap, 3f, (title.top + title.bottom) / 2f / density, if (expected == 0xFF19202A) 0xFF0B111A else 0xFFDFE8EE)
    }

    @Test
    fun advancedMenuDark() {
        val bitmap = menu(true)
        assertPixel(bitmap, 5f, 5f, 0xFF0B111A)
        menuRowSurface(bitmap, 0xFF19202A)
    }

    @Test
    fun advancedMenuLight() {
        val bitmap = menu(false)
        assertPixel(bitmap, 5f, 5f, 0xFFDFE8EE)
        menuRowSurface(bitmap, 0xFFFFFFFF)
    }

    /** تصمیم ۷ بند ۹: ⚠ کهربایی پیش از مبلغ با توضیح «مبلغ نامعتبر»؛ مبلغ «۰ ریال» و جمع بی‌اثر. */
    @Test
    fun invalidAmountBadge() {
        val vm = vm(items = AdvancedReportsTestData.transactionsWithInvalid)
        vm.openDrill("خوراک")
        show(vm.state.value)
        compose.onNodeWithContentDescription(INVALID_AMOUNT_LABEL).assertExists()
        compose.onNodeWithText("مبلغ خراب").assertExists()
        assertTrue(compose.onAllNodesWithText("۱,۳۷۰,۰۰۰ ریال").fetchSemanticsNodes().isNotEmpty())
        capture("reports-drill-invalid-dark")
    }
}
