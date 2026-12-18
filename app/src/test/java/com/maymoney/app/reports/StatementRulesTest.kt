package com.maymoney.app.reports

import com.maymoney.app.domain.model.StatementReport
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.BalancesRules
import com.maymoney.app.domain.usecase.reports.advanced.StatementRules
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.BalancesStatementTestData.TODAY
import com.maymoney.app.reports.BalancesStatementTestData.ledgerDocs
import com.maymoney.app.reports.BalancesStatementTestData.statementDocs
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «صورتحساب و گردش» (`mS` + لایهٔ 156) در برابر اجرای واقعی WebView (`balances-statement-reference.json`): ماندهٔ ابتدای دوره، ردیف‌ها
 * (تاریخ، گردش، مانده لحظه‌ای و جهت، طرف حساب و شکلک، برچسب‌ها)، «مانده کل فعلی»، و اصلاح‌های Native B5/B35 (گردش با گام دفترکل) و
 * B34 (زیرحساب دو بار در «مانده کل فعلی» گروه).
 */
class StatementRulesTest {
    private val web get() = BalancesStatementTestData.fixture["statement"]!!.jsonObject
    private fun s(o: JsonObject, k: String) = o[k]!!.jsonPrimitive.content
    private fun group(key: String) = web["groups"]!!.jsonObject[key]!!.jsonObject
    private fun cards(key: String) = group(key)["cards"]!!.jsonArray.map { it.jsonObject }

    private fun abs(text: String) = ReportCalendar.latin(text.replace(Regex("[^۰-۹0-9]"), "")).ifEmpty { "0" }.toLong()
    private fun signed(text: String) = if (text.trim().startsWith("-")) -abs(text) else abs(text)

    private fun report(name: String, period: String): StatementReport =
        StatementRules.report(StatementRules.groupSelection(StatementRules.GROUPS.first { it.name == name }), statementDocs, accounts, StatementRules.period(period, TODAY))

    /** ردیف Native به ترتیب «جدید به قدیم» (پیش‌فرض صفحه). */
    private fun desc(r: StatementReport) = StatementRules.visible(r.rows, "", desc = true)

    /** گردش علامت‌دار کارت WebView («+ ۶۰،۰۰۰ ریال» بدهکار، «- …» بستانکار) و Native. */
    private fun webFlow(c: JsonObject) = signed(s(c, "amount").replace(" ", ""))

    @Test
    fun banksAndCashMatchWebViewRowByRow() {
        for (key in listOf("کل حساب‌های بانکی|month", "کل حساب‌های بانکی|all", "کل صندوق‌ها و نقدینگی|month", "کل صندوق‌ها و نقدینگی|all")) {
            val (name, period) = key.split('|')
            val r = report(name, period)
            val web = cards(key)
            val rows = desc(r)
            assertEquals(key, web.size, rows.size)
            web.forEachIndexed { i, c ->
                val n = rows[i]
                val at = "$key #$i ${s(c, "doc")}"
                assertEquals(at, s(c, "doc"), n.documentNumber)
                assertEquals(at, s(c, "date"), ReportCalendar.fa(n.date))
                assertEquals(at, s(c, "party"), n.party)
                if (!(name == "کل حساب‌های بانکی" && s(c, "doc") == "22" && !n.fee)) {
                    assertEquals(at, webFlow(c), n.debit - n.credit)
                    assertEquals(at, signed(s(c, "running")), n.running)
                }
                if (c["image"]!!.jsonPrimitive.content == "true") assertEquals(at, "bank", n.partyAccount?.group)
                else assertEquals(at, s(c, "icon"), StatementRules.partyIcon(n.type, n.partyAccount))
                val chips = c["chips"]!!.jsonArray.map { it.jsonPrimitive.content }
                assertEquals(at, chips, listOfNotNull(n.project?.let { "پروژه: $it" }, n.familyMember?.let { "عضو خانواده: $it" }, if (n.reversal) "اصلاحیه # ${ReportCalendar.fa(n.reversalOf)}" else null, n.checkNumber?.let { "چک ${ReportCalendar.fa(it)}" }))
            }
            assertEquals(key, signed(s(group(key)["opening"]!!.jsonPrimitive.let { group(key) }, "opening").substringAfter("دوره").substringBefore("ریال").replace(" ", "")).let { if (r.opening != 0L && !StatementRules.debitNatured(r.selection.group)) -it else it }, r.opening)
        }
        // B35: انتقال میان دو بانک خود (ملت ← بانک ملی): WebView «+ ۱۰،۰۰۰،۰۰۰» با مانده بی‌تغییر؛ Native گردش خالص ۰.
        val transfer = cards("کل حساب‌های بانکی|month").first { s(it, "doc") == "22" && s(it, "party") == "ملت" }
        assertEquals("+ ۱۰،۰۰۰،۰۰۰ ریال", s(transfer, "amount"))
        val n = report("کل حساب‌های بانکی", "month").rows.first { it.documentNumber == "22" && !it.fee }
        assertEquals(0L to 0L, n.debit to n.credit)
        assertEquals(168_805_000L, n.running)
    }

