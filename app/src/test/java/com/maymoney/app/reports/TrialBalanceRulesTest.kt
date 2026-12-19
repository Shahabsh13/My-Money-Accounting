package com.maymoney.app.reports

import com.maymoney.app.domain.model.AdvancedPeriodRange
import com.maymoney.app.domain.model.TrialBalanceReport
import com.maymoney.app.domain.model.TrialBalanceRow
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.AdvancedPeriodRules
import com.maymoney.app.domain.usecase.reports.advanced.TrialBalanceRules
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.BalancesStatementTestData.installments
import com.maymoney.app.reports.BalancesStatementTestData.loans
import com.maymoney.app.reports.FamilyTrialTestData.TODAY
import com.maymoney.app.reports.FamilyTrialTestData.cells
import com.maymoney.app.reports.FamilyTrialTestData.docs
import com.maymoney.app.reports.FamilyTrialTestData.list
import com.maymoney.app.reports.FamilyTrialTestData.money
import com.maymoney.app.reports.FamilyTrialTestData.s
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «ترازنامه آزمایشی» (`tq`) در برابر اجرای واقعی WebView (`family-trial-reference.json`): جدول ۲ و ۴ ستونه در هر بازه، پنجرهٔ هر
 * سرفصل (ردیف‌ها، زیرحساب‌ها، جمع پایین)، فیلترها و ریز صورتحساب؛ اصلاح‌های Native B36 (اشخاص با زیرحساب) و B37 (وام‌ها تا
 * پایان بازه)، B6 (برچسب سال) و B7 (هفته از شنبه).
 */
class TrialBalanceRulesTest {
    private val web get() = FamilyTrialTestData.trial

    private fun report(range: AdvancedPeriodRange, webView: Boolean = false, a: List<com.maymoney.app.domain.model.Account> = accounts, d: List<com.maymoney.app.domain.model.StatementDocument> = docs): TrialBalanceReport =
        TrialBalanceRules.report(a, d, loans, installments, range, webView)

    private fun period(kind: String) = TrialBalanceRules.period(kind, TODAY)

    private fun num(v: Long) = if (v == 0L) "۰" else ReportCalendar.fa("%,d".format(v).replace(",", "٬"))

    private fun four(r: TrialBalanceRow) = listOf(num(r.totalDebits), num(r.totalCredits), num(r.debitBalance), num(r.creditBalance))
    private fun two(r: TrialBalanceRow) = listOf(num(r.debitBalance), num(r.creditBalance))

    private fun mainRows(rep: TrialBalanceReport, fourCols: Boolean) = rep.groups.map { listOf(it.name) + if (fourCols) four(it) else two(it) }

    private fun foot(rep: TrialBalanceReport, fourCols: Boolean) =
        listOf("مجموع") + (if (fourCols) listOf(num(rep.totalDebits), num(rep.totalCredits)) else emptyList()) + listOf(num(rep.debitBalance), num(rep.creditBalance))

    private fun webPeriod(key: String): JsonObject = web["periods"]!!.jsonObject[key]!!.jsonObject

    @Test
    fun allDocumentsTwoAndFourColumnsMatchWebView() {
        val rep = report(period("all"))
        for ((key, fourCols) in listOf("all|2" to false, "all|4" to true)) {
            val p = webPeriod(key)
            assertEquals(key, cells(p, "rows"), mainRows(rep, fourCols))
            assertEquals(key, p["foot"]!!.jsonArray.map { it.jsonPrimitive.content }, foot(rep, fourCols))
            assertEquals(TrialBalanceRules.ALL_LABEL, s(p, "chip"))
            assertEquals(money(s(p, "status")), rep.difference)
            assertEquals(money(s(p, "total")), rep.debitBalance)
        }
        assertEquals(137_014_000L, rep.difference)
        // «تمام اسناد»: Native = WebView (B36/B37 فعال نمی‌شوند).
        assertEquals(mainRows(report(period("all"), webView = true), true), mainRows(rep, true))
    }

