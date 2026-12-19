package com.maymoney.app.reports

import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.usecase.reports.advanced.FamilyProjectRules
import com.maymoney.app.domain.usecase.reports.advanced.FamilyProjectRules.FAMILY
import com.maymoney.app.domain.usecase.reports.advanced.FamilyProjectRules.PROJECT
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.FamilyTrialTestData.docs
import com.maymoney.app.reports.FamilyTrialTestData.list
import com.maymoney.app.reports.FamilyTrialTestData.money
import com.maymoney.app.reports.FamilyTrialTestData.refund
import com.maymoney.app.reports.FamilyTrialTestData.s
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «اعضای خانواده و پروژه‌ها» (لایهٔ 109) در برابر اجرای واقعی WebView (`family-trial-reference.json`): نام‌ها، شمار اسناد، KPIها،
 * نمودار و جزئیات؛ رفتار WebView با [FamilyProjectRules.webViewTotals]/[FamilyProjectRules.webViewRows] دقیقاً بازتولید می‌شود و
 * Native قاعدهٔ همهٔ گزارش‌ها را می‌گیرد (تصمیم ۴، B4/B9)، عضویت فقط با فیلد صریح (B10).
 */
class FamilyProjectRulesTest {
    private fun view(type: String): JsonObject = FamilyTrialTestData.family[type]!!.jsonObject

    private fun stored(type: String) = if (type == PROJECT) FamilyTrialTestData.projects else FamilyTrialTestData.familyMembers

    private fun entries(type: String) = FamilyProjectRules.entries(type, FamilyProjectRules.names(type, stored(type), docs), docs, accounts, refund)

    @Test
    fun namesCountsAndWebViewTotalsMatchTheReference() {
        for (type in listOf(PROJECT, FAMILY)) {
            val web = view(type)
            val items = list(web, "items")
            val names = FamilyProjectRules.names(type, stored(type), docs)
            assertEquals(type, items.map { s(it, "name") }, names)
            val native = entries(type)
            assertEquals(type, items.map { money(s(it, "count")).toInt() }, native.map { it.documents.size })
            // رفتار WebView (مبلغ خام با type، فقط bounced کنار) دقیقاً همان اعداد مرجع.
            assertEquals(type, items.map { money(s(it, "income")) to money(s(it, "expense")) }, names.map { FamilyProjectRules.webViewTotals(it, type, docs) })
            val kpis = list(web, "kpis")
            assertEquals(money(s(kpis[3], "value")).toInt(), native.sumOf { it.documents.size })
            assertEquals(type, s(web, "badge"), "${com.maymoney.app.domain.usecase.reports.ReportCalendar.fa(native.count { it.documents.isNotEmpty() })} مورد دارای گردش")
        }
    }

    /** تصمیم ۴ (B4/B9): چک لغوشده فقط کارمزد، چک مسترد ۰؛ WebView اصل چک را کامل می‌شمارد. */
    @Test
    fun nativeTotalsFollowTheReportRule() {
        val projects = entries(PROJECT).associateBy { it.name }
        assertEquals(6_000_000L, projects.getValue("بازسازی").income)
        assertEquals(4_001_000L, projects.getValue("بازسازی").expense) // WebView ۵٬۵۰۱٬۰۰۰ (چک لغوشدهٔ ۱٬۵۰۰٬۰۰۰ کامل)
        assertEquals(1_999_000L, projects.getValue("بازسازی").net)
        assertEquals(5_501_000L, FamilyProjectRules.webViewTotals("بازسازی", PROJECT, docs).second)
        val family = entries(FAMILY).associateBy { it.name }
        assertEquals(4_001_000L, family.getValue("سارا").expense) // WebView ۵٬۵۰۱٬۰۰۰
        assertEquals(300_000L, family.getValue("پدر").expense) // WebView ۱٬۱۰۰٬۰۰۰ (چک مسترد ۸۰۰٬۰۰۰ کامل)
        assertEquals(4_301_000L, family.values.sumOf { it.expense }) // WebView ۶٬۶۰۱٬۰۰۰
        assertEquals(0L, family.values.sumOf { it.income })
        // «N سند مرتبط» = همهٔ اسناد دارای فیلد، حتی چک لغوشده/مسترد.
        assertEquals(listOf(0, 2, 2), entries(FAMILY).map { it.documents.size })
    }

    /** B10: «کلاس سارا» با یادداشت «برای سارا» و بی فیلد familyMember شمرده نمی‌شود. */
    @Test
    fun membershipIsTheExplicitFieldOnly() {
        val sara = entries(FAMILY).first { it.name == "سارا" }
        assertFalse(sara.documents.any { it.report.document.title == "کلاس سارا" })
        assertTrue(docs.any { it.report.document.title == "کلاس سارا" && it.notes == "برای سارا" })
        // trim + حروف کوچک + فاصله‌های تکراری.
        val doc = docs.first { it.report.document.title == "دارو پدر" }
        assertTrue(FamilyProjectRules.matches(doc.copy(familyMember = "  پدر "), "پدر", FAMILY))
        assertEquals(listOf("A b", "c"), FamilyProjectRules.unique(listOf(" A  b ", "a B", null, "", "c")))
    }