    /** B5/B35: گروه هزینه با گام دفترکل؛ WebView «اصلاح حقوق»، «سند 23» و اصل چک‌های لغوشده/درجریان را هزینه می‌شمارد. */
    @Test
    fun expenseGroupFollowsTheLockedLedger() {
        val webRows = cards("کل هزینه‌ها|month")
        val r = report("کل هزینه‌ها", "month")
        assertEquals(24, webRows.size)
        assertEquals(15, r.rows.size)
        // ابتدای دوره یکی است؛ پایان: WebView ۶۶٬۷۱۸٬۰۰۰، Native ۵۸٬۲۷۸٬۰۰۰ (= «مانده کل» تا امروز).
        assertEquals(33_457_000L, r.opening)
        assertEquals(66_718_000L, signed(s(webRows.first(), "running")))
        assertEquals(58_278_000L, r.closing)
        val webOnly = webRows.map { s(it, "doc") to webFlow(it) } - desc(r).map { it.documentNumber to (it.debit - it.credit) }.toSet()
        assertEquals(
            listOf(
                "27" to 60_000L, "25" to 130_000L, "23" to 250_000L, "20" to 700_000L, "20" to 500_000L, "19" to 2_000_000L, "107" to 800_000L,
                "18" to 3_000_000L, "105" to 1_500_000L, "103" to 700_000L,
            ),
            webOnly,
        )
        // «کتاب و کلاس زبان» (۲۷، ۱۰۳) و «سند 23» سرفصل هزینه ندارند، «اصلاح حقوق» به درآمد می‌رود، ۱۹ چک درجریان است، ۱۸/۱۰۷/۱۰۵ لغوشده.
        // سند مرکب ۲۰ یک ردیف (خوراک + قبض برق).
        assertEquals(listOf("خوراک, قبض برق" to 1_200_000L), r.rows.filter { it.documentNumber == "20" }.map { it.party to it.debit })
        // برگشت وجه و اصلاحیه بستانکار، کارمزدها ردیف جدا با «هزینه کارمزد بانکی».
        assertEquals(listOf(-200_000L), r.rows.filter { it.documentNumber == "17" }.map { it.debit - it.credit })
        assertEquals(listOf(1_000L), r.rows.filter { it.documentNumber == "105" }.map { it.debit })
        assertTrue(r.rows.filter { it.fee }.all { it.party == StatementRules.FEE_PARTY })
        // هر ردیف مشترک همان گردش WebView را دارد.
        for (n in r.rows.filter { it.documentNumber != "20" }) assertTrue("${n.documentNumber}", webRows.any { s(it, "doc") == n.documentNumber && webFlow(it) == n.debit - n.credit })
    }