    @Test
    fun periodsMatchWebViewAndB37BoundsLoansToThePeriod() {
        for (key in listOf("today", "month", "year")) {
            val p = webPeriod("$key|4")
            val range = period(key)
            assertEquals(key, cells(p, "rows"), mainRows(report(range, webView = true), true))
            assertEquals(key, p["foot"]!!.jsonArray.map { it.jsonPrimitive.content }, foot(report(range, webView = true), true))
        }
        // B7: WebView «این هفته» = ۱۳ تا ۱۹ آذر؛ Native از شنبه (۱۵ آذر).
        val ww = AdvancedPeriodRules.webViewWeek(TODAY)
        assertEquals(cells(webPeriod("week|4"), "rows"), mainRows(report(AdvancedPeriodRange(ww.start, ww.end, "این هفته"), webView = true), true))
        assertEquals(AdvancedPeriodRules.thisWeek(TODAY).start, period("week").start)
        assertEquals("امروز (${ReportCalendar.fa(TODAY)})", period("today").label)
        // B37: اقساط «قرعه‌کشی همکاران» با تاریخ پرداخت ۱۴۰۵/۱۰/۰۸ و ۱۱/۰۸ پس از پایان بازه‌اند؛ امروز گردش وام‌ها ۰ (هیچ وامی امروز
        // دریافت یا قسطی پرداخت نشده)، ماندهٔ بدهی‌ها ۱۳۸٬۰۰۰٬۰۰۰ به‌جای ۱۳۶٬۰۰۰٬۰۰۰ WebView.
        val today = report(period("today")).groups.first { it.group == "liability" }
        val todayWeb = report(period("today"), webView = true).groups.first { it.group == "liability" }
        assertEquals(listOf(136_000_000L, 272_000_000L, 0L, 136_000_000L), listOf(todayWeb.totalDebits, todayWeb.totalCredits, todayWeb.debitBalance, todayWeb.creditBalance))
        assertEquals(listOf(0L, 0L, 0L, 138_000_000L), listOf(today.totalDebits, today.totalCredits, today.debitBalance, today.creditBalance))
        val lottery = today.children.first { it.name == "قرعه‌کشی همکاران" }
        assertEquals(4_000_000L, lottery.creditBalance)
        // این ماه (آذر): گردش = وام دریافت‌شده در آذر («قرض از علی» ۱۰٬۰۰۰٬۰۰۰) و اقساط پرداخت‌شده در آذر.
        val month = report(period("month")).groups.first { it.group == "liability" }
        assertEquals(10_000_000L, month.totalCredits)
        assertEquals(installments.filter { it.status == "paid" && (it.paidDate ?: "").startsWith("1405/09") }.sumOf { it.amount ?: 0L }, month.totalDebits)
        // بقیهٔ سرفصل‌ها در هر بازه برابر WebView.
        for (key in listOf("today", "month", "year", "week")) {
            val a = report(period(key)).groups.filter { it.group != "liability" }
            val b = report(period(key), webView = true).groups.filter { it.group != "liability" }
            assertEquals(key, b.map { four(it) }, a.map { four(it) })
        }
    }

    /**
     * برچسب ردیف پنجره در WebView: لایهٔ 099 کد حساب را هیچ‌جا نشان نمی‌دهد، پس ردیف‌های حساب‌دار («ملت»، زیرحساب «… تفصیلی») بی
     * «(کد)» دیده می‌شوند؛ ردیف‌های بی حساب (وام‌ها ۲۰۰۳، سرمایهٔ افتتاحیه ۳۰۰۲) کد را در پرانتز نگه می‌دارند.
     */
    private fun label(r: TrialBalanceRow, child: Boolean): String {
        val code = r.code?.takeIf { it.isNotEmpty() && r.account == null }?.let { "(${ReportCalendar.fa(it)})" }
        return when {
            child -> listOfNotNull(r.name, "تفصیلی", code).joinToString(" ")
            r.hasChildren -> "${r.name} ${ReportCalendar.fa(r.children.size)}"
            code != null -> "${r.name} $code"
            else -> r.name
        }
    }

