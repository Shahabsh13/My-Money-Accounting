package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ChequeCounts
import com.maymoney.app.domain.model.HomeCards
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.model.ReceivablesPayables
import com.maymoney.app.domain.model.SmsCounts
import com.maymoney.app.domain.model.CategoryBarItem
import com.maymoney.app.domain.model.CategoryDonut
import com.maymoney.app.domain.model.HomeBank
import com.maymoney.app.domain.model.RecentIcon
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.RecentTransaction
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.DonutSide
import com.maymoney.app.domain.model.DonutSlice
import com.maymoney.app.domain.model.CategoryBars
import com.maymoney.app.domain.model.CategoryBarsSide
import com.maymoney.app.domain.model.CategoryPeriod
import com.maymoney.app.domain.model.CoreCategoryItem
import com.maymoney.app.domain.model.TodayTransaction
import com.maymoney.app.domain.model.TodayTransactions
import com.maymoney.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** متن‌های خانه باید دقیقاً همان خروجی WebView باشند (مقادیر از اجرای واقعی صفحه در Chromium). */
class HomeFormatterTest {
    private fun profile(first: String?, full: String?) = UserProfile(
        fullName = full, firstName = first, lastName = null, mobile = null, email = null, accountType = null,
        businessName = null, nationalId = null, businessPhone = null, jobTitle = null, avatarColor = null,
        avatarEmoji = null, joinDate = null, userCode = null, plan = null, bio = null, syncStatus = null,
        lastBackupDate = null, extraJson = null,
    )

    @Test
    fun greetingNameFollowsTheDashboardRule() {
        assertEquals("کاربر", HomeFormatter.greetingName(null))
        assertEquals("شهاب", HomeFormatter.greetingName(profile(" شهاب ", "x y")))
        assertEquals("علی", HomeFormatter.greetingName(profile("  ", " علی رضایی")))
        assertEquals("کاربر", HomeFormatter.greetingName(profile(null, "")))
    }

    @Test
    fun dateLabelMatchesTheWebView() {
        // WebView در ۱۵ آذر ۱۴۰۵ (یکشنبه ۶ دسامبر ۲۰۲۶) «یکشنبه ۱۵ آذر ۱۴۰۵» نشان داد.
        assertEquals("یکشنبه ۱۵ آذر ۱۴۰۵", HomeFormatter.dateLabel(JalaliDate(1405, 9, 15)))
        assertEquals("شنبه ۱ فروردین ۱۴۰۵", HomeFormatter.dateLabel(JalaliDate(1405, 1, 1)))
    }

    @Test
    fun heroIsAlwaysRialWithoutTheTomanMultiplier() {
        val summary = HomeSummary(25_000_000, 2_050_000, 0, 1_200_000, 700, 300)
        val rial = HomeFormatter.hero(summary, HomeSettings(), hidden = false)
        assertEquals("۲۵،۰۰۰،۰۰۰", rial.incomeText)
        assertEquals("۲،۰۵۰،۰۰۰", rial.expenseText)
        assertEquals("۱،۰۰۰", rial.balanceText)
        assertEquals("ریال", rial.currencyLabel)
        assertEquals("(بانک و صندوق)", rial.balanceKind)
        assertEquals("درآمد این ماه", rial.incomeLabel)

        // رفتار WebView (`me`) به‌عنوان سند: در حالت تومان ×۱۰ و برچسب «تومان».
        assertEquals(250_000_000.0, HomeFormatter.webViewDisplayValue(25_000_000, "toman"), 0.0)
        assertEquals(25_000_000.0, HomeFormatter.webViewDisplayValue(25_000_000, "rial"), 0.0)
        // Native (تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۱): همان مقدار ذخیره‌شده با «ریال»؛ تنظیم ارز دیگر خوانده نمی‌شود.
        val standard = HomeFormatter.hero(summary, HomeSettings(numberFormatRaw = "standard"), hidden = false)
        assertEquals("25,000,000", standard.incomeText.replace(Regex("[۰-۹]")) { (it.value[0] - '۰').toString() })
        assertEquals("ریال", standard.currencyLabel)
        assertEquals(25_000_000.0, HomeFormatter.displayValue(25_000_000), 0.0)
    }