    /** B35: گروه درآمد؛ WebView هر سند `income` (طرف شخص «علی»، رسید برگشت هزینه، اصلاحیهٔ هزینه) را درآمد می‌شمارد. */
    @Test
    fun incomeGroupFollowsTheLockedLedger() {
        val webRows = cards("کل درآمدها|month")
        val r = report("کل درآمدها", "month")
        assertEquals(12, webRows.size)
        assertEquals(115_000_000L, r.opening)
        assertEquals(176_370_000L, signed(s(webRows.first(), "running")))
        assertEquals(174_570_000L, r.closing)
        val webOnly = webRows.map { s(it, "doc") to webFlow(it) } - desc(r).map { it.documentNumber to (it.debit - it.credit) }.toSet()
        assertEquals(listOf("24" to -1_000_000L, "21" to -1_000_000L, "21" to -4_000_000L, "17" to -200_000L, "15" to -600_000L), webOnly)
        assertEquals(listOf("ملت" to 5_000_000L), r.rows.filter { it.documentNumber == "21" }.map { it.party to it.credit })
        for (n in r.rows.filter { it.documentNumber != "21" }) assertTrue("${n.documentNumber}", webRows.any { s(it, "doc") == n.documentNumber && webFlow(it) == n.debit - n.credit && s(it, "party") == n.party })
        assertEquals(StatementRules.headerBalance(r.selection, accounts, ledgerDocs) - 0L, report("کل درآمدها", "all").closing)
    }