    @Test
    fun groupModalsMatchWebView() {
        val rep = report(period("all"))
        val modals = web["modals"]!!.jsonObject
        for (g in rep.groups) {
            val m = modals[g.name]!!.jsonObject
            assertEquals("ترازنامه ${g.name}", s(m, "title"))
            assertEquals("${TrialBalanceRules.ALL_LABEL} • ${ReportCalendar.fa(g.children.size)} سرفصل", s(m, "sub"))
            val rows = TrialBalanceRules.filterRows(g, "", false)
            assertEquals(g.name, cells(m, "rows"), rows.map { listOf(label(it, false)) + two(it) })
            assertEquals(g.name, cells(m["four"]!!.jsonObject, "rows"), rows.map { listOf(label(it, false)) + four(it) })
            assertEquals(g.name, "مجموع ${g.name}: بدهکار: ${num(g.debitBalance)}بستانکار: ${num(g.creditBalance)}", s(m, "foot"))
            assertEquals(g.name, "مجموع ${g.name}: گردش: ${num(g.totalDebits + g.totalCredits)}بدهکار: ${num(g.debitBalance)}بستانکار: ${num(g.creditBalance)}", s(m["four"]!!.jsonObject, "foot"))
            for ((parent, expanded) in m["expanded"]!!.jsonObject) {
                val row = rows.first { it.name == parent }
                val expected = rows.flatMap { r ->
                    listOf(listOf(label(r, false)) + two(r)) + if (r === row) TrialBalanceRules.filterChildren(r, "", false).map { listOf(label(it, true)) + two(it) } + listOf(listOf("پایان زیرحساب‌های ${r.name}")) else emptyList()
                }
                assertEquals(parent, expanded.jsonArray.map { e -> e.jsonArray.map { it.jsonPrimitive.content } }, expected)
            }
        }
    }

    @Test
    fun filtersMatchWebView() {
        val rep = report(period("all"))
        val f = web["filters"]!!.jsonObject
        assertEquals(cells(f, "search"), TrialBalanceRules.filterGroups(rep.groups, "ملت", false).map { listOf(it.name) + two(it) })
        assertEquals(cells(f, "noZero"), TrialBalanceRules.filterGroups(rep.groups, "", true).map { listOf(it.name) + two(it) })
        // «دارایی‌ها» گردش ۲٬۵۰۰٬۰۰۰ دارد پس با «بدون صفر» می‌ماند؛ ردیف تمام‌صفر پنجره پنهان می‌شود.
        val equity = rep.groups.first { it.group == "equity" }
        assertEquals(listOf("سرمایه اولیه (تراز افتتاحیه)"), TrialBalanceRules.filterRows(equity, "", true).map { it.name })
        val expense = rep.groups.first { it.group == "expense" }
        assertEquals(setOf(expense.children.first { it.name == "خوراک" }.id), TrialBalanceRules.autoExpanded(expense, "نان"))
        assertEquals(listOf("خوراک"), TrialBalanceRules.filterRows(expense, "نان", false).map { it.name })
        assertEquals(listOf(listOf("تمام اسناد", "امروز", "این هفته", "این ماه", "سال ۱۴۰۵", "بازه دستی")), listOf(web["chips"]!!.jsonArray.map { it.jsonPrimitive.content }))
        assertEquals(web["chips"]!!.jsonArray.map { it.jsonPrimitive.content }, TrialBalanceRules.chips(TODAY).map { it.second })
        // B6: از ۱۴۰۶ برچسب سال همان سال است (WebView ثابت «سال ۱۴۰۵»).
        assertEquals("سال ۱۴۰۶", TrialBalanceRules.chips("1406/01/05")[4].second)
    }

