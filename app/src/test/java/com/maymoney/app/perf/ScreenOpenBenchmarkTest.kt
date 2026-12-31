package com.maymoney.app.perf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.di.AppContainer
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.BackupRestoreChoice
import com.maymoney.app.domain.model.BackupRestoreMode
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.model.TransactionListEntry
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.ui.feature.accounts.AccountsViewModel
import com.maymoney.app.ui.feature.budgets.BudgetsViewModel
import com.maymoney.app.ui.feature.cheques.ChequesViewModel
import com.maymoney.app.ui.feature.home.HomeViewModel
import com.maymoney.app.ui.feature.loans.LoansViewModel
import com.maymoney.app.ui.feature.more.MoreViewModel
import com.maymoney.app.ui.feature.projects.ProjectFamilyViewModel
import com.maymoney.app.ui.feature.reports.BalancesViewModel
import com.maymoney.app.ui.feature.reports.ExpenseIncomeViewModel
import com.maymoney.app.ui.feature.reports.FamilyProjectViewModel
import com.maymoney.app.ui.feature.reports.FinancialSummaryViewModel
import com.maymoney.app.ui.feature.reports.ReportsViewModel
import com.maymoney.app.ui.feature.reports.StatementViewModel
import com.maymoney.app.ui.feature.reports.TrialBalanceViewModel
import com.maymoney.app.ui.feature.transactions.TransactionsViewModel
import com.maymoney.app.ui.state.BackgroundWork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.File
import java.time.LocalDate

