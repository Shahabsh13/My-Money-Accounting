package com.maymoney.app.ui.feature.reports

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.FinancialSummaryPeriodKind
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
 * رندر بند ۹-۳ «خلاصه گزارش مالی» روی JVM (Robolectric، ۳۹۳dp) با دادهٔ ساختگی مرجع بند ۹، هم‌نام مرجع‌های موبایل WebView در
 * `docs/references/item9`: `reports-summary-empty-{dark,light}`، `reports-summary-picker-{dark,light}` (۸۷۳dp) و
 * `reports-summary-{dark,light}` (صفحهٔ کامل ۱۶۰۷dp، `@Config` روی متد) + نماهای بی‌مرجع `reports-summary-{invalid,bank,income,
 * period,horizontal}-dark` برای اصلاح‌ها و حالت‌های دیگر. وضعیت هر نما با همان لمس‌های اسکریپت مرجع از [FinancialSummaryViewModel]
 * ساخته می‌شود؛ عکس‌ها و `*.bounds.txt` در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class FinancialSummaryScreenshotTest {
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

    private fun show(vm: FinancialSummaryViewModel, events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by vm.state.collectAsState()
            FinancialSummaryScreen(
                state = state,
                onBack = { events += "back" },
                onReset = { events += "reset" },
                onOpenPicker = { events += "picker" },
                onOpenPeriod = { events += "period" },
                onClosePeriod = { events += "closePeriod" },
                onPeriod = { events += "period:$it" },
                onOpenRange = { events += "range" },
                onToggleStatement = { events += "more" },
                onDocument = { events += "document:$it" },
                onBackToTop = { events += "backToTop" },
                onDrill = { events += "drill:$it" },
                onHorizontal = { events += "horizontal:$it" },
                onPickerClose = { events += "pickerClose" },
                onPickerTab = { events += "tab:$it" },
                onPickerSearch = { events += "search:$it" },
                onPickerTop = { events += "top" },
                onPickerToggle = { events += "toggle:$it" },
                onPickerSelect = { key, parent -> events += "select:$key:$parent" },
                onPickerConfirm = { events += "confirm" },
            )
        }
        compose.waitForIdle()
    }

    private fun theme(dark: Boolean): String? = if (dark) null else "light"

    private fun empty(dark: Boolean) {
        val setup = FinancialSummaryUiTestData.viewModel(theme(dark))
        val events = mutableListOf<String>()
        show(setup.viewModel, events)
        compose.onNodeWithText("خلاصه گزارشات").assertExists()
        compose.onNodeWithText("حسابی برای گزارش انتخاب نشده است").assertExists()
        compose.onNodeWithText("آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("۳۰ روز").assertExists()
        assertEquals(0, compose.onAllNodesWithText("تغییر حساب").fetchSemanticsNodes().size)
        val bitmap = capture("reports-summary-empty-${if (dark) "dark" else "light"}")
        assertPixel(bitmap, 5f, 5f, if (dark) 0xFF0B111A else 0xFFDFE8EE)
        assertPixel(bitmap, 20f, 600f, if (dark) 0xFF181B20 else 0xFFEEF3F6)
        assertPixel(bitmap, 35f, 245f, if (dark) 0xFF20242B else 0xFFFFFFFF) // UI-M5: کارت نرم روشن سفید (قبلاً #E6EDF1)
        if (dark) {
            compose.onNodeWithContentDescription("بازگشت").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("انتخاب حساب از ساختار کدینگ").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("بازه زمانی").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(listOf("back", "picker", "period"), events)
        }
        assertEquals(0, setup.stored.writes)
    }

    @Test fun emptyDark() = empty(true)

    @Test fun emptyLight() = empty(false)

    private fun picker(dark: Boolean) {
        val setup = FinancialSummaryUiTestData.viewModel(theme(dark))
        setup.viewModel.openPicker()
        val events = mutableListOf<String>()
        show(setup.viewModel, events)
        compose.onNodeWithText("از سرگروه کل تا گروه‌های اصلی و حساب‌های تفصیلی").assertExists()
        compose.onNodeWithText("گزارش تجمیعی کل هزینه‌ها").assertExists()
        compose.onNodeWithText("سرفصل‌های معین و حساب‌های تفصیلی هزینه‌ها:").assertExists()
        compose.onNodeWithText("تفصیلی ۱").assertExists()
        compose.onNodeWithText("هیچ حسابی انتخاب نشده").assertExists()
        compose.onNodeWithText("جستجو").assertExists()
        val bitmap = capture("reports-summary-picker-${if (dark) "dark" else "light"}")
        // برگهٔ تمام‌صفحه روی نوار پایین: زمینهٔ پایین برگه
        assertPixel(bitmap, 100f, 815f, if (dark) 0xFF101214 else 0xFFF1F5F9)
        if (dark) {
            compose.onNodeWithText("درآمدها").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("گزارش تجمیعی کل هزینه‌ها").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("خوراک").performSemanticsAction(SemanticsActions.OnClick)
            // «تأیید» بی انتخاب کاری نمی‌کند (WebView `disabled`)
            compose.onNodeWithText("تأیید و اعمال در گزارش").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("انصراف").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithContentDescription("بستن").performSemanticsAction(SemanticsActions.OnClick)
            val food = setup.viewModel.state.value.picker!!.rows.first { it.name == "خوراک" }.key
            assertEquals(listOf("tab:income", "top", "toggle:$food", "pickerClose", "pickerClose"), events)
        }
    }

    @Test fun pickerDark() = picker(true)

    @Test fun pickerLight() = picker(false)

    private fun full(dark: Boolean) {
        val setup = FinancialSummaryUiTestData.viewModel(theme(dark))
        FinancialSummaryUiTestData.selectExpenses(setup.viewModel)
        val events = mutableListOf<String>()
        show(setup.viewModel, events)
        compose.onNodeWithText("مانده حساب").assertExists()
        // تصمیم ۶: جمع با کارمزد (۲۵٬۸۲۵٬۰۰۰): «مانده حساب»، «مقایسه کلی» و «این ماه» در مقایسه
        assertEquals(3, compose.onAllNodesWithText("۲۵,۸۲۵,۰۰۰ ریال").fetchSemanticsNodes().size)
        compose.onNodeWithText("۲۱ قلم سند ثبت‌شده").assertExists()
        compose.onNodeWithText("سند 29 - خوراک").assertExists()
        compose.onNodeWithText("مشاهده بیشتر اسناد ↓").assertExists()
        compose.onNodeWithText("به‌دلیل تعدیلات اصلاحی، نمودار دایره‌ای نمایش داده نمی‌شود؛ فهرست مبالغ خالص را ببینید.").assertExists()
        compose.onNodeWithText("مقایسه با ماه قبل").assertExists()
        compose.onNodeWithText("↑ +۹,۵۷۳,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("۸۶۰,۸۳۳ ریال").assertExists()
        // B22: برچسب‌های محور ستونی از بالا به پایین
        val axis = (0..4).map { compose.onNodeWithTag("summary-axis-$it").fetchSemanticsNode().positionInRoot.y }
        assertEquals(axis.sorted(), axis)
        assertTrue("axis spans the bars area", axis.last() - axis.first() > 150f * density)
        val bitmap = capture("reports-summary-${if (dark) "dark" else "light"}")
        assertPixel(bitmap, 5f, 5f, if (dark) 0xFF0B111A else 0xFFDFE8EE)
        assertPixel(bitmap, 35f, 240f, if (dark) 0xFF20242B else 0xFFFFFFFF) // UI-M5: کارت نرم روشن سفید (قبلاً #E6EDF1)
        // ستون «اجاره خانه» نارنجی (#f97316) و ۱۸۰dp
        if (dark) {
            compose.onNodeWithText("تغییر حساب").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("مشاهده بیشتر اسناد ↓").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("افقی").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("اجاره خانه").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("سند 29 - خوراک").performSemanticsAction(SemanticsActions.OnClick)
            val position = setup.viewModel.state.value.rows.first().position
            assertEquals(listOf("reset", "more", "horizontal:true", "drill:اجاره خانه", "document:$position"), events)
        }
        assertEquals(0, setup.stored.writes)
    }

    @Test
    @Config(qualifiers = "w393dp-h1607dp-xxhdpi")
    fun fullDark() = full(true)

    @Test
    @Config(qualifiers = "w393dp-h1607dp-xxhdpi")
    fun fullLight() = full(false)

    @Test
    fun invalidAmountBadge() {
        val setup = FinancialSummaryUiTestData.viewModel(items = AdvancedReportsTestData.transactionsWithInvalid)
        FinancialSummaryUiTestData.selectExpenses(setup.viewModel)
        setup.viewModel.toggleStatement()
        show(setup.viewModel)
        compose.onNodeWithContentDescription(INVALID_AMOUNT_LABEL).assertExists()
        compose.onNodeWithText("مبلغ خراب - خوراک").assertExists()
        compose.onNodeWithText("بستن ریز اسناد ↑").assertExists()
        capture("reports-summary-invalid-dark")
    }

    @Test
    @Config(qualifiers = "w393dp-h1607dp-xxhdpi")
    fun bankMovement() {
        // تصمیم مالک ۲۰۲۶-۱۲-۱۷ (B21): گردش علامت‌دار «ملت» (WebView ۱۰۴٬۸۰۴٬۰۰۰ جمع ناخالص)
        val bank = FinancialSummaryUiTestData.viewModel()
        bank.viewModel.openPicker()
        bank.viewModel.pickerTab("bank")
        bank.viewModel.pickerSelect(bank.viewModel.state.value.picker!!.rows.first { it.name == "ملت" }.key, parent = false)
        bank.viewModel.pickerConfirm()
        show(bank.viewModel)
        assertEquals(3, compose.onAllNodesWithText("۲۲,۳۷۵,۰۰۰ ریال").fetchSemanticsNodes().size)
        capture("reports-summary-bank-dark")
    }

    @Test
    @Config(qualifiers = "w393dp-h1607dp-xxhdpi")
    fun incomeDonut() {
        // دونات رسم‌شده: «کل درآمدها» (همهٔ سهم‌ها مثبت)
        val income = FinancialSummaryUiTestData.viewModel()
        income.viewModel.openPicker()
        income.viewModel.pickerTab("income")
        income.viewModel.pickerTop()
        income.viewModel.pickerConfirm()
        show(income.viewModel)
        compose.onNodeWithTag("financial-summary-donut").assertExists()
        compose.onNodeWithText("مجموع").assertExists()
        compose.onNodeWithText("متوسط درآمد روزانه").assertExists()
        capture("reports-summary-income-dark")
    }

    @Test
    fun periodSheet() {
        val setup = FinancialSummaryUiTestData.viewModel()
        FinancialSummaryUiTestData.selectExpenses(setup.viewModel)
        setup.viewModel.openPeriodSheet()
        val events = mutableListOf<String>()
        show(setup.viewModel, events)
        compose.onNodeWithText("انتخاب بازه زمانی گزارش").assertExists()
        capture("reports-summary-period-dark")
        compose.onNodeWithText("امسال").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("period:${FinancialSummaryPeriodKind.THIS_YEAR}"), events)
    }

    @Test
    @Config(qualifiers = "w393dp-h1607dp-xxhdpi")
    fun horizontalBars() {
        val setup = FinancialSummaryUiTestData.viewModel()
        FinancialSummaryUiTestData.selectExpenses(setup.viewModel)
        setup.viewModel.selectHorizontal(true)
        show(setup.viewModel)
        assertEquals(8, compose.onAllNodesWithText("← تفصیلی").fetchSemanticsNodes().size)
        capture("reports-summary-horizontal-dark")
    }
}
