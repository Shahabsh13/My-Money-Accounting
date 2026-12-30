package com.maymoney.app.ui.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.maymoney.app.domain.model.HomeBreakdownChip
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.reports.AccountStatementPage
import com.maymoney.app.ui.feature.reports.AccountStatementPageUi
import com.maymoney.app.ui.feature.reports.StatementChipUi
import com.maymoney.app.ui.feature.reports.StatementOpeningUi
import com.maymoney.app.ui.feature.reports.StatementRowUi
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * لمس‌های خانه (۲۰۲۶-۱۲-۳۰): «موجودی کل» ⇒ پنجرهٔ «موجودی نقد و بانک» (`T9`)، ردیف پنجره و ردیف ویجت «حساب‌های بانکی» ⇒
 * صورتحساب تمام‌صفحه (`A9`) با شناسهٔ همان سرفصل، و کنش‌های درون آن‌ها. عکس‌ها هم‌نام مرجع‌های WebView
 * `docs/references/phaseC/home-{balance-modal{,-cash,-banks-only},account-statement{,-collapsed}}-{dark,light}`
 * (`tools/reference-capture/screens/home-taps.cjs`، دادهٔ ساختگی `seeds/home-taps.cjs`؛ اعداد همان مرجع با «,» B154).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class HomeTapsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }

    private fun rows(cash: Boolean) = if (!cash) listOf(
        HomeLiquidityRowUi("1", false, "ملت", "کارت: ۵۶۷۸••••", false, "64,708,000 ریال", false, 0xFFFDECEF, null, ""),
        HomeLiquidityRowUi("2", false, "بانک ملی", "حساب: ۰۱۰۱۲۳۴۵۶۷", false, "500,000 ریال", false, 0xFFFEF9E7, null, ""),
    ) else listOf(HomeLiquidityRowUi("3", true, "صندوق", "صندوق نقدینگی", false, "3,750,000 ریال", false, 0, null, "💵"))

    private fun modal(tab: String, includeCash: Boolean) = HomeBalanceModalUi(
        tab = tab, includeCash = includeCash, dashboardText = if (includeCash) "68,958,000 ریال" else "65,208,000 ریال", dashboardNegative = false,
        bankCount = "۲", cashCount = "۱", totalText = if (tab == "bank") "65,208,000 ریال" else "3,750,000 ریال", totalNegative = false, rows = rows(tab == "cash"),
    )

    private fun row(pos: Int, date: String, amount: String, tone: String, running: String, icon: String, party: String, chips: List<StatementChipUi> = emptyList()) =
        StatementRowUi("$pos", pos, date, amount, tone, running, null, "bed", icon, null, party, null, chips, false, false)

    private fun page(theme: String?, expanded: Boolean) = AccountStatementPageUi(
        accountId = "1", themeRaw = theme, title = "بانک ملت", subtitle = "حساب بانکی", logo = null, logoBackground = 0xFFFDECEF, icon = "🏦",
        desc = true, expanded = expanded, inflowText = "25,000,000 ریال", outflowText = "10,292,000 ریال", finalText = "64,708,000 ریال",
        rows = listOf(
            row(7, "۱۴۰۵/۰۹/۱۶", "- 80,000 ریال", "rose", "64,708,000 ریال", "🛍️", "حمل و نقل"),
            row(5, "۱۴۰۵/۰۹/۱۴", "- 1,000,000 ریال", "rose", "64,788,000 ریال", "🛍️", "سند مرکب خرید"),
            row(3, "۱۴۰۵/۰۹/۱۰", "- 4,000,000 ریال", "rose", "65,788,000 ریال", "🍔", "خوراک", listOf(StatementChipUi("check", "چک ۷۷۲۰"))),
            row(2, "۱۴۰۵/۰۹/۰۸", "- 2,000,000 ریال", "rose", "69,788,000 ریال", "↔", "صندوق"),
            row(1, "۱۴۰۵/۰۹/۰۵", "- 12,000 ریال", "rose", "71,788,000 ریال", "🛍️", "هزینه کارمزد بانکی"),
            row(11, "۱۴۰۵/۰۹/۰۵", "- 3,200,000 ریال", "rose", "71,800,000 ریال", "🍔", "خوراک"),
            row(0, "۱۴۰۵/۰۹/۰۱", "+ 25,000,000 ریال", "emerald", "75,000,000 ریال", "💰", "حقوق"),
        ),
        opening = StatementOpeningUi("+ 50,000,000 ریال", "emerald", "50,000,000 ریال", null, "bed", onTop = false),
    )

    @androidx.compose.runtime.Composable
    private fun frame(content: @androidx.compose.runtime.Composable () -> Unit) {
        val density = compose.activity.resources.displayMetrics.density
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalDensity provides Density(density, fontScale = 1f),
            LocalWebTextMetrics provides true,
            LocalWebTabularDigits provides true,
        ) { Box(Modifier.fillMaxSize().background(Color(0xFF0B111A))) { content() } }
    }

    @Test
    fun balanceModalScreensAndTaps() {
        var ui by mutableStateOf(modal("bank", true))
        var light by mutableStateOf(false)
        val tabs = mutableListOf<String>()
        val opened = mutableListOf<String>()
        var toggles = 0
        var closes = 0
        compose.setContent {
            frame { HomeBalanceModal(ui, light, onClose = { closes++ }, onTab = { tabs += it }, onToggleIncludeCash = { toggles++ }, onRow = { opened += it }) }
        }
        for (theme in listOf("dark", "light")) {
            light = theme == "light"
            ui = modal("bank", true); capture("home-balance-modal-$theme")
            ui = modal("cash", true); capture("home-balance-modal-cash-$theme")
            ui = modal("bank", false); capture("home-balance-modal-banks-only-$theme")
        }
        ui = modal("bank", true)
        compose.waitForIdle()
        // کارت ۳۶۳ × ۶۴۶ وسط صفحه (مرجع: ۱۵، ۱۱۳٫۵).
        val density = compose.activity.resources.displayMetrics.density
        val card = compose.onNodeWithTag("home-balance-modal").fetchSemanticsNode().boundsInRoot
        assertEquals(646f * density, card.height, 2f * density)
        assertEquals(363f * density, card.width, 2f * density)
        compose.onNodeWithTag("home-include-cash-toggle").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("صندوق‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithTag("home-liquidity-row")[1].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasContentDescription("بستن پنجره")).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(1, toggles)
        assertEquals(listOf("cash"), tabs)
        assertEquals(listOf("2"), opened)
        assertEquals(1, closes)
    }

    @Test
    fun accountStatementScreensAndTaps() {
        var ui by mutableStateOf(page(null, true))
        var sorts = 0
        var summaries = 0
        var closes = 0
        val rowsTapped = mutableListOf<Int>()
        compose.setContent {
            frame { AccountStatementPage(ui, onClose = { closes++ }, onSort = { sorts++ }, onSummary = { summaries++ }, onRow = { rowsTapped += it }) }
        }
        for (theme in listOf("dark", "light")) {
            val raw = if (theme == "light") "light" else null
            ui = page(raw, true); capture("home-account-statement-$theme")
            ui = page(raw, false); capture("home-account-statement-collapsed-$theme")
        }
        ui = page(null, true)
        compose.waitForIdle()
        compose.onNode(hasContentDescription("مرتب‌سازی: جدید به قدیم")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasContentDescription("بستن این سطر")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithTag("statement-row")[2].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasContentDescription("بستن")).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(1, sorts)
        assertEquals(1, summaries)
        assertEquals(listOf(3), rowsTapped)
        assertEquals(1, closes)
        // «قدیم به جدید»: ابتدای دوره بالای ردیف‌ها.
        ui = page(null, true).copy(desc = false, rows = page(null, true).rows.reversed())
        compose.waitForIdle()
        val opening = compose.onNode(hasContentDescription("مانده اولیه و افتتاحیه حساب")).fetchSemanticsNode().boundsInRoot
        val first = compose.onAllNodesWithTag("statement-row")[0].fetchSemanticsNode().boundsInRoot
        assertTrue(opening.top < first.top)
    }

    @Test
    fun homeHeroBalanceAndBankWidgetRowOpenTheirTargets() {
        val settings = HomeSettings(numberFormatRaw = "standard")
        val cards = HomeFormatter.cards(
            com.maymoney.app.domain.model.HomeCards(com.maymoney.app.domain.model.ChequeCounts(0, 0, 0), com.maymoney.app.domain.model.SmsCounts(0, 0, 0), 0, 0, 0),
            com.maymoney.app.domain.model.ReceivablesPayables(0, 0), settings, hidden = false,
        )
        val state = HomeUiState(
            hero = HomeHeroUi("درآمد این ماه", "هزینه این ماه", "28,000,000", "9,942,000", "68,958,000", "بانک و صندوق", "ریال"),
            cards = cards,
            widgets = listOf(HomeWidget.BanksCard),
            banks = listOf(BankRowUi("ملت", "64,708,000 ریال", false, 0xFFFDECEF, null, accountId = "1"), BankRowUi("بانک ملی", "500,000 ریال", false, 0xFFFEF9E7, null, accountId = "2")),
        )
        var balance = 0
        val statements = mutableListOf<String>()
        val actions = mutableListOf<HomeAction>()
        compose.setContent {
            HomeScreen(state, onToggleHidden = {}, onAction = { actions += it }, taps = HomeTaps(openBalance = { balance++ }, openStatement = { statements += it }))
        }
        compose.onNodeWithText("موجودی کل", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("بانک ملی").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(1, balance)
        assertEquals(listOf("2"), statements)
        // نه کنش قدیمی «HeroBalance» به میزبان می‌رسد و نه «BankStatement» بی شناسه.
        assertTrue(actions.none { it == HomeAction.HeroBalance || it == HomeAction.BankStatement })
    }

    private fun bRow(pos: Int, title: String, amount: String, picture: String?, account: String?, date: String, chips: List<HomeBreakdownChip> = emptyList(), compound: Boolean = false, logo: ByteArray? = null) =
        HomeBreakdownRowUi(pos, title, amount, picture, compound, account, logo, date, "", chips, chips.isNotEmpty())

    private fun breakdown(expense: Boolean, light: Boolean, today: Boolean = false) = HomeBreakdownUi(
        expense = expense, today = today, light = light, todayLabel = "۱۶ آذر", monthName = "آذر", expenseCount = if (today) "۲" else "۶",
        incomeCount = if (today) "۱" else "۲",
        totalText = if (expense) (if (today) "330,000 ریال" else "9,942,000 ریال") else (if (today) "3,000,000 ریال" else "28,000,000 ریال"),
        countText = if (expense) (if (today) "۲ تراکنش" else "۶ تراکنش") else (if (today) "۱ تراکنش" else "۲ تراکنش"),
        rows = (if (expense) listOf(
            bRow(6, "ناهار", "- 250,000 ریال", "🍔", "صندوق", "۱۴۰۵/۰۹/۱۶"),
            bRow(7, "تاکسی", "- 80,000 ریال", null, "ملت", "۱۴۰۵/۰۹/۱۶"),
            bRow(5, "سند مرکب", "- 1,500,000 ریال", "🔀", "ملت، صندوق", "۱۴۰۵/۰۹/۱۴", listOf(HomeBreakdownChip("compound", "سند مرکب")), compound = true),
            bRow(4, "چک در جریان", "- 900,000 ریال", "🍔", "اسناد پرداختنی", "۱۴۰۵/۰۹/۱۱", listOf(HomeBreakdownChip("check", "چک: ۷۷۲۱"))),
            bRow(3, "چک اجاره", "- 4,000,000 ریال", "🍔", "ملت", "۱۴۰۵/۰۹/۱۰", listOf(HomeBreakdownChip("check", "چک: ۷۷۲۰"))),
            bRow(1, "خرید ماهانه", "- 3,212,000 ریال", "🍔", "ملت", "۱۴۰۵/۰۹/۰۵"),
        ) else listOf(
            // «بانک ملی» نشان بانک 069 دارد (سطر حساب ۱۸ ⇒ ردیف ۷۴٫۸ مرجع)؛ بایت‌های ساختگی تصویر نمی‌سازند ولی کادر ۱۸ کشیده می‌شود.
            bRow(8, "پاداش", "+ 3,000,000 ریال", "💰", "بانک ملی", "۱۴۰۵/۰۹/۱۶", logo = byteArrayOf(0)),
            bRow(0, "حقوق آذر", "+ 25,000,000 ریال", "💰", "ملت", "۱۴۰۵/۰۹/۰۱"),
        )).let { rows -> if (today) rows.filter { it.date == "۱۴۰۵/۰۹/۱۶" }.map { it.copy(date = "") } else rows },
        netText = if (today) "2,670,000 ریال" else "18,058,000 ریال", netNegative = false,
    )

    @Test
    fun breakdownModalScreensAndTaps() {
        var ui by mutableStateOf(breakdown(expense = true, light = false))
        val tabs = mutableListOf<Boolean>()
        val periods = mutableListOf<Boolean>()
        val rowsTapped = mutableListOf<Int>()
        var closes = 0
        compose.setContent {
            frame { HomeBreakdownModal(ui, onClose = { closes++ }, onTab = { tabs += it }, onPeriod = { periods += it }, onRow = { rowsTapped += it }) }
        }
        for (theme in listOf("dark", "light")) {
            val light = theme == "light"
            ui = breakdown(true, light); capture("home-breakdown-expense-$theme")
            ui = breakdown(false, light); capture("home-breakdown-income-$theme")
            ui = breakdown(true, light, today = true); capture("home-breakdown-expense-today-$theme")
            ui = breakdown(true, light).copy(rows = emptyList(), expenseCount = "۰", totalText = "0 ریال", countText = "۰ تراکنش"); capture("home-breakdown-empty-$theme")
        }
        ui = breakdown(true, false)
        compose.waitForIdle()
        val density = compose.activity.resources.displayMetrics.density
        val card = compose.onNodeWithTag("home-breakdown-modal").fetchSemanticsNode().boundsInRoot
        assertEquals(646f * density, card.height, 2f * density)
        assertEquals(363f * density, card.width, 2f * density)
        // ردیف نخست مرجع: y = ۳۰۰٫۴ − ۱۱۳٫۵ از بالای کارت، ارتفاع ۷۰٫۸ (کاشی ۳۰)؛ دومی (نقطه) ۵۵٫۸.
        val rowNodes = compose.onAllNodesWithTag("home-breakdown-row")
        val first = rowNodes[0].fetchSemanticsNode().boundsInRoot
        val second = rowNodes[1].fetchSemanticsNode().boundsInRoot
        assertEquals((300.4f - 113.5f) * density, first.top - card.top, 1.5f * density)
        assertEquals(70.8f * density, first.height, 1.5f * density)
        assertEquals(55.8f * density, second.height, 1.5f * density)
        compose.onNodeWithText("درآمدها").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("امروز (۱۶ آذر)").performSemanticsAction(SemanticsActions.OnClick)
        rowNodes[2].performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasContentDescription("بستن")).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(listOf(false), tabs)
        assertEquals(listOf(true), periods)
        assertEquals(listOf(5), rowsTapped)
        assertEquals(1, closes)
    }

    @Test
    fun homeHeroIncomeAndExpenseOpenTheBreakdown() {
        val state = HomeUiState(hero = HomeHeroUi("درآمد این ماه", "هزینه این ماه", "28,000,000", "9,942,000", "68,958,000", "بانک و صندوق", "ریال"))
        val opened = mutableListOf<Boolean>()
        val actions = mutableListOf<HomeAction>()
        compose.setContent { HomeScreen(state, onToggleHidden = {}, onAction = { actions += it }, taps = HomeTaps(openBreakdown = { opened += it })) }
        compose.onNodeWithText("درآمد این ماه", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("هزینه این ماه", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(listOf(false, true), opened)
        assertTrue(actions.none { it == HomeAction.HeroIncome || it == HomeAction.HeroExpense })
    }
}