    @Test
    fun todayPeriodBanksOnlyAndHiddenMode() {
        val summary = HomeSummary(10, 20, 3, 4, 700, 300)
        val ui = HomeFormatter.hero(summary, HomeSettings(includeCashRaw = "false", dashboardPeriodRaw = "today"), hidden = true)
        assertEquals("درآمد امروز", ui.incomeLabel)
        assertEquals("هزینه امروز", ui.expenseLabel)
        assertEquals(HomeFormatter.HIDDEN_SHORT, ui.incomeText)
        assertEquals(HomeFormatter.HIDDEN_BALANCE, ui.balanceText)
        assertEquals("(فقط بانک‌ها)", ui.balanceKind)
        val shown = HomeFormatter.hero(summary, HomeSettings(includeCashRaw = "false", dashboardPeriodRaw = "today"), hidden = false)
        assertEquals("۷۰۰", shown.balanceText)
        assertEquals("۳", shown.incomeText)
    }

    @Test
    fun balanceFontSizeFollowsTheLengthBuckets() {
        assertEquals(18.75f, HomeFormatter.balanceFontSize("۰", 393f), 0.001f)
        assertEquals(12.969f, HomeFormatter.balanceFontSize("۲۵،۰۰۰،۰۰۰", 393f), 0.01f) // ۱۰ نویسه
        assertEquals(8.7f, HomeFormatter.balanceFontSize("۱".repeat(19), 393f), 0.001f)
    }

    @Test
    fun cardsTextMatchesTheWebViewDump() {
        val cards = HomeCards(ChequeCounts(1, 12, 0), SmsCounts(3, 2, 1), 12_000_000, 3_000_000, 0)
        val people = ReceivablesPayables(12_000_000, 3_000_000)
        val ui = HomeFormatter.cards(cards, people, HomeSettings(), hidden = false)
        assertEquals("۱", ui.checkNear)
        assertEquals("۱۲", ui.checkOutgoing)
        assertEquals("۰", ui.checkReceived)
        assertEquals("۳", ui.smsInbox)
        assertEquals("۲", ui.smsPending)
        assertEquals("۱", ui.smsRegistered)
        assertEquals("۱۲،۰۰۰،۰۰۰ ریال", ui.receivablesText)
        assertEquals("۳،۰۰۰،۰۰۰ ریال", ui.payablesText)

        val hidden = HomeFormatter.cards(cards, people, HomeSettings(), hidden = true)
        assertEquals("•••", hidden.receivablesText)
        assertEquals("•••", hidden.payablesText)
        assertEquals("۱۲", hidden.checkOutgoing)
    }

    @Test
    fun peopleAmountsAreRialAndNaNShowsZero() {
        // Ze(value) ضریبی ندارد؛ برچسب همیشه «ریال» (WebView با اسکریپت 154 در حالت تومان «تومان» می‌نوشت).
        assertEquals("1,500 ریال", HomeFormatter.money(1_500, HomeSettings(numberFormatRaw = "standard"))
            .replace(Regex("[۰-۹]")) { (it.value[0] - '۰').toString() })
        assertEquals("۰ ریال", HomeFormatter.money(null, HomeSettings()))
        assertEquals("۰", HomeFormatter.count(-3))
    }

    private fun item(position: Int, amount: Long?, fee: Long? = null, hidden: Boolean = false, reversal: String? = null) = TodayTransaction(
        position = position, title = "t$position", accountLabel = "ملت", categoryLabel = "خوراک", categoryPicture = null,
        amount = amount, feeAmount = fee, reversalOf = reversal, corrected = false, hiddenByCanceledCheck = hidden,
    )

