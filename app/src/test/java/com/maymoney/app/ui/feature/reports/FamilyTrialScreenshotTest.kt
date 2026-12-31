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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.performSemanticsAction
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
 * رندر بند ۹-۶ روی JVM (Robolectric، ۳۹۳×۸۷۳dp مثل مرجع‌ها، `@Config` روی هر متد) با دادهٔ ساختگی مرجع بند ۹، هم‌نام مرجع‌های موبایل
 * WebView در `docs/references/item9`: `reports-{projects,family}{,-detail}-{dark,light}` و
 * `reports-trial{,-4col,-group,-period}-{dark,light}`؛ و نمای بی‌مرجع `reports-trial-statement-dark` («ریز صورتحساب ملت»). عکس‌ها و
 * `*.bounds.txt` در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class FamilyTrialScreenshotTest {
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

    private fun theme(dark: Boolean): String? = if (dark) null else "light"

    private fun suffix(dark: Boolean) = if (dark) "dark" else "light"

    private fun showFamily(vm: FamilyProjectViewModel, events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by vm.state.collectAsState()
            FamilyProjectScreen(state = state, onClose = { events += "close" }, onTab = { events += "tab:$it"; vm.selectTab(it) }, onSelect = { events += "select:$it"; vm.select(it) })
        }
        compose.waitForIdle()
    }

    private fun showTrial(vm: TrialBalanceViewModel, events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by vm.state.collectAsState()
            TrialBalanceScreen(
                state = state,
                actions = TrialBalanceActions(
                    onBack = { events += "back" }, onColumns = vm::setFourColumns, onExport = { events += "export" }, onOpenPeriodSheet = { events += "sheet" },
                    onPeriod = vm::selectPeriod, onGroup = { events += "group:$it" }, onCloseGroup = vm::closeGroup, onToggleRow = vm::toggleRow,
                    onStatement = { events += "statement:$it" },
                ),
            )
        }
        compose.waitForIdle()
    }

    // ── اعضای خانواده و پروژه‌ها ──

    private fun family(dark: Boolean, tab: String, select: String?) {
        val setup = FamilyTrialUiTestData.setup(theme(dark))
        val events = mutableListOf<String>()
        if (tab == "family") setup.family.selectTab("family")
        if (select != null) setup.family.select(select)
        showFamily(setup.family, events)
        val name = (if (tab == "family") "reports-family" else "reports-projects") + (if (select != null) "-detail" else "") + "-" + suffix(dark)
        compose.onNodeWithText(if (tab == "family") "گزارش اعضای خانواده" else "گزارش پروژه‌ها").assertExists()
        val bitmap = capture(name)
        assertPixel(bitmap, 5f, 120f, if (dark) 0xFF20262D else 0xFFDFE8EE)
        if (select != null) assertEquals(1, compose.onAllNodesWithTag("family-detail").fetchSemanticsNodes().size)
        if (dark && select == null) {
            compose.onNodeWithContentDescription("بستن").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(listOf("close"), events)
        }
        assertEquals(0, setup.stored.writes)
        assertTrue(setup.advanced.keysRead.none { it == "hesabno:currency" })
    }

    @Test fun projectsDark() = family(true, "project", null)

    @Test fun projectsLight() = family(false, "project", null)

    @Test fun familyDark() = family(true, "family", null)

    @Test fun familyLight() = family(false, "family", null)

    @Test fun projectsDetailDark() = family(true, "project", "بازسازی")

    @Test fun projectsDetailLight() = family(false, "project", "بازسازی")

    @Test fun familyDetailDark() = family(true, "family", "سارا")

    @Test fun familyDetailLight() = family(false, "family", "سارا")

    // ── ترازنامه آزمایشی ──

    private fun trial(dark: Boolean, view: String) {
        val setup = FamilyTrialUiTestData.setup(theme(dark))
        val vm = setup.trial
        val events = mutableListOf<String>()
        when (view) {
            "4col" -> vm.setFourColumns(true)
            "group" -> {
                vm.openGroup(vm.state.value.rows.first { it.name == "هزینه‌ها" }.id)
                vm.toggleRow(vm.state.value.group!!.lines.first { it.name == "خوراک" }.id)
            }
            "period" -> vm.openPeriodSheet()
        }
        showTrial(vm, events)
        compose.onNodeWithText("ترازنامه آزمایشی").assertExists()
        val bitmap = capture("reports-trial" + (if (view == "main") "" else "-$view") + "-" + suffix(dark))
        if (view == "main") {
            assertPixel(bitmap, 5f, 300f, if (dark) 0xFF0B111A else 0xFFDFE8EE)
            compose.onNodeWithText("اختلاف تراز: ۱۳۷,۰۱۴,۰۰۰ ریال").assertExists()
            if (dark) {
                compose.onNodeWithTag("trial-group-group:expense").performSemanticsAction(SemanticsActions.OnClick)
                compose.onNodeWithContentDescription("انتخاب بازه زمانی گزارش").performSemanticsAction(SemanticsActions.OnClick)
                compose.onNodeWithContentDescription("بازگشت").performSemanticsAction(SemanticsActions.OnClick)
                assertEquals(listOf("group:group:expense", "sheet", "back"), events)
            }
        }
        if (view == "group") compose.onNodeWithText("پایان زیرحساب‌های خوراک").assertExists()
        if (view == "period") compose.onNodeWithText("فیلتر بازه زمانی").assertExists()
        assertEquals(0, setup.stored.writes)
        assertTrue(setup.advanced.keysRead.none { it == "hesabno:currency" })
    }

    /**
     * B193 (N16، UI-M4): ترازنامهٔ آزمایشی صفحهٔ تمام‌صفحه است و نوار زبانه‌ها (خانه/تراکنش‌ها/گزارش‌ها/بیشتر) را نشان نمی‌دهد؛ پایین صفحه
     * همان زمینهٔ صفحه است (نوار پایین سیستم هم همین رنگ را می‌گیرد، D1).
     */
    @Test
    fun trialBalanceHidesTheTabBar() {
        val setup = FamilyTrialUiTestData.setup()
        showTrial(setup.trial)
        compose.onNodeWithText("ترازنامه آزمایشی").assertExists()
        listOf("خانه", "تراکنش‌ها", "بیشتر").forEach { label ->
            assertEquals("tab \"$label\" must be hidden", 0, compose.onAllNodesWithText(label, useUnmergedTree = true).fetchSemanticsNodes().size)
        }
        val bitmap = capture("reports-trial-no-tabbar-dark")
        // جای نوار ۶۴dp پیشین پایین صفحه (وسط افقی) اکنون زمینهٔ صفحه است.
        val bottom = compose.activity.window.decorView.rootView.height / density
        assertPixel(bitmap, 196f, bottom - 20f, 0xFF0B111A)
        assertEquals(0xFF0B111A.toInt(), TrialBalanceScreenColors.page(null).toArgb())
        assertEquals(0xFFDFE8EE.toInt(), TrialBalanceScreenColors.page("light").toArgb())
    }

    @Test fun trialDark() = trial(true, "main")

    @Test fun trialLight() = trial(false, "main")

    @Test fun trial4colDark() = trial(true, "4col")

    @Test fun trial4colLight() = trial(false, "4col")

    @Test fun trialGroupDark() = trial(true, "group")

    @Test fun trialGroupLight() = trial(false, "group")

    @Test fun trialPeriodDark() = trial(true, "period")

    @Test fun trialPeriodLight() = trial(false, "period")

    @Test
    fun trialStatementDark() {
        val setup = FamilyTrialUiTestData.setup()
        val vm = setup.trial
        vm.openStatement(com.maymoney.app.reports.AdvancedReportsTestData.accounts.first { it.name == "ملت" }.id!!.text)
        showTrial(vm)
        compose.onNodeWithText("ریز صورتحساب ملت").assertExists()
        compose.onNodeWithText("(عطف به سند #۱۴)").assertExists()
        capture("reports-trial-statement-dark")
    }

    /** قاعدهٔ ثابت مالک (تصمیم ۷): سند ۱۰۹ (`amount: "abc"`، صندوق ← خوراک) — ⚠ کهربایی پیش از ماندهٔ «هزینه‌ها»، «صندوق‌ها» و «خوراک»، با «مبلغ نامعتبر». */
    @Test
    fun trialInvalidAmountBadge() {
        val setup = FamilyTrialUiTestData.setup(transactions = com.maymoney.app.reports.AdvancedReportsTestData.transactionsWithInvalid)
        val vm = setup.trial
        val expense = vm.state.value.rows.first { it.name == "هزینه‌ها" }
        assertTrue(expense.cells.single { it.invalid }.strong)
        showTrial(vm)
        // «هزینه‌ها» و «صندوق‌ها» (سند ۱۰۹ از صندوق به خوراک)
        assertEquals(2, compose.onAllNodesWithContentDescription(INVALID_AMOUNT_LABEL).fetchSemanticsNodes().size)
        vm.openGroup(expense.id)
        vm.toggleRow(vm.state.value.group!!.lines.first { it.name == "خوراک" }.id)
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithContentDescription(INVALID_AMOUNT_LABEL).fetchSemanticsNodes().size >= 3)
        capture("reports-trial-invalid-dark")
        assertEquals(0, setup.stored.writes)
    }
}