/**
 * N25 (کارایی): سنجش باز شدن هر صفحه با ViewModel واقعی و پایگاه Room واقعی (Robolectric).
 *
 * «رشتهٔ اصلی» یک رشتهٔ تک‌کارهٔ ساختگی است ([FakeMainDispatcher]) که زمان هر کار را می‌شمارد؛ برای هر کنش ناوبری (همان تابعی که
 * میزبان پیش از تغییر صفحه صدا می‌زند) سه عدد ثبت می‌شود: **کل کار روی رشتهٔ اصلی**، **بلندترین تکهٔ پیوستهٔ رشتهٔ اصلی** (معیار
 * لرزش: هر تکهٔ > ۱۶ms یک قاب جاافتاده است) و **زمان تا آماده شدن محتوا**.
 *
 * - پیش‌فرض (CI): فقط دادهٔ ساختگی ×۱ با یک اجرا (آزمون دود مولد و مسیرها؛ هیچ ادعای زمانی).
 * - محلی: `PERF_SCALES=parmis,1,5,20 PERF_RUNS=3 PERF_OUT=/path/out.md` (و `PERF_PARMIS=/path/backup.json` برای پشتیبان واقعی مالک
 *   که **هرگز commit نمی‌شود**؛ این آزمون آن را فقط می‌خواند). `PERF_BACKGROUND=0` همان سنجش را بی رشتهٔ پس‌زمینه ([BackgroundWork])
 *   اجرا می‌کند (برای جدول «پیش از اصلاح» روی همان کد).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class ScreenOpenBenchmarkTest {
    private val main = FakeMainDispatcher()

    @After fun tearDown() {
        Dispatchers.resetMain()
        BackgroundWork.reset()
        main.close()
    }

    private val today = JalaliDate(1405, 10, 10)

    private class Row(val name: String) { val busy = ArrayList<Double>(); val block = ArrayList<Double>(); val ready = ArrayList<Double>() }

    @Test
    fun screenOpenTimings() {
        val scales = (System.getenv("PERF_SCALES") ?: "1").split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val runs = System.getenv("PERF_RUNS")?.toIntOrNull() ?: 1
        val background = System.getenv("PERF_BACKGROUND") != "0"
        Dispatchers.setMain(main)
        if (background) BackgroundWork.install() else BackgroundWork.reset()
        val ctx = RuntimeEnvironment.getApplication()
        val out = StringBuilder()
        out.appendLine("# N25 screen-open benchmark (background=${background}, runs=$runs, JVM ms)")
        for (scale in scales) {
            val (label, text) = if (scale == "parmis") {
                val f = File(System.getenv("PERF_PARMIS") ?: error("PERF_PARMIS not set"))
                "parmis" to f.readText()
            } else {
                val g = SyntheticLedgerGenerator(scale.toInt())
                val t = g.backupJson()
                "synthetic x$scale (${g.documentCount} docs)" to t
            }
            val rows = LinkedHashMap<String, Row>()
            for (run in 0..runs) { // اجرای ۰ گرم‌کردن است
                val dbName = "perf-$scale-$run.db"
                ctx.deleteDatabase(dbName)
                val c = AppContainer(ctx, dbName)
                val res = runBlocking { c.backupWriteRepository.restore(text, BackupRestoreChoice(BackupRestoreMode.REPLACE), BackupStamp(1_798_700_000_000L + run, "now", "1405/10/10", "s")) }
                check(res.ok) { "restore failed: ${res.message}" }
                val measured = measureAll(c)
                if (run > 0) for ((n, m) in measured) rows.getOrPut(n) { Row(n) }.apply { busy += m[0]; block += m[1]; ready += m[2] }
                ctx.deleteDatabase(dbName)
            }
            if (runs == 0) continue
            out.appendLine("\n## $label\n")
            out.appendLine("| screen / action | main-thread total | longest main block | time to content |")
            out.appendLine("|---|---:|---:|---:|")
            fun med(l: List<Double>) = l.sorted()[l.size / 2]
            for (r in rows.values) out.appendLine("| ${r.name} | ${"%.0f".format(med(r.busy))} | ${"%.0f".format(med(r.block))} | ${"%.0f".format(med(r.ready))} |")
        }
        println(out)
        System.getenv("PERF_OUT")?.let { File(it).writeText(out.toString()) }
    }

    /** کنش ⇒ [کل رشتهٔ اصلی، بلندترین تکه، زمان تا آماده]. */
    private fun measureAll(c: AppContainer): LinkedHashMap<String, DoubleArray> {
        val m = LinkedHashMap<String, DoubleArray>()
        fun <V : ViewModel> screen(name: String, forever: Int, create: () -> V, vararg actions: Pair<String, (V) -> Unit>): V {
            val (vm, initM) = measure(forever, null) { create() }
            m["$name — startup (init)"] = initM
            for ((a, f) in actions) m["$name — $a"] = measure(forever, vm) { f(vm); vm }.second
            return vm
        }
        screen("home", 1, {
            HomeViewModel(
                getHomeSummary = c.getHomeSummary, storedValues = c.storedValueRepository, userProfiles = c.userProfileRepository, today = { today },
                getHomeCards = c.getHomeCards, getTodayTransactions = c.getTodayTransactions, getCategoryBars = c.getCategoryBars, getCategoryDonut = c.getCategoryDonut,
                getQuickLists = c.getHomeQuickLists, getHomeBanks = c.getHomeBanks, getRecentTransactions = c.getRecentTransactions, localToday = { today },
                gregorianToday = { LocalDate.of(2026, 12, 31) }, editDisplay = c.editHomeDisplay, visibility = c.amountsVisibility, report = c.getBalancesReport,
                breakdown = c.getHomeBreakdown, exports = c.editExportedFiles, notifications = c.notificationCenter,
            )
        }, "open (refresh)" to { it.refresh() })
        // اجزای خانه (برای یافتن بخش سنگین؛ مستقیم، بی رشتهٔ اصلی).
        fun part(name: String, block: suspend () -> Unit) {
            val t0 = System.nanoTime(); runBlocking { block() }; val d = (System.nanoTime() - t0) / 1e6
            m["home part — $name"] = doubleArrayOf(d, d, d)
        }
        part("summary") { c.getHomeSummary(today.toStorageString()) }
        part("cards") { c.getHomeCards(LocalDate.of(2026, 12, 31)) }
        part("today") { c.getTodayTransactions(today.toStorageString()) }
        part("category bars") { c.getCategoryBars(com.maymoney.app.domain.model.CategoryPeriod.Days30, today, today) }
        part("category donut") { c.getCategoryDonut(com.maymoney.app.domain.model.CategoryPeriod.Days30, today) }
        part("quick lists") { c.getHomeQuickLists() }
        part("recent") { c.getRecentTransactions() }
        part("ledger: accounts()") { c.getBalancesReport.accounts() }
        part("ledger: account balances (SQL aggregates)") { c.getAccountBalances() }
        part("ledger: all statement documents") { c.getBalancesReport.documents() }
        screen("transactions", 2, {
            TransactionsViewModel(
                getTransactionList = c.getTransactionList, storedValues = c.storedValueRepository, localToday = { today }, getCard = c.getTransactionCard,
                editTransaction = c.editTransaction, correctionDocument = c.correctionDocument, visibility = c.amountsVisibility,
            )
        }, "open (refresh)" to { it.refresh() }, "search «ساختگی»" to { it.search("ساختگی") }, "filter expense" to { it.selectFilter(TransactionListFilter.Expense) })
        // صفحهٔ اول فهرست (Paging): همان بارگذاری‌ای که LazyColumn هنگام نمایش می‌خواهد.
        m["transactions — first page (30 rows)"] = measure(0, null) {
            object : ViewModel() {}.also { holder ->
                holder.viewModelScope.launch0 {
                    val idx = c.getTransactionList.index(TransactionListFilter.All, "")
                    c.getTransactionList.page(idx.entries.filterIsInstance<TransactionListEntry.Item>().take(30).map { it.position })
                }
            }
        }.second
        val busiest = runBlocking { c.getAccountBalances().filter { it.group == "bank" }.maxByOrNull { it.transactionCount } }
        screen("accounts (heads)", 0, {
            AccountsViewModel(pickerAccounts = c.getPickerAccounts, storedValues = c.storedValueRepository, editAccounts = c.editAccounts, bankLogos = c.bankLogoRepository)
        }, "open" to { it.open() }, "persons tab" to { it.selectTab("person") }, "search" to { it.search("ساختگی") })
        screen("more", 0, { MoreViewModel(getMorePage = c.getMorePage, storedValues = c.storedValueRepository, appVersion = { "1.0" }) }, "open (refresh)" to { it.refresh() })
        val reports = screen("reports simple/monthly", 0, {
            ReportsViewModel(
                getSimpleReport = c.getSimpleReport, storedValues = c.storedValueRepository, today = { today }, localToday = { today },
                getDrillDown = c.getReportDrillDown, getMode = c.getReportsMode, bankLogos = c.bankLogoRepository, editPreferences = c.editReportsPreferences,
            )
        }, "open" to { it.open() })
        val head = reports.state.value.rows.firstOrNull()?.name
        if (head != null) m["head statement (ریز سرفصل) — open"] = measure(0, reports) { reports.openDrill(head); reports }.second
        screen("financial summary", 0, { FinancialSummaryViewModel(getSummary = c.getFinancialSummary, storedValues = c.storedValueRepository, today = { today }, localToday = { today }) }, "open" to { it.open() })
        screen("expense/income report", 0, { ExpenseIncomeViewModel(getReport = c.getExpenseIncomeReport, storedValues = c.storedValueRepository, today = { today }, localToday = { today }, bankLogos = c.bankLogoRepository) }, "open" to { it.open() })
        screen("balances report", 0, { BalancesViewModel(getReport = c.getBalancesReport, storedValues = c.storedValueRepository, today = { today }, localToday = { today }, edit = c.editExportedFiles) }, "open" to { it.open() })
        screen("statement (account)", 0, {
            StatementViewModel(getReport = c.getBalancesReport, storedValues = c.storedValueRepository, today = { today }, edit = c.editExportedFiles, pickerAccounts = { c.getPickerAccounts() })
        }, "open" to { it.open() }, "pick busiest bank" to { vm -> busiest?.accountId?.let { vm.pickAccount(it.text) } }, "period all" to { it.selectPeriod("all") })
        screen("trial balance", 0, { TrialBalanceViewModel(getReport = c.getBalancesReport, storedValues = c.storedValueRepository, today = { today }, localToday = { today }, edit = c.editExportedFiles) }, "open" to { it.open() })
        screen("family/project report", 0, { FamilyProjectViewModel(getReport = c.getFamilyProjectReport, storedValues = c.storedValueRepository, localToday = { today }) }, "open" to { it.open() })
        screen("cheques", 0, {
            ChequesViewModel(getChequePage = c.getChequePage, storedValues = c.storedValueRepository, editCheques = c.editCheques, pickerAccounts = { c.getPickerAccounts() }, today = { today.toStorageString() })
        }, "open (refresh)" to { it.refresh() })
        screen("loans", 0, {
            LoansViewModel(getLoanPage = c.getLoanPage, storedValues = c.storedValueRepository, editLoans = c.editLoans, pickerAccounts = { c.getPickerAccounts() }, today = { today.toStorageString() })
        }, "open" to { it.open() })
        screen("budgets", 0, {
            BudgetsViewModel(getBudgetPage = c.getBudgetPage, storedValues = c.storedValueRepository, today = { today.toStorageString() }, editBudget = c.editBudget, pickerAccounts = { c.getPickerAccounts() })
        }, "open (refresh)" to { it.refresh() })
        screen("projects/family", 0, { ProjectFamilyViewModel(getPage = c.getProjectFamilyPage, storedValues = c.storedValueRepository, edit = c.editProjectFamily) }, "open" to { it.open() })
        return m
    }

    /**
     * [action] روی رشتهٔ اصلی اجرا می‌شود؛ سپس تا وقتی کار فعالی در `viewModelScope` (جز [forever] جمع‌کنندهٔ همیشگی) و صف رشتهٔ اصلی خالی
     * نشده صبر می‌کند.
     */
    private fun <V : ViewModel> measure(forever: Int, existing: V?, action: () -> V): Pair<V, DoubleArray> {
        main.resetStats()
        val t0 = System.nanoTime()
        val vm = main.run(action)
        val job = main.run { vm.viewModelScope.coroutineContext[Job]!! }
        var stable = 0
        val deadline = System.nanoTime() + 20_000_000_000L
        while (stable < 3) {
            Thread.sleep(1)
            val active = job.children.count { it.isActive }
            if (active <= forever && main.idle()) stable++ else stable = 0
            check(System.nanoTime() < deadline) { "did not settle: ${vm::class.simpleName} active=$active idle=${main.idle()} children=${job.children.filter { it.isActive }.toList()}" }
        }
        val ready = (System.nanoTime() - t0) / 1e6 - 3.0 // سه بررسی پایانی ~۱ms
        return vm to doubleArrayOf(main.busyMs(), main.longestMs(), maxOf(ready, main.busyMs()))
    }

    private fun kotlinx.coroutines.CoroutineScope.launch0(block: suspend () -> Unit) {
        launch { block() }
    }
}
