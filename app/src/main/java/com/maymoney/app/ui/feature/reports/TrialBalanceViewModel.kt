package com.maymoney.app.ui.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.NumberFormatPreference
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.model.TrialExportRow
import com.maymoney.app.domain.model.TrialExportTotals
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.model.TrialBalanceRow
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.GetBalancesReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.TrialBalanceRules
import com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase
import com.maymoney.app.domain.usecase.exports.ExportFileRules
import com.maymoney.app.domain.usecase.exports.TrialBalanceExportRules
import com.maymoney.app.ui.feature.exported.ExportClock
import com.maymoney.app.ui.feature.exported.ExportMoment
import com.maymoney.app.ui.feature.home.HomeFormatter
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.maymoney.app.ui.state.BackgroundWork
import com.maymoney.app.domain.model.AdvancedPeriodRange
import com.maymoney.app.domain.model.TrialBalanceReport

/**
 * «ترازنامه آزمایشی استاندارد» (`tq`، بند 9-6)، فقط-خواندنی. هر ورود مثل WebView از نو است (۲ ستونه، «تمام اسناد»)؛ ستون‌ها، بازه،
 * جست‌وجو، «بدون صفر»، پنجرهٔ سرفصل (ردیف باز، جست‌وجو و «بدون صفر» خودش که از جدول اصلی می‌آید) و ریز صورتحساب فقط در حافظه‌اند.
 * «بازه دستی» (تقویم) و لمس سند فقط ثبت می‌شوند. فاز C (C-9b): خروجی اکسل/PDF (`q$`/`Y$`) روی برگ‌های کل درخت همان بازه (`F`) و
 * جمع‌های Native: رکورد در `hesabno:exported_files` پایگاه پیش‌نمایش ([edit]) و فایل در [TrialBalanceUiState.download]؛ بی [edit] فقط ثبت. اصلاح‌های Native: هفته B7، برچسب سال B6، اشخاص با
 * زیرحساب B36، وام‌ها تا پایان بازه B37 (تأیید مالک).
 */
