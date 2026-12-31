package com.maymoney.app.ui.feature.reports

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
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
 * رندر بند ۹-۴ «گزارش هزینه و درآمد» روی JVM (Robolectric، ۳۹۳dp) با دادهٔ ساختگی مرجع بند ۹، هم‌نام مرجع‌های موبایل WebView در
 * `docs/references/item9`: `reports-pnl-{dark,light}` (۸۷۳dp)، `reports-pnl-full-{dark,light}` (صفحهٔ کامل ۳۴۶۹dp)،
 * `reports-pnl-categories-{dark,light}` (۱۴۰۸dp) و `reports-pnl-resources-{dark,light}` (۹۷۹dp)، با `@Config` روی متد؛ و نماهای
 * بی‌مرجع `reports-pnl-{bubble,month-sheet,drill,cash,invalid}-dark` برای حباب ستون، برگهٔ ماه، تفکیک تفصیلی، صندوق‌ها (B23/B28) و
 * نشان ⚠ مبلغ نامعتبر (تصمیم ۷). وضعیت هر نما با همان لمس‌های اسکریپت مرجع از [ExpenseIncomeViewModel] ساخته می‌شود؛ عکس‌ها و
 * `*.bounds.txt` در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ExpenseIncomeScreenshotTest {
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

    private fun show(vm: ExpenseIncomeViewModel, events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by vm.state.collectAsState()
            ExpenseIncomeScreen(
                state = state,
                onBack = { events += "back" },
                onTab = { events += "tab:$it" },
                onPreviousMonth = { events += "previous" },
                onNextMonth = { events += "next" },
                onCurrentMonth = { events += "current" },
                onOpenMonthSheet = { events += "sheet" },
                onCloseMonthSheet = { events += "closeSheet" },
                onSheetYear = { events += "year:$it" },
                onSelectMonth = { events += "month:$it" },
                onBar = { column, income -> events += "bar:$column:$income" },
                onDismissBubble = { events += "dismiss" },
                onDay = { events += "day:$it" },
                onDocument = { events += "document:$it" },
                onSide = { events += "side:$it" },
                onDrill = { events += "drill:$it" },
                onBackToAll = { events += "all" },
                onSources = { events += "sources:$it" },
            )
        }
        compose.waitForIdle()
    }

    private fun theme(dark: Boolean): String? = if (dark) null else "light"

    private fun suffix(dark: Boolean) = if (dark) "dark" else "light"

    private fun stats(dark: Boolean, name: String) {
        val setup = ExpenseIncomeUiTestData.viewModel(theme(dark))
        val events = mutableListOf<String>()
        show(setup.viewModel, events)
        compose.onNodeWithText("گزارش هزینه و درآمد").assertExists()
        // کارت ماه و برچسب ستون میانی نمودار
        assertEquals(2, compose.onAllNodesWithText("آذر ۱۴۰۵").fetchSemanticsNodes().size)
        compose.onNodeWithText("۳۰ روز").assertExists()
        compose.onNodeWithText("۳۳,۶۴۵,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("مازاد دوره").assertExists()
        compose.onNodeWithText("روزانه: ۸۶۰,۸۳۳ ریال").assertExists()
        compose.onNodeWithText("نمودار مقایسه درآمد و هزینه ۳ ماهه").assertExists()
        compose.onNodeWithText("تراکنش‌ها به تفکیک روز").assertExists()
        compose.onNodeWithText("۳۰ سند").assertExists()
        compose.onNodeWithText("سند 29").assertExists()
        // B30 (تصمیم مالک ۲۰۲۶-۱۲-۱۸): قلم «ملت» سند درآمد مرکب سبز «+۵،۰۰۰،۰۰۰» (کنار «جمع روز» ۱۳ آذر)، انتقال «قرض به رضا» بی علامت.
        assertTrue(compose.onAllNodesWithText("+۵,۰۰۰,۰۰۰ ریال").fetchSemanticsNodes().size >= 2)
        compose.onNodeWithText("۳,۰۰۰,۰۰۰ ریال").assertExists()
        assertEquals(0, compose.onAllNodesWithText("-۵,۰۰۰,۰۰۰ ریال").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("+۳,۰۰۰,۰۰۰ ریال").fetchSemanticsNodes().size)
        val bitmap = capture("$name-${suffix(dark)}")
        assertPixel(bitmap, 5f, 5f, if (dark) 0xFF0B111A else 0xFFDFE8EE)
        if (dark && name == "reports-pnl") {
            compose.onNodeWithContentDescription("بازگشت به منوی گزارش‌ها").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("ماه جاری").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithContentDescription("انتخاب ماه و سال گزارش").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithContentDescription("هزینه آذر ۱۴۰۵").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("دسته‌بندی‌ها").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("سند 29").performSemanticsAction(SemanticsActions.OnClick)
            val position = setup.viewModel.state.value.days.first().rows.first().position
            assertEquals(listOf("back", "current", "sheet", "bar:1:false", "tab:categories", "document:$position"), events)
        }
        assertEquals(0, setup.stored.writes)
        assertTrue(setup.advanced.keysRead.none { it == "hesabno:currency" })
    }

    @Test fun statsDark() = stats(true, "reports-pnl")

    @Test fun statsLight() = stats(false, "reports-pnl")

    @Test
    @Config(qualifiers = "w393dp-h3469dp-xxhdpi")
    fun fullDark() = stats(true, "reports-pnl-full")

    @Test
    @Config(qualifiers = "w393dp-h3469dp-xxhdpi")
    fun fullLight() = stats(false, "reports-pnl-full")

    private fun categories(dark: Boolean) {
        val setup = ExpenseIncomeUiTestData.viewModel(theme(dark))
        setup.viewModel.selectTab("categories")
        val events = mutableListOf<String>()
        show(setup.viewModel, events)
        compose.onNodeWithText("هزینه‌ها (۲۵,۸۲۵,۰۰۰ ریال)").assertExists()
        compose.onNodeWithText("درآمدها (۵۹,۴۷۰,۰۰۰ ریال)").assertExists()
        compose.onNodeWithText("سهم سرفصل‌ها از کل").assertExists()
        // B29: ردیف منفی «فروش» (−۱۰۰،۰۰۰) آخر فهرست: ۹ سرفصل.
        compose.onNodeWithText("۹ سرفصل").assertExists()
        compose.onNodeWithText("-۱۰۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("تفکیک کامل سرفصل‌ها به ترتیب بیشترین مبلغ").assertExists()
        compose.onNodeWithTag("expense-income-donut").assertExists()
        // B25: «کارمزد بانکی» در فهرست، «حمل و نقل» (برگشت‌خورده) نه
        compose.onNodeWithText("کارمزد بانکی").assertExists()
        assertEquals(0, compose.onAllNodesWithText("حمل و نقل").fetchSemanticsNodes().size)
        // «اجاره خانه» در راهنمای دونات و فهرست
        assertEquals(2, compose.onAllNodesWithText("اجاره خانه").fetchSemanticsNodes().size)
        val bitmap = capture("reports-pnl-categories-${suffix(dark)}")
        assertPixel(bitmap, 5f, 5f, if (dark) 0xFF0B111A else 0xFFDFE8EE)
        if (dark) {
            compose.onNodeWithText("درآمدها (۵۹,۴۷۰,۰۰۰ ریال)").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("کارمزد بانکی").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(listOf("side:false", "drill:کارمزد بانکی"), events)
        }
        assertEquals(0, setup.stored.writes)
    }

    @Test
    @Config(qualifiers = "w393dp-h1408dp-xxhdpi")
    fun categoriesDark() = categories(true)

    @Test
    @Config(qualifiers = "w393dp-h1408dp-xxhdpi")
    fun categoriesLight() = categories(false)

    private fun resources(dark: Boolean) {
        val setup = ExpenseIncomeUiTestData.viewModel(theme(dark))
        setup.viewModel.selectTab("sources")
        val events = mutableListOf<String>()
        show(setup.viewModel, events)
        compose.onNodeWithText("حساب‌های بانکی (۲)").assertExists()
        compose.onNodeWithText("صندوق‌های نقدی (۱)").assertExists()
        compose.onNodeWithText("+۳۳,۳۲۵,۰۰۰ ریال").assertExists()
        // «برداشتی» و «خروجی» ملت
        assertEquals(2, compose.onAllNodesWithText("-۳۸,۱۷۵,۰۰۰ ریال").fetchSemanticsNodes().size)
        compose.onNodeWithText("+۷۱,۵۰۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("ملت").assertExists()
        compose.onNodeWithText("بانک ملی").assertExists()
        compose.onNodeWithText("+۲۲,۳۷۵,۰۰۰ ریال").assertExists()
        val bitmap = capture("reports-pnl-resources-${suffix(dark)}")
        assertPixel(bitmap, 5f, 5f, if (dark) 0xFF0B111A else 0xFFDFE8EE)
        if (dark) {
            compose.onNodeWithText("صندوق‌های نقدی (۱)").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("حساب‌های بانکی (۲)").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(listOf("sources:false", "sources:true"), events)
        }
        assertEquals(0, setup.stored.writes)
    }

    @Test
    @Config(qualifiers = "w393dp-h979dp-xxhdpi")
    fun resourcesDark() = resources(true)

    @Test
    @Config(qualifiers = "w393dp-h979dp-xxhdpi")
    fun resourcesLight() = resources(false)

    @Test
    fun bubble() {
        val setup = ExpenseIncomeUiTestData.viewModel()
        setup.viewModel.toggleBar(1, false)
        show(setup.viewModel)
        compose.onNodeWithTag("expense-income-bubble").assertExists()
        compose.onNodeWithText("آذر ۱۴۰۵ (ماه انتخابی)").assertExists()
        capture("reports-pnl-bubble-dark")
    }

    @Test
    fun monthSheet() {
        val setup = ExpenseIncomeUiTestData.viewModel()
        setup.viewModel.openMonthSheet()
        val events = mutableListOf<String>()
        show(setup.viewModel, events)
        compose.onNodeWithTag("expense-income-month-sheet").assertExists()
        compose.onNodeWithText("سال ۱۴۰۵").assertExists()
        capture("reports-pnl-month-sheet-dark")
        compose.onNodeWithContentDescription("سال بعد").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("اسفند").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("year:1", "month:12"), events)
    }

    @Test
    @Config(qualifiers = "w393dp-h1408dp-xxhdpi")
    fun drill() {
        val setup = ExpenseIncomeUiTestData.viewModel()
        setup.viewModel.selectTab("categories")
        setup.viewModel.drill("خوراک")
        show(setup.viewModel)
        compose.onNodeWithText("سهم تفصیلی‌های خوراک").assertExists()
        // B31: «مستقیم (خوراک)» در راهنما و فهرست؛ شمار تازه (B27).
        compose.onNodeWithText("تفصیلی ۲").assertExists() // 099
        assertEquals(2, compose.onAllNodesWithText("مستقیم (خوراک)").fetchSemanticsNodes().size)
        compose.onNodeWithText("ریز اقلام تفصیلی سرفصل خوراک").assertExists()
        capture("reports-pnl-drill-dark")
    }

    /** B29 (تصمیم مالک ۲۰۲۶-۱۲-۱۸): «برگشت وجه» −۲۰۰،۰۰۰ ردیف منفی «لوازم التحریر»، درصد از جمع خالص، بی نوار و بی برش دونات. */
    @Test
    @Config(qualifiers = "w393dp-h1408dp-xxhdpi")
    fun refundDrill() {
        val setup = ExpenseIncomeUiTestData.viewModel()
        setup.viewModel.selectTab("categories")
        setup.viewModel.drill("لوازم التحریر")
        show(setup.viewModel)
        compose.onNodeWithText("برگشت وجه").assertExists()
        compose.onNodeWithText("-۲۰۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("(-۴/۳٪)").assertExists()
        // «مستقیم (لوازم التحریر)» در راهنما و فهرست؛ «برگشت وجه» فقط در فهرست.
        assertEquals(2, compose.onAllNodesWithText("مستقیم (لوازم التحریر)").fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodesWithText("برگشت وجه").fetchSemanticsNodes().size)
        capture("reports-pnl-refund-dark")
        assertEquals(0, setup.stored.writes)
    }

    @Test
    @Config(qualifiers = "w393dp-h979dp-xxhdpi")
    fun cash() {
        val setup = ExpenseIncomeUiTestData.viewModel()
        setup.viewModel.selectTab("sources")
        setup.viewModel.selectSources(false)
        show(setup.viewModel)
        // B23: خلاصهٔ صندوق‌ها از خود صندوق‌ها (WebView همان اعداد بانک‌ها)
        assertTrue(compose.onAllNodesWithText("-۲,۱۸۰,۰۰۰ ریال").fetchSemanticsNodes().size >= 2)
        // «واریزی» خلاصه و «ورودی» کارت صندوق
        assertEquals(2, compose.onAllNodesWithText("+۰ ریال").fetchSemanticsNodes().size)
        capture("reports-pnl-cash-dark")
    }

    @Test
    fun invalidAmountBadge() {
        val setup = ExpenseIncomeUiTestData.viewModel(items = AdvancedReportsTestData.transactionsWithInvalid)
        show(setup.viewModel)
        // B3 / تصمیم ۴: جمع‌ها بی‌تغییر، ⚠ کهربایی با «مبلغ نامعتبر»
        compose.onNodeWithText("۲۵,۸۲۵,۰۰۰ ریال").assertExists()
        assertTrue(compose.onAllNodesWithContentDescription(INVALID_AMOUNT_LABEL).fetchSemanticsNodes().isNotEmpty())
        capture("reports-pnl-invalid-dark")
    }
}