    @Test
    fun todaySectionsFollowW9AndScript208() {
        val data = TodayTransactions(
            expenses = listOf(item(1, 900_000, hidden = true), item(2, 40_000, reversal = "4"), item(3, 250_000, fee = 5_000), item(4, 80_000, hidden = true)),
            incomes = listOf(item(5, 30_000_000)),
        )
        val ui = HomeFormatter.today(data, showExpenses = true, showIncomes = true, HomeSettings(), hidden = false)!!
        val expenses = ui.expenses!!
        assertEquals("۲ سند", expenses.badge)
        assertEquals(listOf(2, 3), expenses.rows.map { it.position })
        // آخرین ردیف DOM (۴) پنهان است، پس ردیف ۳ هنوز خط پایین دارد.
        assertEquals(listOf(true, true), expenses.rows.map { it.divider })
        assertEquals("- ۴۰،۰۰۰ ریال", expenses.rows[0].amountText)
        assertEquals("۴", expenses.rows[0].reversalNumber)
        assertEquals("+ ۵،۰۰۰ ریال کارمزد", expenses.rows[1].feeText)
        val incomes = ui.incomes!!
        assertEquals("۱ سند", incomes.badge)
        assertEquals("+ ۳۰،۰۰۰،۰۰۰ ریال", incomes.rows[0].amountText)
        assertEquals(listOf(false), incomes.rows.map { it.divider })

        val hidden = HomeFormatter.today(data, true, true, HomeSettings(), hidden = true)!!
        assertEquals("- ••••", hidden.expenses!!.rows[0].amountText)
        assertEquals("+ ••• کارمزد", hidden.expenses!!.rows[1].feeText)
    }

    @Test
    fun todayEmptyStatesAndFlags() {
        val allHidden = TodayTransactions(listOf(item(1, 5, hidden = true)), emptyList())
        val ui = HomeFormatter.today(allHidden, showExpenses = true, showIncomes = true, HomeSettings(), hidden = false)!!
        assertEquals(TodayEmpty.Filtered, ui.expenses!!.empty)
        assertEquals(null, ui.expenses!!.badge)
        assertEquals(TodayEmpty.Compact, ui.incomes!!.empty)
        assertEquals(null, HomeFormatter.today(allHidden, showExpenses = false, showIncomes = false, HomeSettings(), false))
        assertEquals(null, HomeFormatter.today(allHidden, showExpenses = false, showIncomes = true, HomeSettings(), false)!!.expenses)
        assertEquals("۱٬۲۳۴", HomeFormatter.faLocale(1234))
        assertEquals("۹۹۹", HomeFormatter.faLocale(999))
    }

    /** اصلاح Native: برش با درصد منفی در WebView کل دایره را می‌پوشاند و برش‌های بعدی را عقب می‌برد؛ Native کمانی نمی‌کشد. */
    @Test
    fun categoryDonutNegativeSliceDrawsNothing() {
        val donut = CategoryDonut(
            CategoryPeriod.Days30,
            expense = DonutSide(
                1_000,
                listOf(
                    DonutSlice("الف", 1_200, 120, null, false),
                    DonutSlice("برگشتی", -300, -30, null, false),
                    DonutSlice("ب", 100, 10, null, false),
                ),
            ),
            income = DonutSide(0, emptyList()),
        )
        val ui = HomeFormatter.categoryDonut(donut, expense = true, selected = null, HomeSettings(), hidden = false)
        assertEquals(listOf(1.2f, 0f, 0.1f), ui.slices.map { it.sweep })
        assertEquals(listOf(0f, 1.2f, 1.2f), ui.slices.map { it.start })
        assertEquals(listOf("۱۲۰٪", "-۳۰٪", "۱۰٪"), ui.slices.map { it.percentText })
        assertEquals("—", HomeFormatter.percentText(null))
    }

