package com.maymoney.app.reports

import com.maymoney.app.domain.model.ReportDrillDown
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.reports.ReportDrillDownListRules
import com.maymoney.app.domain.usecase.reports.ReportDrillDownRules
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.AdvancedReportsTestData.documents
import com.maymoney.app.reports.AdvancedReportsTestData.fixture
import com.maymoney.app.reports.AdvancedReportsTestData.obj
import com.maymoney.app.reports.AdvancedReportsTestData.refundSource
import com.maymoney.app.reports.AdvancedReportsTestData.strings
import com.maymoney.app.reports.AdvancedReportsTestData.today
import com.maymoney.app.reports.AdvancedReportsTestData.transactions
import com.maymoney.app.reports.AdvancedReportsTestData.transactionsWithInvalid
import kotlinx.serialization.json.jsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * متن ردیف‌های «تراکنش‌های «X»» (لایه‌های 121/139) در برابر اجرای واقعی WebView (`drillDowns` مرجع بند ۹): نام حساب، شکلک نشان
 * و توضیح؛ و اصلاح B16 (Native کل عنوان سند را نشان می‌دهد، WebView فقط رقم‌های آن را).
 */
class ReportDrillDownListRulesTest {
    private fun settings(state: Map<String, String>): SimpleReportSettings =
        ReportDrillDownRules.initial(ReportPeriodRules.initial(today) { key -> state[key.removePrefix("hesabno:simpleReports_")] })

    private val m09 = mapOf("periodType" to "monthly", "year" to "1405", "month" to "9", "activeTab" to "expense", "chartMode" to "compare", "breakdownView" to "list")

    private fun drill(name: String, s: SimpleReportSettings, items: List<Transaction> = transactions): ReportDrillDown =
        ReportDrillDownRules.drillDown(name, s, ReportPeriodRules.period(s, today), documents(items), accounts, today, refundSource(items))

    /** سطرهای WebView: [روز هفته، روز، ماه، سال]? + [شکلک یا "" برای لوگو، حساب، مبلغ، ‹، توضیح?]. */
    private fun webRows(scenario: String): List<List<String>> =
        obj(obj(obj(fixture["drillDowns"])[scenario])["open"])["rows"]!!.jsonArray.map { strings(it) }
            .map { r -> if (r.isNotEmpty() && r[0].endsWith("،")) r.drop(4) else r }
            // ردیف با لوگوی بانک شکلک ندارد: «‹» دومین پس از نام و مبلغ است.
            .map { r -> if (r.indexOf("‹") == 2) listOf("") + r else r }

    private fun check(name: String, d: ReportDrillDown, web: List<List<String>>) {
        assertEquals("$name rows", web.size, d.rows.size)
        d.rows.zip(web).forEach { (row, w) ->
            val doc = row.source.document
            val bank = ReportDrillDownListRules.bankLabel(doc)
            assertEquals("$name bank", w[1], bank)
            val mark = ReportDrillDownListRules.mark(bank, accounts)
            // شکلک فقط وقتی WebView لوگو ندارد (متن خالی یعنی تصویر لوگو).
            if (w[0].isNotEmpty() && w[0] != bank) assertEquals("$name glyph", w[0], mark.glyph)
            val webDescription = w.getOrNull(4).orEmpty()
            assertEquals("$name WebView description", webDescription, ReportDrillDownListRules.webViewDescription(doc, name, bank))
            val title = doc.title.orEmpty()
            // B16: Native کل عنوان را نشان می‌دهد.
            assertEquals("$name description", if (webDescription.isEmpty()) "" else title, ReportDrillDownListRules.description(doc, name, bank))
        }
    }

    @Test
    fun rowsMatchTheWebViewLayersExceptTheFullTitle() {
        check("خوراک", drill("خوراک", settings(m09)), webRows("expenseFood"))
        check("حقوق", drill("حقوق", settings(m09 + ("activeTab" to "income"))), webRows("incomeSalary"))
        check("خوراک", drill("خوراک", settings(m09), transactionsWithInvalid), webRows("invalidAmount"))
    }

    @Test
    fun b16DescriptionKeepsTheWholeTitle() {
        val d = drill("خوراک", settings(m09))
        val titles = d.rows.map { ReportDrillDownListRules.description(it.source.document, "خوراک", ReportDrillDownListRules.bankLabel(it.source.document)) }
        assertEquals(listOf("سند 29", "سند 20", "سند 11"), titles)
        val web = d.rows.map { ReportDrillDownListRules.webViewDescription(it.source.document, "خوراک", ReportDrillDownListRules.bankLabel(it.source.document)) }
        assertEquals(listOf("29", "20", "11"), web)
    }

    @Test
    fun accountMarkFollowsScript139() {
        assertEquals("💵", ReportDrillDownListRules.glyph("صندوق", null))
        assertEquals("💵", ReportDrillDownListRules.glyph(ReportDrillDownListRules.NO_ACCOUNT, null))
        assertEquals("🏦", ReportDrillDownListRules.glyph("بانک ناشناخته", null))
        val melat = ReportDrillDownListRules.mark("ملت", accounts)
        assertEquals("ملت", melat.logoCandidates.first())
        assertEquals(listOf("تجارت الکترونیک پارسیان", "تجارت الکترونیک", "تجارت"), ReportDrillDownListRules.logoCandidates("بانک تجارت الکترونیک پارسیان (تاپ)", null))
        assertTrue(ReportDrillDownListRules.logoCandidates("", null).isEmpty())
    }
}