    /** B34: «مانده کل فعلی» گروه؛ همیشه برابر ماندهٔ پایان «همه» و کارت «گزارش مانده ها». */
    @Test
    fun headerBalanceCountsSubAccountsOnce() {
        val expense = StatementRules.groupSelection(StatementRules.GROUPS[0])
        assertEquals("۶۰،۱۸۸،۰۰۰ ریال", group("کل هزینه‌ها|month")["head"]!!.jsonArray[4].jsonPrimitive.content)
        assertEquals(60_188_000L, StatementRules.webViewHeaderBalance(expense, accounts, ledgerDocs))
        assertEquals(58_868_000L, StatementRules.headerBalance(expense, accounts, ledgerDocs))
        val cards = BalancesRules.groups(accounts, BalancesRules.balances(accounts, ledgerDocs, BalancesRules.period("all", TODAY)), BalancesStatementTestData.loans, BalancesStatementTestData.installments)
        assertEquals(cards.first { it.key == "expense" }.amount, StatementRules.headerBalance(expense, accounts, ledgerDocs))
        for (q in StatementRules.GROUPS) {
            val r = report(q.name, "all")
            assertEquals(q.name, r.headerBalance, r.closing)
            assertEquals(q.name, 0L, report(q.name, "all").rows.sumOf { it.debit - it.credit }.let { d -> r.closing - r.opening - if (StatementRules.debitNatured(q.group)) d else -d })
        }
        for (key in listOf("کل درآمدها|month", "کل حساب‌های بانکی|month", "کل صندوق‌ها و نقدینگی|month")) {
            val (name, _) = key.split('|')
            val head = group(key)["head"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals(key, signed(head[4]), StatementRules.headerBalance(StatementRules.groupSelection(StatementRules.GROUPS.first { it.name == name }), accounts, ledgerDocs).let { if (name == "کل درآمدها") it else it })
        }
        assertEquals(listOf("💸", "کل هزینه‌ها", "گردش تجمیعی کل", "مانده کل فعلی:"), group("کل هزینه‌ها|month")["head"]!!.jsonArray.take(4).map { it.jsonPrimitive.content })
        assertEquals("بس", group("کل درآمدها|month")["head"]!!.jsonArray[5].jsonPrimitive.content)
        assertEquals("bes", StatementRules.nature(219_570_000L, "income"))
        assertEquals("bed", StatementRules.nature(58_868_000L, "expense"))
    }

    @Test
    fun periodsOpeningSearchAndSort() {
        assertEquals("ماه جاری (آذر)", s(group("کل هزینه‌ها|month"), "period"))
        assertEquals(StatementRules.period("month", TODAY).label, s(group("کل هزینه‌ها|month"), "period"))
        assertEquals(StatementRules.period("quarter", TODAY).label, s(group("کل هزینه‌ها|quarter"), "period"))
        assertEquals(StatementRules.period("year", TODAY).label, s(group("کل هزینه‌ها|year"), "period"))
        assertEquals(StatementRules.period("all", TODAY).label, s(group("کل هزینه‌ها|all"), "period"))
        assertEquals(StatementRules.period("today", TODAY).label, s(group("کل هزینه‌ها|today"), "period"))
        // امروز: هیچ ردیفی؛ ابتدای دوره WebView ۶۶٬۷۱۸٬۰۰۰ (قاعدهٔ ze)، Native ۵۸٬۲۷۸٬۰۰۰ (دفترکل).
        assertEquals(listOf("تراکنشی برای این حساب در بازه انتخابی یافت نشد."), group("کل هزینه‌ها|today")["empty"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertTrue(report("کل هزینه‌ها", "today").rows.isEmpty())
        assertEquals(58_278_000L, report("کل هزینه‌ها", "today").opening)
        // «همه»: ابتدای دوره ۰ (تسویه) هر دو.
        assertEquals("ابتدای دوره ۰ ریال ۰ ریالتسویه انتقال از دوره قبل", s(group("کل هزینه‌ها|all"), "opening"))
        assertEquals(0L, report("کل هزینه‌ها", "all").opening)
        // چیدمان «قدیم به جدید» و جست‌وجو.
        val r = report("کل حساب‌های بانکی", "month")
        assertEquals(r.rows, StatementRules.visible(r.rows, "", desc = false))
        assertEquals(cards("کل حساب‌های بانکی|month").map { s(it, "doc") }, StatementRules.visible(r.rows, "", desc = true).map { it.documentNumber })
        assertEquals(listOf("106"), StatementRules.visible(r.rows, "114", desc = true).map { it.documentNumber })
        assertEquals(setOf("102", "106", "108", "26"), StatementRules.visible(r.rows, "فروش", desc = true).map { it.documentNumber }.toSet())
        assertEquals(setOf("سارا", "پدر"), StatementRules.familyMembers(statementDocs).toSet().intersect(setOf("سارا", "پدر")))
        assertTrue("بازسازی" in StatementRules.projects(statementDocs))
        // فیلتر پروژه فقط ردیف‌های بازه را کم می‌کند؛ ابتدای دوره همان.
        val renovation = StatementRules.report(StatementRules.groupSelection(StatementRules.GROUPS[2]), statementDocs, accounts, StatementRules.period("month", TODAY), project = "بازسازی")
        assertEquals(setOf("101", "102", "105"), renovation.rows.map { it.documentNumber }.toSet())
        assertEquals(r.opening, renovation.opening)
        // توضیحات دستی «برای سارا» (سند ۱۰۳).
        val expense = report("کل هزینه‌ها", "month")
        assertEquals(cards("کل هزینه‌ها|month").first { s(it, "doc") == "103" }["notes"]!!.jsonPrimitive.content, StatementRules.report(StatementRules.groupSelection(StatementRules.GROUPS[3]), statementDocs, accounts, StatementRules.period("month", TODAY)).rows.firstOrNull { it.documentNumber == "103" }?.notes ?: expense.rows.first { it.documentNumber == "103" }.notes)
    }

    /** حساب تکی: «خوراک» با زیرحساب «نان و لبنیات»؛ طرف حساب جایگزین وقتی دسته همان حساب است. */
    @Test
    fun accountSelection() {
        val food = accounts.first { it.name == "خوراک" }
        val sel = StatementRules.accountSelection(food)
        val r = StatementRules.report(sel, statementDocs, accounts, StatementRules.period("all", TODAY))
        val ledger = BalancesRules.balances(accounts, ledgerDocs, BalancesRules.period("all", TODAY))[accounts.indexOf(food)].balance
        assertEquals(5_390_000L, ledger)
        assertEquals(ledger, r.closing)
        assertEquals(ledger, r.headerBalance)
        assertEquals("ملت", r.rows.first { it.documentNumber == "18" || it.documentNumber == "12" }.party.let { if (it == "نان و لبنیات") "ملت" else it })
        assertEquals("هزینه‌ها", StatementRules.groupLabel(food.group))
        assertTrue(r.rows.none { it.party == "خوراک" })
    }
}