    @Test
    fun categoryBarsTextsMatchWebView() {
        val bars = CategoryBars(
            period = CategoryPeriod.Days30,
            expense = CategoryBarsSide(
                periodTotal = 375_000,
                items = listOf(
                    CategoryBarItem("خوراک", 290_000, "🍔", false),
                    CategoryBarItem("حمل و نقل", 80_000, null, false),
                    CategoryBarItem("هزینه کارمزد و بهره", 5_000, null, false),
                    CategoryBarItem("قسط وام", 1, null, true),
                ),
                itemsTotal = 375_000,
                fallback = emptyList(),
            ),
            income = CategoryBarsSide(0, emptyList(), 0, listOf(CoreCategoryItem("حقوق", -5, 100), CoreCategoryItem("x", 7, null))),
        )
        val ui = HomeFormatter.categoryBars(bars, expense = true, HomeSettings(), hidden = true)
        assertEquals("مجموع هزینه‌ها", ui.totalLabel)
        assertEquals("••••••", ui.totalText)
        // ردیف‌ها هم با چشم پنهان می‌شوند.
        assertEquals(listOf("••••", "••••", "••••", "••••"), ui.rows.map { it.amountText })
        val shown = HomeFormatter.categoryBars(bars, true, HomeSettings(), false)
        assertEquals(listOf("۲۹۰،۰۰۰ ریال", "۸۰،۰۰۰ ریال", "۵،۰۰۰ ریال", "۱ ریال"), shown.rows.map { it.amountText })
        assertEquals(listOf("۷۷/۳٪", "۲۱/۳٪", "۱/۳٪", "۰٪"), ui.rows.map { it.percentText })
        assertEquals(listOf("🍔", "📁", "📁", null), ui.rows.map { it.icon })
        assertTrue(ui.rows[3].loanLogo)
        assertEquals(0.03f, ui.rows[3].fraction, 0.0001f)
        assertEquals(290_000f / 375_000f, ui.rows[0].fraction, 0.0001f)
        assertEquals(null, ui.emptyText)
        assertEquals("۳۷۵،۰۰۰ ریال", HomeFormatter.categoryBars(bars, true, HomeSettings(), false).totalText)

        val income = HomeFormatter.categoryBars(bars, expense = false, HomeSettings(), hidden = false)
        assertEquals(listOf("۱", "۲"), income.rows.map { it.icon })
        // WebView: «NaN٪» با پهنای کامل؛ اصلاح Native: «—» با کمترین پهنا (۳٪).
        assertEquals(listOf("۱۰۰٪", "—"), income.rows.map { it.percentText })
        assertEquals(listOf(1f, 0.03f), income.rows.map { it.fraction })
        assertEquals("-۵ ریال", income.rows[0].amountText)

        val empty = CategoryBars(CategoryPeriod.Days7, CategoryBarsSide(0, emptyList(), 0, emptyList()), CategoryBarsSide(null, emptyList(), 0, emptyList()))
        val emptyUi = HomeFormatter.categoryBars(empty, expense = false, HomeSettings(), hidden = false)
        assertEquals("در بازه انتخابی هیچ درآمدی ثبت نشده است.", emptyUi.emptyText)
        assertEquals("۰ ریال", emptyUi.totalText)
        assertEquals("۰/۲٪", HomeFormatter.scriptPercent(700.0 / 464_700 * 100))
        assertEquals("۶۴/۶٪", HomeFormatter.scriptPercent(300_000.0 / 464_700 * 100))
    }

    @Test
    fun categoryDonutGeometryAndTexts() {
        val donut = CategoryDonut(
            CategoryPeriod.Days30,
            expense = DonutSide(
                534_700,
                listOf(
                    DonutSlice("اجاره", 300_000, 56, "🏠", false),
                    DonutSlice("قسط وام مسکن", 150_000, 28, null, true),
                    DonutSlice("سایر هزینه‌ها", 12_000, 2, null, false),
                    DonutSlice("بد", 1, null, null, false),
                    DonutSlice("بعدی", 1, 1, null, false),
                ),
            ),
            income = DonutSide(0, emptyList()),
        )
        val ui = HomeFormatter.categoryDonut(donut, expense = true, selected = 1, HomeSettings(), hidden = false)
        assertEquals("۵۳۴،۷۰۰ ریال", ui.totalText)
        assertEquals("۵ سرفصل", ui.centerCount)
        // WebView: «NaN٪»، dasharray نامعتبر که کل دایره را می‌کشد، و شروع برش بعدی صفر (start ‏0f، sweep ‏null).
        // اصلاح Native: «—»، بدون کمان، و برش بعدی پشت برش‌های قبلی (۰٫۸۶).
        assertEquals(listOf("۵۶٪", "۲۸٪", "۲٪", "—", "۱٪"), ui.slices.map { it.percentText })
        assertEquals(listOf(0f, 0.56f, 0.84f, 0.86f, 0.86f), ui.slices.map { it.start })
        assertEquals(listOf(0.56f, 0.28f, 0.02f, 0f, 0.01f), ui.slices.map { it.sweep })
        assertEquals(listOf("🏠", null, "🧾", "🧾", "🧾"), ui.slices.map { it.icon })
        assertEquals(1, ui.selected)
        assertEquals("۱۵۰،۰۰۰ ریال", ui.slices[1].centerAmountText)
        val hidden = HomeFormatter.categoryDonut(donut, true, selected = 9, HomeSettings(), hidden = true)
        assertEquals(null, hidden.selected)
        assertEquals("•••", hidden.slices[0].amountText)
        assertEquals("••••", hidden.centerAmount)
        assertEquals("••••••", hidden.totalText)
        val income = HomeFormatter.categoryDonut(donut, false, null, HomeSettings(), hidden = false)
        assertEquals("در بازه انتخابی هیچ درآمدی ثبت نشده است.", income.emptyText)
        assertEquals("کل درآمدها", income.centerLabel)
    }

