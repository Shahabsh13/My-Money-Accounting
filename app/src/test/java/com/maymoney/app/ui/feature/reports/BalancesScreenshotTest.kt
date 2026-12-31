package com.maymoney.app.ui.feature.reports

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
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
 * رندر بند ۹-۵ روی JVM (Robolectric، ۳۹۳dp) با دادهٔ ساختگی مرجع بند ۹، هم‌نام مرجع‌های موبایل WebView در `docs/references/item9`:
 * `reports-balances-{dark,light}` (۱۰۵۴dp)، `reports-statement-empty-{dark,light}` (۸۷۳dp) و `reports-statement-{dark,light}`
 * («کل هزینه‌ها»، ۲۷۹۸dp)، با `@Config` روی متد؛ و نماهای بی‌مرجع `reports-balances-{drill,overlay,period}-dark`،
 * `reports-statement-{bank,picker,settings}-dark`. عکس‌ها و `*.bounds.txt` در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class BalancesScreenshotTest {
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

    private fun showBalances(vm: BalancesViewModel, events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by vm.state.collectAsState()
            BalancesScreen(
                state = state, onBack = { events += "back" }, onExport = { events += "export" }, onOpenPeriodSheet = { events += "sheet" },
                onPeriod = { events += "period:$it" }, onGroup = { events += "group:$it" }, onRow = { events += "row:$it" },
            )
        }
        compose.waitForIdle()
    }

    private fun showStatement(vm: StatementViewModel, events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by vm.state.collectAsState()
            StatementScreen(
                state = state, onBack = { events += "back" }, onExport = { events += "export" }, onOpenPicker = { events += "picker" },
                onGroup = { events += "group:$it" }, onPeriod = { events += "period:$it" }, onSort = { events += "sort" },
                onOpenSettings = { events += "settings" }, onDocument = { events += "document" },
            )
        }
        compose.waitForIdle()
    }

    private fun theme(dark: Boolean): String? = if (dark) null else "light"

    private fun suffix(dark: Boolean) = if (dark) "dark" else "light"

    private fun balances(dark: Boolean) {
        val setup = BalancesUiTestData.setup(theme(dark))
        val events = mutableListOf<String>()
        showBalances(setup.balances, events)
        compose.onNodeWithText("گزارش مانده ها").assertExists()
        compose.onNodeWithText("۵۸,۸۶۸,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("-۳,۰۸۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("کد ۱۲۰").assertDoesNotExist() // B197
        compose.onNodeWithText("تمام تراکنش‌ها").assertExists()
        assertEquals(9, compose.onAllNodesWithText("مبلغ").fetchSemanticsNodes().size)
        val bitmap = capture("reports-balances-${suffix(dark)}")
        assertPixel(bitmap, 5f, 300f, if (dark) 0xFF0B111A else 0xFFDFE8EE)
        if (dark) {
            compose.onNodeWithContentDescription("بازگشت به منوی گزارش‌ها").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithTag("balance-card-bank").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithContentDescription("بازه زمانی فعال").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(listOf("back", "group:bank", "sheet"), events)
        }
        assertEquals(0, setup.stored.writes)
        assertTrue(setup.advanced.keysRead.none { it == "hesabno:currency" })
    }

    @Test
    @Config(qualifiers = "w393dp-h1054dp-xxhdpi")
    fun balancesDark() = balances(true)

    @Test
    @Config(qualifiers = "w393dp-h1054dp-xxhdpi")
    fun balancesLight() = balances(false)

    @Test
    fun balancesDrillOverlayAndPeriod() {
        val setup = BalancesUiTestData.setup()
        setup.balances.openGroup("bank")
        showBalances(setup.balances)
        // B32: «ملت» و «بانک ملی» با لوگو (WebView «۰ حساب کل»).
        compose.onNodeWithText("۲ حساب کل").assertExists()
        compose.onNodeWithText("ملت").assertExists()
        capture("reports-balances-drill-dark")
        setup.balances.tapRow(setup.balances.state.value.drill!!.rows.first().id)
        compose.waitForIdle()
        compose.onNodeWithTag("balances-overlay").assertExists()
        compose.onNodeWithText("مانده نهایی این حساب:").assertExists()
        capture("reports-balances-overlay-dark")
        setup.balances.closeOverlay()
        setup.balances.backToGroups()
        setup.balances.openPeriodSheet()
        compose.waitForIdle()
        compose.onNodeWithTag("balances-period-sheet").assertExists()
        compose.onNodeWithText("انتخاب بازه گزارش").assertExists()
        capture("reports-balances-period-dark")
    }

    private fun statementEmpty(dark: Boolean) {
        val setup = BalancesUiTestData.setup(theme(dark))
        val events = mutableListOf<String>()
        showStatement(setup.statement, events)
        compose.onNodeWithText("گزارش صورتحساب").assertExists()
        compose.onNodeWithText("حساب یا گروهی انتخاب نشده است").assertExists()
        compose.onNodeWithText("ماه جاری (آذر)").assertExists()
        compose.onNodeWithText("کل صندوق‌ها و نقدینگی").assertExists()
        val bitmap = capture("reports-statement-empty-${suffix(dark)}")
        assertPixel(bitmap, 5f, 300f, if (dark) 0xFF0B111A else 0xFFDFE8EE)
        if (dark) {
            compose.onNodeWithText("کل هزینه‌ها").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("امروز").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(listOf("group:group:expense", "period:today"), events)
        }
        assertEquals(0, setup.stored.writes)
    }

    @Test fun statementEmptyDark() = statementEmpty(true)

    @Test fun statementEmptyLight() = statementEmpty(false)

    private fun statement(dark: Boolean) {
        val setup = BalancesUiTestData.setup(theme(dark))
        setup.statement.selectGroup("group:expense")
        showStatement(setup.statement)
        compose.onNodeWithText("کل هزینه‌ها").assertExists()
        compose.onNodeWithText("گردش تجمیعی کل").assertExists()
        // B34: «مانده کل فعلی» ۵۸،۸۶۸،۰۰۰ (WebView ۶۰،۱۸۸،۰۰۰)؛ B5/B35: ۱۵ ردیف (WebView ۲۴).
        compose.onNodeWithText("۵۸,۸۶۸,۰۰۰ ریال").assertExists()
        assertEquals(15, compose.onAllNodesWithTag("statement-row").fetchSemanticsNodes().size)
        compose.onNodeWithText("+ ۳۳,۴۵۷,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("انتقال از دوره قبل").assertExists()
        assertTrue(compose.onAllNodesWithText("هزینه کارمزد بانکی").fetchSemanticsNodes().size >= 4)
        val bitmap = capture("reports-statement-${suffix(dark)}")
        assertPixel(bitmap, 5f, 300f, if (dark) 0xFF0B111A else 0xFFDFE8EE)
        assertEquals(0, setup.stored.writes)
    }

    @Test
    @Config(qualifiers = "w393dp-h2798dp-xxhdpi")
    fun statementDark() = statement(true)

    @Test
    @Config(qualifiers = "w393dp-h2798dp-xxhdpi")
    fun statementLight() = statement(false)

    @Test
    @Config(qualifiers = "w393dp-h2798dp-xxhdpi")
    fun statementBankPickerAndSettings() {
        val setup = BalancesUiTestData.setup()
        setup.statement.selectGroup("group:bank")
        showStatement(setup.statement)
        compose.onNodeWithText("کل حساب‌های بانکی").assertExists()
        compose.onNodeWithText("۲۱۵,۲۶۸,۰۰۰ ریال").assertExists()
        assertEquals(24, compose.onAllNodesWithTag("statement-row").fetchSemanticsNodes().size)
        capture("reports-statement-bank-dark")
        setup.statement.openPicker()
        compose.waitForIdle()
        compose.onNodeWithTag("statement-picker").assertExists()
        // B158: برگهٔ `Mr` با عنوان 175 («گزارش صورتحساب») و ردیف «کل بانک‌ها» (زبانهٔ گروه انتخاب).
        compose.onNodeWithTag("statement-picker-group").assertExists()
        compose.onNodeWithText("کل بانک‌ها").assertExists()
        capture("reports-statement-picker-dark")
        setup.statement.closePicker()
        setup.statement.openSettings()
        compose.waitForIdle()
        compose.onNodeWithTag("statement-settings").assertExists()
        compose.onNodeWithText("تنظیمات پیشرفته صورتحساب").assertExists()
        capture("reports-statement-settings-dark")
    }
}
