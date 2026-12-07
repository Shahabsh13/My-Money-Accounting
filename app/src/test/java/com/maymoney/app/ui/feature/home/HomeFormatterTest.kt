package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ChequeCounts
import com.maymoney.app.domain.model.HomeCards
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.model.ReceivablesPayables
import com.maymoney.app.domain.model.SmsCounts
import com.maymoney.app.domain.model.TodayTransaction
import com.maymoney.app.domain.model.TodayTransactions
import com.maymoney.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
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
    fun heroUsesRialByDefaultAndTomanMultipliesByTen() {
        val summary = HomeSummary(25_000_000, 2_050_000, 0, 1_200_000, 700, 300)
        val rial = HomeFormatter.hero(summary, HomeSettings(currencyRaw = "rial"), hidden = false)
        assertEquals("۲۵،۰۰۰،۰۰۰", rial.incomeText)
        assertEquals("۲،۰۵۰،۰۰۰", rial.expenseText)
        assertEquals("۱،۰۰۰", rial.balanceText)
        assertEquals("ریال", rial.currencyLabel)
        assertEquals("(بانک و صندوق)", rial.balanceKind)
        assertEquals("درآمد این ماه", rial.incomeLabel)

        val toman = HomeFormatter.hero(summary, HomeSettings(currencyRaw = "toman", numberFormatRaw = "standard"), hidden = false)
        assertEquals("250,000,000", toman.incomeText.replace(Regex("[۰-۹]")) { (it.value[0] - '۰').toString() })
        assertEquals("تومان", toman.currencyLabel)

        val other = HomeFormatter.hero(summary, HomeSettings(currencyRaw = "usd"), hidden = false)
        assertEquals("ریال", other.currencyLabel)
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
        val ui = HomeFormatter.cards(cards, people, HomeSettings(currencyRaw = "rial"), hidden = false)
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
    fun peopleAmountsSkipTheTomanMultiplierAndNaNShowsZero() {
        // Ze(value) برخلاف hero ضریب ×۱۰ ندارد؛ فقط برچسب واحد (اسکریپت 154) عوض می‌شود.
        assertEquals("1,500 تومان", HomeFormatter.money(1_500, HomeSettings(currencyRaw = "toman", numberFormatRaw = "standard"))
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
        val ui = HomeFormatter.today(data, showExpenses = true, showIncomes = true, HomeSettings(currencyRaw = "rial"), hidden = false)!!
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
}