    /** مرجع WebView (seed5): «۴۵،۰۰۰ ریال»، «دریافت»، «۱،۲۰۰،۰۰۰ ریال»، «میانبر». */
    @Test
    fun shortcutTilesMatchWebView() {
        fun sc(name: String, type: String?, amount: String?) = Shortcut(0, null, name, type, amount, null, null, null, null, null, true, null)
        val items = listOf(sc("قهوه", "expense", "45000"), sc("حقوق ماهانه", "income", ""), sc("انتقال", "transfer", "1200000"),
            sc("بی‌نوع", null, "0"), sc("نامعتبر", "expense", "1,000"), sc("منفی", "income", "-5"))
        val ui = HomeFormatter.shortcuts(items, HomeSettings(), hidden = false)
        assertEquals(listOf("۴۵،۰۰۰ ریال", "دریافت", "۱،۲۰۰،۰۰۰ ریال", "میانبر", "پرداخت", "دریافت"), ui.map { it.subText })
        assertEquals(listOf(true, false, true, false, false, false), ui.map { it.amountShown })
        assertEquals(
            listOf(ShortcutKind.Expense, ShortcutKind.Income, ShortcutKind.Transfer, ShortcutKind.Other, ShortcutKind.Expense, ShortcutKind.Income),
            ui.map { it.kind },
        )
        // ۵ه-۲: قالب فرم فقط برای میانبرهای نوع‌دار (`fe`: `type ? p(we, type) : P(we)`).
        assertEquals(listOf(true, true, true, false, true, true), ui.map { it.template != null })
        assertEquals(com.maymoney.app.domain.model.TransactionTemplate("expense", "45000", null, null, null, "قهوه"), ui[0].template)
        val hidden = HomeFormatter.shortcuts(items, HomeSettings(), hidden = true)
        assertEquals(listOf("•••", "دریافت"), hidden.take(2).map { it.subText })
    }

    @Test
    fun recurringCardsMatchWebView() {
        fun rule(title: String, frequency: String?, due: String?, amount: Long?) = RecurringRule(
            0, null, title, null, amount, null, null, null, null, frequency, null, null, null, null, due,
            null, null, null, null, null, null, null, null, null,
        )
        val ui = HomeFormatter.recurring(
            listOf(rule("اجاره خانه", "monthly", "1405/10/01", 15_000_000), rule("حقوق", "quarterly", "1405/09/30", 30_000_000), rule("؟", "odd", null, 1)),
            HomeSettings(), hidden = false,
        )
        assertEquals(RecurringCardUi("ماهانه", "سررسید: ۱۴۰۵/۱۰/۰۱", "اجاره خانه", "۱۵،۰۰۰،۰۰۰ ریال"), ui[0])
        assertEquals(RecurringCardUi("سه ماه یک‌بار (فصلی)", "سررسید: ۱۴۰۵/۰۹/۳۰", "حقوق", "۳۰،۰۰۰،۰۰۰ ریال"), ui[1])
        assertEquals("ماهانه", ui[2].frequencyText)
        assertEquals("سررسید: ", ui[2].dueText)
        assertEquals("••••", HomeFormatter.recurring(listOf(rule("x", null, null, 1)), HomeSettings(), true)[0].amountText)
    }