    @Test
    fun chartMatchesWebViewAndSkipsNonPositiveShares() {
        for (type in listOf(PROJECT, FAMILY)) {
            val web = list(view(type), "chart")
            val webEntries = FamilyProjectRules.names(type, stored(type), docs).map { n ->
                val (i, x) = FamilyProjectRules.webViewTotals(n, type, docs)
                com.maymoney.app.domain.model.FamilyProjectEntry(n, emptyList(), i, x, false)
            }
            val chart = FamilyProjectRules.chart(webEntries)
            assertEquals(type, web.map { s(it, "name") }, chart.map { it.name })
            assertEquals(type, web.map { money(s(it, "value")) }, chart.map { it.movement })
            fun pct(v: Double) = if (v == v.toLong().toDouble()) "${v.toLong()}%" else "$v%"
            assertEquals(type, web.map { listOf(s(it, "total"), s(it, "income"), s(it, "expense")) }, chart.map { listOf(pct(it.totalShare), pct(it.incomeShare), pct(it.expenseShare)) })
        }
        // Native: نسبت‌ها از اعداد تصمیم ۴ (پدر ۳۰۰٬۰۰۰ از ۴٬۰۰۱٬۰۰۰ = ۷٫۵٪)؛ سهم منفی رسم نمی‌شود.
        val native = FamilyProjectRules.chart(entries(FAMILY))
        assertEquals(listOf("سارا", "پدر"), native.map { it.name })
        assertEquals(7.5, native[1].totalShare, 0.0)
        val negative = com.maymoney.app.domain.model.FamilyProjectEntry("x", emptyList(), -100, 300, false)
        assertEquals(0.0, FamilyProjectRules.chart(listOf(negative)).single().incomeShare, 0.0)
        assertTrue(FamilyProjectRules.chart(listOf(negative.copy(expense = -5))).isEmpty())
    }

    @Test
    fun detailRowsMatchWebViewAndShowTheCountedAmount() {
        for (type in listOf(PROJECT, FAMILY)) {
            val details = view(type)["details"]!!.jsonObject
            for (entry in entries(type)) {
                val web = details[entry.name]!!.jsonObject
                assertEquals("${com.maymoney.app.domain.usecase.reports.ReportCalendar.fa(entry.documents.size)} سند", s(web, "count"))
                val rows = list(web, "rows")
                val webView = FamilyProjectRules.webViewRows(entry)
                assertEquals(entry.name, rows.map { s(it, "line").substringAfter(" · ") }, webView.map { it.title })
                assertEquals(entry.name, rows.map { s(it, "amount").substringBefore(" ") }, webView.map { it.sign })
                assertEquals(entry.name, rows.map { money(s(it, "amount").substringAfter(" ")) }, webView.map { it.amount })
                if (rows.isEmpty()) assertEquals("برای این مورد سندی ثبت نشده است.", s(web, "empty"))
            }
        }
        val rebuild = entries(PROJECT).first { it.name == "بازسازی" }
        assertEquals(listOf("−" to 4_000_000L, "+" to 6_000_000L, "−" to 1_000L), FamilyProjectRules.rows(rebuild, accounts, refund).map { it.sign to it.amount })
        val father = entries(FAMILY).first { it.name == "پدر" }
        assertEquals(listOf("−" to 300_000L, "−" to 0L), FamilyProjectRules.rows(father, accounts, refund).map { it.sign to it.amount })
    }

    /** تصمیم ۴ قاعدهٔ ۴/۷: مبلغ غیرعددی ۰ با پرچم؛ انتقال بی اثر ⇄ با مبلغ خامش. */
    @Test
    fun invalidAmountsCountZeroAndTransfersAreNeutral() {
        val base = docs.first { it.report.document.title == "مصالح" }
        val broken = base.copy(report = base.report.copy(document = base.report.document.copy(amount = null)))
        val transfer = docs.first { it.report.document.title == "قرض به رضا" }.copy(project = "بازسازی")
        val list: List<StatementDocument> = listOf(broken, transfer)
        val entry = FamilyProjectRules.entry("بازسازی", PROJECT, list, accounts, refund)
        assertEquals(0L, entry.expense)
        assertTrue(entry.invalidAmount)
        val rows = FamilyProjectRules.rows(entry, accounts, refund)
        assertEquals(listOf("−" to 0L, "⇄" to 3_000_000L), rows.map { it.sign to it.amount })
        assertEquals(listOf(true, false), rows.map { it.invalidAmount })
    }
}
