package com.maymoney.app.exports

import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.model.StatementExportTotals
import com.maymoney.app.domain.usecase.exports.StatementExportRules
import com.maymoney.app.domain.usecase.reports.advanced.StatementRules
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.BalancesStatementTestData.TODAY
import com.maymoney.app.reports.BalancesStatementTestData.statementDocs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «PDF / اشتراک» صورتحساب تمام‌صفحهٔ خانه (`A9` ⇒ `__hesabnoShareOrExportStatement(t.name, T, z, {totalDebit: k, totalCredit: S,
 * finalBalance: _})`): همان خروجی C-9b با ردیف‌های همان صفحه به همان چیدمان و جمع‌های سطر جمع گردش.
 */
class HomeStatementExportTest {
    private val stamp = ExportStamp(1_765_000_000_000L, "۱۴۰۵/۰۹/۱۹ ۱۱:۰۰", TODAY, null)

    private fun report(name: String) = StatementRules.report(
        StatementRules.accountSelection(accounts.first { it.name == name }), statementDocs, accounts, StatementRules.period("all", TODAY),
    )

    @Test
    fun homeStatementShareIsTheC9bShareOfTheVisibleRowsInPageOrder() {
        val r = report("ملت")
        assertTrue(r.rows.size >= 2)
        for (desc in listOf(true, false)) {
            val out = StatementExportRules.accountStatementShare("ملت", r, desc, stamp)
            val expected = StatementExportRules.share(
                "ملت", StatementExportRules.items(StatementRules.visible(r.rows, "", desc)),
                StatementExportTotals(r.totalDebits, r.totalCredits, r.closing), stamp,
            )
            assertEquals(expected.summary, out.summary)
            assertEquals(String(expected.file.bytes), String(out.file.bytes))
            assertEquals(expected.file.record, out.file.record)
        }
        val desc = StatementExportRules.accountStatementShare("ملت", r, true, stamp)
        val asc = StatementExportRules.accountStatementShare("ملت", r, false, stamp)
        // «جدید به قدیم» و «قدیم به جدید» دو چیدمان مخالف همان ردیف‌ها (پنج قلم نخست خلاصه).
        assertTrue(desc.summary != asc.summary)
    }

    @Test
    fun fileNameRecordAndSummaryTotalsFollowWDollar() {
        val r = report("ملت")
        val out = StatementExportRules.accountStatementShare("ملت", r, true, stamp)
        assertEquals("صورتحساب_ملت_1405-09-19.pdf.html", out.file.filename)
        assertEquals("صورتحساب ملت (PDF)", out.file.record.title)
        assertEquals("statement", out.file.record.reportType)
        val lines = out.summary.lines()
        assertEquals("📊 صورتحساب: ملت", lines[0])
        assertEquals("➕ جمع بدهکار/ورودی: ${StatementExportRules.money(r.totalDebits.takeIf { it != 0L } ?: 0L, null, true)} ریال", lines[2])
        assertEquals("➖ جمع بستانکار/خروجی: ${StatementExportRules.money(r.totalCredits.takeIf { it != 0L } ?: 0L, null, true)} ریال", lines[3])
        assertEquals("💰 مانده نهایی: ${StatementExportRules.money(r.closing.takeIf { it != 0L } ?: 0L, null, true)} ریال", lines[4])
        assertEquals(6 + minOf(5, r.rows.size), lines.size)
    }
}