    /** مرجع WebView (seed6): «۱ وام فعال»، «۱ تسهیلات بانکی جاری»، «۱۰،۰۰۰،۰۰۰ ریال»؛ بدون وام: «بدون وام»/«بدون بدهی اقساطی فعال»/«۰ ریال». */
    @Test
    fun loansWidgetMatchesWebView() {
        val rial = HomeSettings()
        assertEquals(LoansUi(true, "۱ وام فعال", "۱ تسهیلات بانکی جاری", "۱۰،۰۰۰،۰۰۰ ریال"), HomeFormatter.loans(1, 10_000_000, rial, false))
        assertEquals(LoansUi(false, "بدون وام", "بدون بدهی اقساطی فعال", "۰ ریال"), HomeFormatter.loans(0, 0, rial, false))
        assertEquals("••••", HomeFormatter.loans(2, 5, rial, true).remainingText)
    }

    /** مرجع WebView (seed6): «۵۰،۱۲۱،۳۰۱ ریال» زمردی، «-۲،۵۰۰،۰۰۰ ریال» رز، «۰ ریال» زمردی؛ پنهان «••••••». */
    @Test
    fun bankRowsMatchWebView() {
        val rial = HomeSettings()
        val items = listOf(HomeBank("ملت", 50_121_301, 0xFFFDECEF, null), HomeBank("بانک ملی", -2_500_000, 0xFFFEF9E7, null), HomeBank("بلوبانک", 0, 0xFFE1F5FE, null))
        val rows = HomeFormatter.banks(items, rial, false)
        assertEquals(listOf("۵۰،۱۲۱،۳۰۱ ریال", "-۲،۵۰۰،۰۰۰ ریال", "۰ ریال"), rows.map { it.amountText })
        assertEquals(listOf(false, true, false), rows.map { it.negative })
        assertEquals(listOf("••••••"), HomeFormatter.banks(items.take(1), rial, true).map { it.amountText })
    }

    /** مرجع WebView (seed7): «↺ ۱۲۰،۰۰۰ ریال»، «− ۳۵۰،۰۰۰ ریال»، «⇄ ۲،۰۰۰،۰۰۰ ریال»، «+ ۵۰،۰۰۰،۰۰۰ ریال». */
    @Test
    fun recentRowsMatchWebView() {
        val rial = HomeSettings()
        fun item(kind: RecentKind, amount: Long, date: String, reversal: String? = null) =
            RecentTransaction(0, "t", kind, "ملت", amount, reversal, false, date, RecentIcon.Glyph("📄"))
        val rows = HomeFormatter.recent(
            listOf(
                item(RecentKind.Reversal, 120_000, "1405/09/16", "4"), item(RecentKind.Expense, 350_000, "1405/09/15"),
                item(RecentKind.Transfer, 2_000_000, "1405/09/16"), item(RecentKind.Income, 50_000_000, "1405/09/14"),
            ),
            JalaliDate(1405, 9, 16), rial, false,
        )
        assertEquals(listOf("↺ ۱۲۰،۰۰۰ ریال", "− ۳۵۰،۰۰۰ ریال", "⇄ ۲،۰۰۰،۰۰۰ ریال", "+ ۵۰،۰۰۰،۰۰۰ ریال"), rows.map { it.amountText })
        assertEquals(listOf("امروز، ۱۶ آذر ۱۴۰۵", "دیروز، ۱۵ آذر ۱۴۰۵", "امروز، ۱۶ آذر ۱۴۰۵", "شنبه، ۱۴ آذر ۱۴۰۵"), rows.map { it.dateText })
        assertEquals("۴", rows[0].reversalNumber)
        val hidden = HomeFormatter.recent(listOf(item(RecentKind.Expense, 1, "x")), JalaliDate(1405, 9, 16), rial, true)
        assertEquals("− ••••", hidden.single().amountText)
    }
}