    @Test
    fun statementOverlaysMatchWebView() {
        val overlays = web["overlays"]!!.jsonObject
        for ((name, value) in overlays) {
            val o = value.jsonObject
            val account = accounts.first { it.name == name }
            val rows = TrialBalanceRules.statement(account, accounts, docs, docs.map { it.report.document })
            assertEquals(name, "ریز صورتحساب $name", s(o, "title"))
            assertEquals(name, "${TrialBalanceRules.ALL_LABEL} • ${ReportCalendar.fa(rows.size)} سند مالی", s(o, "sub"))
            val webRows = list(o, "rows")
            assertEquals(name, webRows.map { s(it, "title") }, rows.map { it.title })
            assertEquals(name, webRows.map { money(s(it, "amount")) }, rows.map { it.amount })
            assertEquals(name, webRows.map { it["badges"]!!.jsonArray.first().jsonPrimitive.content }, rows.map { r ->
                if (r.reversal) "اصلاحی / برگشت" else when (r.type) { "income" -> "درآمد"; "expense" -> "هزینه"; else -> "انتقال" }
            })
            assertEquals(name, webRows.map { s(it, "line").substringAfter("سند #").substringBefore("(") }, rows.map { ReportCalendar.fa(it.documentNumber ?: "") })
            // سند اصلاحی: «(عطف به سند #N)» پس از شماره‌اش = سند اصلی.
            assertEquals(name, webRows.map { s(it, "line").substringAfter("(عطف به سند #", "").substringBefore(")") }, rows.map { if (it.reversal) ReportCalendar.fa(it.reversalOf ?: "") else "" })
        }
    }

    /** B36: زیرحساب شخص در مانده‌ی والد هم هست؛ WebView آن را دو بار می‌شمارد. */
    @Test
    fun b36PersonsAreBuiltWithSubAccountsOnce() {
        val b36 = FamilyTrialTestData.b36
        val webMain = b36["main"]!!.jsonObject
        val webRep = report(period("all"), webView = true, a = FamilyTrialTestData.b36Accounts, d = FamilyTrialTestData.b36Docs)
        assertEquals(cells(webMain, "rows"), mainRows(webRep, true))
        assertEquals(cells(b36["modal"]!!.jsonObject, "rows"), webRep.groups.first { it.group == "person" }.children.map { listOf(it.name) + four(it) })
        val native = report(period("all"), a = FamilyTrialTestData.b36Accounts, d = FamilyTrialTestData.b36Docs)
        val persons = native.groups.first { it.group == "person" }
        assertEquals(1_800_000L, webRep.groups.first { it.group == "person" }.debitBalance)
        assertEquals(1_400_000L, persons.debitBalance)
        assertEquals(listOf("علی", "رضا", "همکاران"), persons.children.map { it.name })
        assertEquals(listOf("مهدی"), persons.children.last().children.map { it.name })
        assertEquals(400_000L, persons.children.last().debitBalance)
        assertNotEquals(webRep.debitBalance, native.debitBalance)
        // بی زیرحساب شخص Native = WebView.
        assertEquals(mainRows(report(period("all"), webView = true), true), mainRows(report(period("all")), true))
    }

    /** تصمیم ۴ قاعدهٔ ۴: سند با مبلغ غیرعددی ۰ شمرده می‌شود و ردیف/سرفصل پرچم می‌گیرد (WebView «ناعدد» و اختلاف ۰، B3). */
    @Test
    fun invalidAmountCountsZeroWithAFlag() {
        val base = docs.first { it.report.document.title == "دارو پدر" }
        val broken = base.copy(report = base.report.copy(document = base.report.document.copy(amount = null)))
        val rep = report(period("all"), d = docs.map { if (it === base) broken else it })
        val expense = rep.groups.first { it.group == "expense" }
        assertTrue(expense.invalidAmount)
        assertTrue(rep.invalidAmount)
        assertEquals(report(period("all")).groups.first { it.group == "expense" }.debitBalance - 300_000L, expense.debitBalance)
        assertTrue(expense.children.first { it.name == "پزشکی و دارو" }.invalidAmount)
    }
}
