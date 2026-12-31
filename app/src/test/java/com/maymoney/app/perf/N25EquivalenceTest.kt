package com.maymoney.app.perf

import com.maymoney.app.di.AppContainer
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BackupRestoreChoice
import com.maymoney.app.domain.model.BackupRestoreMode
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.usecase.ledger.AccountContext
import com.maymoney.app.domain.usecase.ledger.AccountTree
import com.maymoney.app.domain.usecase.ledger.JsText
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import com.maymoney.app.domain.usecase.reports.advanced.BalancesRules
import com.maymoney.app.domain.usecase.reports.advanced.ExpenseIncomeRules
import com.maymoney.app.domain.usecase.reports.advanced.TrialBalanceRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/**
 * N25 (B204/B205): اصلاح‌های کارایی خروجی حسابداری را عوض نمی‌کنند. روی دادهٔ ساختگی ×۱ ([SyntheticLedgerGenerator]، بی دادهٔ واقعی):
 *
 * - مانده‌های اولیهٔ [AccountContext.buildAll] (نقشه‌ای) = همان حلقهٔ n² پیشین (این‌جا بازسازی شده)؛
 * - [ExpenseIncomeRules.report] (سهم‌های پیش‌ساخته + نمایهٔ سرفصل) = تفکیک‌ها، تفصیلی‌ها و روزهای مسیر خطی پیشین؛
 * - ترازنامه، مانده‌ها و دفترکل با هر بازه همان عددها (مقایسهٔ دو بار ساختن و جمع‌ها با دفترکل SQL).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class N25EquivalenceTest {
    private fun container(): AppContainer {
        val ctx = RuntimeEnvironment.getApplication()
        ctx.deleteDatabase("n25-eq.db")
        val c = AppContainer(ctx, "n25-eq.db")
        val text = SyntheticLedgerGenerator(1).backupJson()
        val res = runBlocking { c.backupWriteRepository.restore(text, BackupRestoreChoice(BackupRestoreMode.REPLACE), BackupStamp(1L, "now", "1405/10/10", "s")) }
        check(res.ok) { "restore failed: ${res.message}" }
        return c
    }

    /** حلقهٔ پیشین `buildAll` (پیش از N25) برای مانده‌ی اولیهٔ هر حساب. */
    private fun legacyInitial(accounts: List<Account>): List<Long> {
        val tree = AccountTree(accounts)
        return accounts.map { account ->
            val names = tree.descendantsById[account.id] ?: setOf(JsText.nameKey(account.name))
            val keys = tree.keysOf(account, names)
            var initial = 0L
            for (item in accounts) {
                val itemId = item.id?.text?.takeIf { tree.linkById.containsKey(it) }
                val inTree = if (itemId != null) itemId in keys.ids else names.contains(JsText.nameKey(item.name))
                if (item.id == account.id || inTree) initial += item.initialBalance ?: 0L
            }
            initial
        }
    }

    @Test
    fun initialBalancesMatchLegacyLoop() {
        val c = container()
        val accounts = runBlocking { c.getBalancesReport.accounts() }
        assertTrue(accounts.size > 200)
        assertEquals(legacyInitial(accounts), AccountContext.buildAll(accounts).map { it.initialBalance })
        // سرفصل‌های هم‌نام و بی شناسه هم (مسیر «نام»).
        val dup = accounts + accounts.take(5).map { it.copy(id = null, initialBalance = 7L) }
        assertEquals(legacyInitial(dup), AccountContext.buildAll(dup).map { it.initialBalance })
    }

    @Test
    fun expenseIncomeReportMatchesUnindexedPath() {
        val c = container()
        val accounts = runBlocking { c.getBalancesReport.accounts() }
        for (monthIndex in listOf(3, 7, 9)) {
            val m = ExpenseIncomeRules.month(1405, monthIndex)
            val r = runBlocking { c.getExpenseIncomeReport(m) }
            val prev = ExpenseIncomeRules.shift(m, -1)
            val next = ExpenseIncomeRules.shift(m, 1)
            val docs = runBlocking { c.reportsAdvancedRepository.documentsBetween("${prev.key}/01", "${next.key}/31") }
            val monthDocs = docs.filter { ExpenseIncomeRules.inMonth(it.document, m) }
            val ledger = monthDocs.map { it.document }
            val splitter = TransactionSplitter(accounts)
            val extra = ExpenseIncomeRules.AccountText { a, k -> com.maymoney.app.data.mapper.AccountExtraFields.text(a, k) }
            val refund: (String) -> String? = { null }
            // مسیر پیشین: هر تفکیک بی سهم پیش‌ساخته و بیرون از نمایه (پیمایش خطی سرفصل‌ها).
            val expense = ExpenseIncomeRules.breakdown(ledger, splitter, true, refund, accounts, null, extra)
            val income = ExpenseIncomeRules.breakdown(ledger, splitter, false, refund, accounts, null, extra)
            assertEquals(expense.rows.map { it.name to it.amount }, r.expense.rows.map { it.name to it.amount })
            assertEquals(income.rows.map { it.name to it.amount }, r.income.rows.map { it.name to it.amount })
            assertEquals(expense.total, r.expense.total)
            assertTrue(r.expense.rows.isNotEmpty())
            for (row in expense.rows) {
                val d = ExpenseIncomeRules.breakdown(ledger, splitter, true, refund, accounts, row.name, extra)
                assertEquals(d.rows.map { Triple(it.name, it.amount, it.picture) }, r.drills.getValue("expense:${row.name}").rows.map { Triple(it.name, it.amount, it.picture) })
            }
            for (row in income.rows) {
                val d = ExpenseIncomeRules.breakdown(ledger, splitter, false, refund, accounts, row.name, extra)
                assertEquals(d.rows.map { it.name to it.amount }, r.drills.getValue("income:${row.name}").rows.map { it.name to it.amount })
            }
            val logoKeys = runBlocking { c.bankLogoRepository.keys() }
            val days = ExpenseIncomeRules.days(monthDocs, docs.map { it.document }, splitter, refund, accounts, extra, logoKeys)
            assertEquals(days, r.days)
        }
    }

    @Test
    fun trialBalanceAndBalancesStableAndMatchSqlLedger() {
        val c = container()
        val accounts = runBlocking { c.getBalancesReport.accounts() }
        val docs = runBlocking { c.getBalancesReport.documents() }
        val loans = runBlocking { c.getBalancesReport.loans() }
        val installments = runBlocking { c.getBalancesReport.installments() }
        // دفترکل خالص (اسناد کامل) = مسیر تجمیعی SQL صفحهٔ خانه/حساب‌ها.
        val pure = LedgerBalanceCalculator.balancesForAll(accounts, docs.map { it.report.document })
        val sql = runBlocking { c.getAccountBalances() }
        assertEquals(pure.map { it.balance }, sql.map { it.balance })
        assertEquals(pure.map { it.totalDebits to it.totalCredits }, sql.map { it.totalDebits to it.totalCredits })
        for (kind in listOf("all", "month", "year")) {
            val range = TrialBalanceRules.period(kind, "1405/10/10")
            val a = TrialBalanceRules.report(accounts, docs, loans, installments, range)
            val b = TrialBalanceRules.report(accounts, docs, loans, installments, range)
            assertEquals(a, b)
            assertEquals(kotlin.math.abs(a.debitBalance - a.creditBalance), a.difference)
            val bal = BalancesRules.balances(accounts, docs.map { it.report.document }, BalancesRules.period(kind, "1405/10/10"))
            assertEquals(accounts.size, bal.size)
        }
    }
}