class TrialBalanceViewModel(
    private val getReport: GetBalancesReportUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
    private val localToday: () -> JalaliDate = today,
    private val edit: EditExportedFilesUseCase? = null,
    private val clock: () -> ExportMoment = ExportClock::now,
) : ViewModel() {
    private val _state = MutableStateFlow(TrialBalanceUiState())
    val state: StateFlow<TrialBalanceUiState> = _state.asStateFlow()

    val unwired = mutableListOf<ReportsUnwiredAction>()

    /** حالت حافظه‌ای صفحه (یک پارامتر به‌جای ده‌ها، درس 9-3). */
    class View {
        var four = false
        var kind = "all"
        var search = ""
        var noZero = false
        var sheet = false
        var group: String? = null
        var groupSearch = ""
        var groupNoZero = false
        var expanded: Set<String> = emptySet()
        var statement: String? = null

        /** N25: عکس فوری برای محاسبه در پس‌زمینه (کنش‌های بعدی [View] اصلی را عوض می‌کنند). */
        fun snapshot(): View = View().also {
            it.four = four; it.kind = kind; it.search = search; it.noZero = noZero; it.sheet = sheet; it.group = group
            it.groupSearch = groupSearch; it.groupNoZero = groupNoZero; it.expanded = expanded; it.statement = statement
        }
    }

    private var view = View()
    private var display = HomeSettings()
    private var data: Data? = null
    private var job: Job? = null

    /**
     * N25 (B205): گزارش کامل ترازنامه برای (داده، بازه) یک بار ساخته می‌شود؛ پیش‌تر هر کنش (جست‌وجوی هر حرف، باز کردن ردیف، بستن
     * برگه) همهٔ اسناد را از نو می‌پیمود.
     */
    @Volatile private var cached: Triple<Data, AdvancedPeriodRange, TrialBalanceReport>? = null

    private fun reportFor(d: Data, range: AdvancedPeriodRange): TrialBalanceReport {
        cached?.let { (cd, cr, r) -> if (cd === d && cr == range) return r }
        return TrialBalanceRules.report(d.accounts, d.docs, d.loans, d.installments, range).also { cached = Triple(d, range, it) }
    }

    class Data(val accounts: List<Account>, val docs: List<StatementDocument>, val loans: List<Loan>, val installments: List<Installment>)

    /** فاز C (C-1): پس از ذخیره یا حذف سند از فرم Native، داده از نو خوانده می‌شود و وضعیت نمایش (بازه، زبانه، ریز) می‌ماند. */
    fun reloadData() {
        data = null
        render()
    }

    fun open() {
        view = View()
        data = null
        render(reloadDisplay = true)
    }

    fun setFourColumns(four: Boolean) { view.four = four; render() }

    fun setSearch(value: String) { view.search = value; render() }

    fun toggleNoZero() { view.noZero = !view.noZero; render() }

    fun openPeriodSheet() { view.sheet = true; render() }

    fun closePeriodSheet() { view.sheet = false; render() }

    /** گزینهٔ برگهٔ بازه؛ «بازه دستی» (تقویم `ul`) در فاز A فقط ثبت می‌شود. */
    fun selectPeriod(value: String) {
        view.sheet = false
        if (value == "custom") unwired += ReportsUnwiredAction.ADVANCED_REPORT else view.kind = value
        render()
    }

    /** لمس سرفصل: با ردیف پنجره را باز می‌کند (`g(ie), y(""), _(m), k({})`)؛ «بدون صفر» از جدول اصلی می‌آید. */
    fun openGroup(id: String) {
        view.group = id
        view.groupSearch = ""
        view.groupNoZero = view.noZero
        view.expanded = emptySet()
        render()
    }

    fun closeGroup() { view.group = null; render() }

    /** جست‌وجوی پنجره؛ ردیفی که زیرحساب منطبق دارد خودکار باز می‌شود (`useEffect` روی `N`). */
    fun setGroupSearch(value: String) {
        view.groupSearch = value
        val group = data?.let { d -> cached?.takeIf { it.first === d && it.second == TrialBalanceRules.period(view.kind, today().toStorageString()) }?.third?.groups?.firstOrNull { g -> g.id == view.group } }
        if (group != null) view.expanded = view.expanded + TrialBalanceRules.autoExpanded(group, value)
        render()
    }

    fun toggleGroupNoZero() { view.groupNoZero = !view.groupNoZero; render() }

    /** ردیف بازشدنی: فقط یکی باز (`k(Y => Y[R] ? {} : {[R]: !0})`). */
    fun toggleRow(id: String) {
        view.expanded = if (id in view.expanded) emptySet() else setOf(id)
        render()
    }

    fun openStatement(accountId: String) { view.statement = accountId; render() }

    fun closeStatement() { view.statement = null; render() }

    fun export() = exportExcel()

    /** «خروجی اکسل (Excel)» (`H` ⇒ `q$`). */
    fun exportExcel() = exportFile { rows, totals, stamp -> TrialBalanceExportRules.excel(rows, totals, stamp) }

    /** «خروجی PDF» (`ke` ⇒ `Y$`). */
    fun exportPdf() = exportFile { rows, totals, stamp -> TrialBalanceExportRules.pdf(rows, totals, stamp) }

    /** میزبان فایل را ذخیره کرد (یا نتوانست). */
    fun consumeDownload() { _state.value = _state.value.copy(download = null) }

    private fun exportFile(build: (List<TrialExportRow>, TrialExportTotals, ExportStamp) -> ExportFile) {
        val use = edit ?: run { unwired += ReportsUnwiredAction.EXPORT; return }
        viewModelScope.launch {
            val d = data ?: Data(getReport.accounts(), getReport.documents(), getReport.loans(), getReport.installments()).also { data = it }
            val r = report(d)
            val totals = TrialExportTotals(r.totalDebits, r.totalCredits, r.debitBalance, r.creditBalance)
            val m = clock()
            val stamp = ExportStamp(m.timestamp, ExportFileRules.createdAt(m.year, m.month, m.day, m.hour, m.minute), today().toStorageString(), display.numberFormatRaw)
            val file = build(TrialBalanceExportRules.flatten(r.groups), totals, stamp)
            use.record(file)
            _state.value = _state.value.copy(download = file)
        }
    }

    fun tapDocument(@Suppress("UNUSED_PARAMETER") position: Int) { unwired += ReportsUnwiredAction.DOCUMENT_ROW }

    private fun report(d: Data) = reportFor(d, TrialBalanceRules.period(view.kind, today().toStorageString()))

    private fun render(reloadDisplay: Boolean = false) {
        job?.cancel()
        val v = view.snapshot()
        val loaded = _state.value.loaded
        val known = data
        job = viewModelScope.launch {
            // N25 (B204): خواندن و ساختن گزارش در پس‌زمینه؛ فقط انتشار روی رشتهٔ اصلی.
            val (d, next) = BackgroundWork.run {
                if (reloadDisplay || !loaded) {
                    val numFormat = HomeSettings.numberFormat(storedValues)
                    display = HomeSettings(numberFormatRaw = numFormat, themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue)
                }
                val d = known ?: Data(getReport.accounts(), getReport.documents(), getReport.loans(), getReport.installments())
                val today = today().toStorageString()
                d to state(d, v, display, today, localToday(), reportFor(d, TrialBalanceRules.period(v.kind, today)))
            }
            // داده فقط روی رشتهٔ اصلی و فقط برای کار لغونشده نگه داشته می‌شود (بارگذاری کهنه پس از `reload` جای دادهٔ تازه را نمی‌گیرد).
            data = d
            _state.value = next.copy(download = _state.value.download)
        }
    }

    companion object {
        /**
         * `te(n)` / `Ee(n)`: fa-IR با «٬». فاز C (C-8b2، B122): [separator] تنظیم «جداسازی ارقام» وقتی ذخیره شده
         * ([NumberFormatPreference.localeSeparator])، پیش‌فرض همان «٬».
         */
        fun num(value: Long, separator: String = NumberFormatPreference.FA_LOCALE_SEPARATOR): String {
            val text = ReportCalendar.fa(NumberFormatPreference.group(kotlin.math.abs(value).toString(), separator))
            return if (value < 0) "\u200e−$text" else text
        }

        private fun cells(r: TrialBalanceRow, four: Boolean, sep: String): List<TrialCellUi> {
            fun num(value: Long) = TrialBalanceViewModel.num(value, sep)
            // مبلغ نامعتبر: ⚠ پیش از ماندهٔ ردیف (بستانکار اگر فقط آن مثبت است، وگرنه بدهکار).
            val onCredit = r.invalidAmount && r.creditBalance > 0 && r.debitBalance <= 0
            val balances = listOf(
                TrialCellUi(num(r.debitBalance), r.debitBalance > 0, true, r.invalidAmount && !onCredit),
                TrialCellUi(num(r.creditBalance), r.creditBalance > 0, true, onCredit),
            )
            return if (four) listOf(TrialCellUi(num(r.totalDebits), r.totalDebits > 0, false), TrialCellUi(num(r.totalCredits), r.totalCredits > 0, false)) + balances else balances
        }

        private fun line(kind: String, r: TrialBalanceRow, four: Boolean, sep: String, expanded: Boolean = false) = TrialLineUi(
            kind, r.id, r.name, if (kind != "child" && r.hasChildren) ReportCalendar.fa(r.children.size) else null,
            null, // B197: کد ردیف (وام‌ها ۲۰۰۳، سرمایهٔ افتتاحیه ۳۰۰۲، …) دیگر در پرانتز نشان داده نمی‌شود.
            cells(r, four, sep), kind != "child" && r.hasChildren, expanded, r.account?.id?.text, r.invalidAmount,
        )

        fun state(d: Data, view: View, settings: HomeSettings, today: String, localToday: JalaliDate, precomputed: TrialBalanceReport? = null): TrialBalanceUiState {
            val sep = NumberFormatPreference.localeSeparator(settings.numberFormatRaw)
            fun num(value: Long) = TrialBalanceViewModel.num(value, sep)
            val range = TrialBalanceRules.period(view.kind, today)
            val report = precomputed ?: TrialBalanceRules.report(d.accounts, d.docs, d.loans, d.installments, range)
            val four = view.four
            val rows = TrialBalanceRules.filterGroups(report.groups, view.search, view.noZero).map { line("group", it, four, sep) }
            val footer = (if (four) listOf(TrialCellUi(num(report.totalDebits), true, false), TrialCellUi(num(report.totalCredits), true, false)) else emptyList()) +
                listOf(TrialCellUi(num(report.debitBalance), true, true), TrialCellUi(num(report.creditBalance), true, true))
            val group = view.group?.let { id ->
                val g = report.groups.firstOrNull { it.id == id } ?: return@let null
                val lines = TrialBalanceRules.filterRows(g, view.groupSearch, view.groupNoZero).flatMap { r ->
                    val open = r.hasChildren && r.id in view.expanded
                    listOf(line("row", r, four, sep, open)) + if (!open) emptyList() else {
                        val children = TrialBalanceRules.filterChildren(r, view.groupSearch, view.groupNoZero).map { line("child", it, four, sep) }
                        children + (if (children.isEmpty()) listOf(TrialLineUi("childEmpty", "${r.id}:empty", "تمام زیرحساب‌ها مانده صفر دارند و مخفی شده‌اند.", null, null, emptyList(), false, false, null, false)) else emptyList()) +
                            TrialLineUi("end", "${r.id}:end", "پایان زیرحساب‌های ${r.name}", null, null, emptyList(), false, false, null, false)
                    }
                }
                TrialGroupUi(
                    "ترازنامه ${g.name}", "${range.label} • ${ReportCalendar.fa(g.children.size)} سرفصل", view.groupSearch, view.groupNoZero, lines,
                    if (lines.isEmpty()) "حسابی در این بخش یافت نشد." else null, "مجموع ${g.name}:",
                    (if (four) listOf("گردش: ${num(g.totalDebits + g.totalCredits)}") else emptyList()) + listOf("بدهکار: ${num(g.debitBalance)}", "بستانکار: ${num(g.creditBalance)}"),
                )
            }
            val statement = view.statement?.let { id ->
                val account = d.accounts.firstOrNull { it.id?.text == id } ?: return@let null
                val periodDocs = if (range.start.isEmpty() && range.end.isEmpty()) d.docs else d.docs.filter { TrialBalanceRules.inRange(it.report.document, range) }
                val rows = TrialBalanceRules.statement(account, d.accounts, periodDocs, d.docs.map { it.report.document }).map { r ->
                    val reversed = !r.reversal && r.reversedBy != null
                    TrialStatementRowUi(
                        r.position, if (r.reversal) "reversal" else if (reversed) "reversed" else "plain",
                        when (r.type) { "income" -> "درآمد"; "expense" -> "هزینه"; else -> "انتقال" },
                        when (r.type) { "income" -> "income"; "expense" -> "expense"; else -> "transfer" },
                        r.title, if (reversed) "برگشت‌خورده در سند #${ReportCalendar.fa(r.reversedBy ?: "")}" else null,
                        RelativeDateLabel.label(r.date, localToday), r.documentNumber?.takeIf { it.isNotEmpty() }?.let { "| سند #${ReportCalendar.fa(it)}" },
                        if (r.reversal && !r.reversalOf.isNullOrEmpty()) "(عطف به سند #${ReportCalendar.fa(r.reversalOf)})" else null,
                        HomeFormatter.money(r.amount, settings), r.invalidAmount,
                    )
                }
                TrialStatementUi(
                    "ریز صورتحساب ${account.name ?: ""}", account.picture?.takeIf { it.isNotEmpty() } ?: "📄", "${range.label} • ${ReportCalendar.fa(rows.size)} سند مالی",
                    rows, if (rows.isEmpty()) "هیچ سندی برای این حساب در بازه انتخابی ثبت نشده است." else null,
                )
            }
            return TrialBalanceUiState(
                loaded = true, themeRaw = settings.themeRaw, fourColumns = four, periodKind = view.kind, periodLabel = range.label,
                balanced = report.difference == 0L, differenceText = HomeFormatter.money(report.difference, settings),
                totalText = HomeFormatter.money(report.debitBalance, settings), search = view.search, noZero = view.noZero,
                rows = rows, footer = footer, emptyText = if (rows.isEmpty()) "موردی یافت نشد." else null,
                periodSheet = view.sheet, chips = TrialBalanceRules.chips(today), group = group, statement = statement,
            )
        }
    }
}
