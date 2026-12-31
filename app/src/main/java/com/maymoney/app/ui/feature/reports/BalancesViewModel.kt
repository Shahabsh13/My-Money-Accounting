package com.maymoney.app.ui.feature.reports

import com.maymoney.app.core.format.AccountCodeDisplay
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.BalanceAccountRow
import com.maymoney.app.domain.model.BalanceExportAccount
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.BalancesRules
import com.maymoney.app.domain.usecase.reports.advanced.ExpenseIncomeRules
import com.maymoney.app.domain.usecase.reports.advanced.GetBalancesReportUseCase
import com.maymoney.app.domain.usecase.exports.BalancesExportRules
import com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase
import com.maymoney.app.domain.usecase.exports.ExportFileRules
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

/**
 * صفحهٔ فقط-خواندنی «گزارش مانده ها» (`tU`، بند 9-5). هر ورود مثل WebView از نو است (بازهٔ «تمام تراکنش‌ها»، کارت‌ها)؛ بازه، سرفصل
 * باز، جست‌وجو، «بدون صفر»، زیرحساب باز و ریز اسناد فقط در حافظه‌اند. «انتخاب تاریخ» فقط ثبت می‌شود. فاز C (C-9b): خروجی اکسل/PDF
 * (`X$`/`K$`) با ماندهٔ همان بازهٔ Native روی همهٔ سرفصل‌ها: رکورد در `hesabno:exported_files` پایگاه پیش‌نمایش ([edit]) و فایل در
 * [BalancesUiState.download] برای میزبان (ذخیره در دستگاه)؛ بی [edit] فقط ثبت می‌شود.
 * اصلاح‌های Native: هفته B7، ماندهٔ پایان بازه B33، فهرست حساب‌های بی `parentId` B32.
 */
class BalancesViewModel(
    private val getReport: GetBalancesReportUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
    private val localToday: () -> JalaliDate = today,
    private val edit: EditExportedFilesUseCase? = null,
    private val clock: () -> ExportMoment = ExportClock::now,
) : ViewModel() {
    private val _state = MutableStateFlow(BalancesUiState())
    val state: StateFlow<BalancesUiState> = _state.asStateFlow()

    val unwired = mutableListOf<ReportsUnwiredAction>()

    private var display = HomeSettings()
    private var kind = "all"
    private var sheet = false
    private var group: String? = null
    private var search = ""
    private var noZero = false
    private var expanded: String? = null
    private var overlayId: String? = null
    private var data: Data? = null
    private val logos = HashMap<String, ByteArray?>()
    private var job: Job? = null

    @Volatile private var cachedBalances: Triple<Data, AdvancedPeriodRange, Pair<List<com.maymoney.app.domain.model.LedgerDocument>, List<com.maymoney.app.domain.model.AccountBalance>>>? = null

    private fun balancesFor(d: Data, range: AdvancedPeriodRange): Pair<List<com.maymoney.app.domain.model.LedgerDocument>, List<com.maymoney.app.domain.model.AccountBalance>> {
        cachedBalances?.let { (cd, cr, v) -> if (cd === d && cr == range) return v }
        val ledger = d.docs.map { it.report.document }
        return (ledger to BalancesRules.balances(d.accounts, ledger, range)).also { cachedBalances = Triple(d, range, it) }
    }

    private class Data(val accounts: List<Account>, val docs: List<StatementDocument>, val loans: List<Loan>, val installments: List<Installment>, val logoKeys: List<String>)

    /** فاز C (C-1): پس از ذخیره یا حذف سند از فرم Native، داده از نو خوانده می‌شود و وضعیت نمایش (بازه، زبانه، ریز) می‌ماند. */
    fun reloadData() {
        data = null
        render()
    }

    fun open() {
        kind = "all"
        sheet = false
        group = null
        search = ""
        noZero = false
        expanded = null
        overlayId = null
        data = null
        render(reloadDisplay = true)
    }

    fun openPeriodSheet() { sheet = true; render() }

    fun closePeriodSheet() { sheet = false; render() }

    /** گزینهٔ برگهٔ بازه؛ «انتخاب تاریخ» (تقویم) در فاز A فقط ثبت می‌شود. */
    fun selectPeriod(value: String) {
        sheet = false
        if (value == "custom") unwired += ReportsUnwiredAction.ADVANCED_REPORT else kind = value
        render()
    }

    fun openGroup(key: String) { group = key; search = ""; expanded = null; render() }

    /** «‹» صفحهٔ سرفصل: بازگشت به کارت‌ها (`u(null), z("")`). */
    fun backToGroups() { group = null; search = ""; overlayId = null; render() }

    fun setSearch(value: String) { search = value; render() }

    fun toggleNoZero() { noZero = !noZero; render() }

    /** لمس ریشه: با زیرحساب باز/بسته (فقط یکی باز، `Q`)، بی زیرحساب ریز اسناد. */
    fun tapRow(id: String) {
        val d = data ?: return
        val account = d.accounts.firstOrNull { it.id?.text == id } ?: return
        if (d.accounts.any { it.parentId == account.id && it.active == true }) expanded = if (expanded == id) null else id else overlayId = id
        render()
    }

    fun openAccount(id: String) { overlayId = id; render() }

    fun closeOverlay() { overlayId = null; render() }

    fun export() = exportExcel()

    /** «خروجی فایل اکسل …» (`re` ⇒ `X$`). */
    fun exportExcel() = exportFile { accounts, stamp -> BalancesExportRules.excel(accounts, stamp) }

    /** «خروجی PDF» (`K` ⇒ `K$`). */
    fun exportPdf() = exportFile { accounts, stamp -> BalancesExportRules.pdf(accounts, stamp) }

    /** میزبان فایل را ذخیره کرد (یا نتوانست). */
    fun consumeDownload() { _state.value = _state.value.copy(download = null) }

    private fun exportFile(build: (List<BalanceExportAccount>, ExportStamp) -> ExportFile) {
        val use = edit ?: run { unwired += ReportsUnwiredAction.EXPORT; return }
        viewModelScope.launch {
            val d = data ?: Data(getReport.accounts(), getReport.documents(), getReport.loans(), getReport.installments(), getReport.logoKeys()).also { data = it }
            val range = BalancesRules.period(kind, today().toStorageString())
            val balances = BalancesRules.balances(d.accounts, d.docs.map { it.report.document }, range)
            val accounts = d.accounts.mapIndexed { i, a ->
                val b = balances.getOrNull(i)
                BalanceExportAccount(a.code, a.name, a.group, getReport.extra(a, "groupName"), a.nature, if (b == null || b.invalidAmount) 0L else b.balance)
            }
            val m = clock()
            val stamp = ExportStamp(m.timestamp, ExportFileRules.createdAt(m.year, m.month, m.day, m.hour, m.minute), today().toStorageString(), display.numberFormatRaw)
            val file = build(accounts, stamp)
            use.record(file)
            _state.value = _state.value.copy(download = file)
        }
    }

    fun tapDocument(@Suppress("UNUSED_PARAMETER") position: Int) { unwired += ReportsUnwiredAction.DOCUMENT_ROW }

    private fun render(reloadDisplay: Boolean = false) {
        job?.cancel()
        val loaded = _state.value.loaded
        val kind = kind; val sheet = sheet; val group = group; val search = search; val noZero = noZero; val expanded = expanded; val overlayId = overlayId
        val known = data
        job = viewModelScope.launch {
            // N25 (B204): خواندن اسناد، مانده‌ها و ساختن ردیف‌ها در پس‌زمینه؛ فقط انتشار روی رشتهٔ اصلی.
            val (d, next) = BackgroundWork.run {
                if (reloadDisplay || !loaded) {
                    val numFormat = HomeSettings.numberFormat(storedValues)
                    display = HomeSettings(numberFormatRaw = numFormat, themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue)
                }
                val d = known ?: Data(getReport.accounts(), getReport.documents(), getReport.loans(), getReport.installments(), getReport.logoKeys())
                val extra = ExpenseIncomeRules.AccountText { a, k -> getReport.extra(a, k) }
                val range = BalancesRules.period(kind, today().toStorageString())
                // N25 (B205): مانده‌های همان (داده، بازه) یک بار؛ پیش‌تر هر جست‌وجو/باز کردن گروه همهٔ اسناد را از نو می‌پیمود.
                val (ledger, balances) = balancesFor(d, range)
                val bankKeys = d.accounts.filter { it.group == "bank" || !extra.text(it, "bankName").isNullOrEmpty() }
                    .mapNotNull { a -> ExpenseIncomeRules.logoKey(extra.text(a, "bankName") ?: a.name ?: "", d.logoKeys) }.toSet()
                for (k in bankKeys) if (!logos.containsKey(k)) logos[k] = getReport.logo(k)
                d to state(
                    d.accounts, balances, ledger, d.docs, d.loans, d.installments, range.label, kind, sheet, group, search, noZero, expanded, overlayId,
                    display, localToday(), extra, d.logoKeys, HashMap(logos),
                )
            }
            // داده فقط روی رشتهٔ اصلی و فقط برای کار لغونشده نگه داشته می‌شود (بارگذاری کهنه پس از `reload` جای دادهٔ تازه را نمی‌گیرد).
            data = d
            _state.value = next.copy(download = _state.value.download)
        }
    }

    companion object {
        private fun tone(key: String, amount: Long): String = when {
            amount == 0L -> "zero"
            key == "bank" -> if (amount > 0) "sky" else "rose"
            key == "cash" -> if (amount > 0) "plain" else "rose"
            amount < 0 -> "zero"
            else -> when (key) { "expense", "creditors" -> "rose"; "income", "debtors" -> "emerald"; "asset" -> "purple"; "liability" -> "orange"; else -> "teal" }
        }

        /** وضعیت صفحه. */
        fun state(
            accounts: List<Account>,
            balances: List<AccountBalance>,
            ledger: List<com.maymoney.app.domain.model.LedgerDocument>,
            docs: List<StatementDocument>,
            loans: List<Loan>,
            installments: List<Installment>,
            periodLabel: String,
            kind: String,
            sheet: Boolean,
            group: String?,
            search: String,
            noZero: Boolean,
            expanded: String?,
            overlayId: String?,
            settings: HomeSettings,
            localToday: JalaliDate,
            extra: ExpenseIncomeRules.AccountText,
            logoKeys: List<String>,
            logos: Map<String, ByteArray?>,
        ): BalancesUiState {
            fun money(v: Long) = if (v == 0L) "۰" else HomeFormatter.money(v, settings)
            val groups = BalancesRules.groups(accounts, balances, loans, installments)
            val cards = groups.map { BalanceCardUi(it.key, it.title, money(it.amount), tone(it.key, it.amount), it.invalidAmount) }
            fun logo(a: Account): ByteArray? = if (a.group == "bank" || !extra.text(a, "bankName").isNullOrEmpty())
                ExpenseIncomeRules.logoKey(extra.text(a, "bankName") ?: a.name ?: "", logoKeys)?.let { logos[it] } else null
            fun rowTone(amount: Long, child: Boolean) = when {
                amount == 0L -> "zero"
                amount < 0 -> "rose"
                group == "expense" -> "rose"
                group == "income" -> "emerald"
                else -> if (child) "child" else "plain"
            }
            val drill = group?.let { key ->
                val g = groups.first { it.key == key }
                var rows = BalancesRules.drill(key, accounts, balances, search, noZero)
                // لایهٔ 171: «سرمایه» با جمع ناصفر و همهٔ ردیف‌های صفر ⇒ ردیف «سرمایه اولیه» (یا کد 3002) همان جمع را نشان می‌دهد
                // (WebView فقط جمع مثبت، چون کارتش کف ۰ دارد؛ B157: کسری سرمایهٔ افتتاحیه منفی هم دیده می‌شود).
                if (key == "equity" && g.amount != 0L && rows.isNotEmpty() && rows.all { it.amount == 0L }) {
                    val target = rows.firstOrNull { it.account.name?.trim() == "سرمایه اولیه" } ?: rows.firstOrNull { it.account.code == "3002" }
                    if (target != null) rows = rows.map { if (it === target) it.copy(amount = g.amount) else it }
                }
                fun ui(r: BalanceAccountRow, child: Boolean): BalanceRowUi = BalanceRowUi(
                    id = r.account.id?.text ?: "", name = r.account.name ?: "", picture = r.account.picture?.takeIf { it.isNotEmpty() } ?: "📁",
                    logo = logo(r.account), amountText = money(r.amount), tone = rowTone(r.amount, child),
                    // 099: «N زیرمجموعه» ⇒ «تفصیلی N» (N ≥ ۱)
                    subText = if (r.hasChildren) AccountCodeDisplay.visible("${ReportCalendar.fa(r.children.size)} زیرمجموعه") else null,
                    expanded = r.hasChildren && expanded == r.account.id?.text, children = r.children.map { ui(it, true) },
                    childrenEmptyText = if (r.hasChildren && r.children.isEmpty()) "هیچ زیرمجموعه‌ای با شرایط انتخابی یافت نشد." else null,
                )
                BalanceDrillUi(
                    key, g.title, money(g.amount), "${ReportCalendar.fa(rows.size)} حساب کل", search, noZero,
                    rows.map { ui(it, false) }, if (rows.isEmpty()) "هیچ حسابی در این سرفصل با شرایط انتخابی یافت نشد." else null,
                )
            }
            val overlay = overlayId?.let { id ->
                val account = accounts.firstOrNull { it.id?.text == id } ?: return@let null
                val range = BalancesRules.period(kind, localToday.toStorageString())
                val reports = docs.map { it.report }.filter { BalancesRules.inRange(it.document, range) }
                val rows = BalancesRules.overlay(account, accounts, reports, ledger, extra)
                val balance = balances[accounts.indexOf(account)].balance
                BalanceOverlayUi(
                    account.name ?: "", account.picture?.takeIf { it.isNotEmpty() } ?: "📁", "ریز اسناد و صورتحساب در بازه: $periodLabel",
                    HomeFormatter.money(balance, settings), balance >= 0,
                    rows.map { r ->
                        BalanceOverlayRowUi(
                            r.position, r.partyAccount?.picture?.takeIf { it.isNotEmpty() } ?: "📁", r.partyAccount?.let(::logo), r.title,
                            if (r.reversal) "اصلاحی / برگشت" else if (r.reversedBy != null) "برگشت‌خورده در سند #${ReportCalendar.fa(r.reversedBy)}" else null,
                            listOfNotNull(
                                RelativeDateLabel.label(r.date, localToday), r.documentNumber?.let { "| سند #${ReportCalendar.fa(it)}" },
                                if (r.reversal && r.reversalOf != null) "| عطف به سند #${ReportCalendar.fa(r.reversalOf)}" else null, r.account?.takeIf { it.isNotEmpty() }?.let { "| حساب: $it" },
                            ).joinToString(" "),
                            HomeFormatter.money(r.amount, settings),
                            if (r.reversal) "amber" else if (r.reversedBy != null) "struck" else when (r.type) { "income" -> "emerald"; "expense" -> "rose"; else -> "plain" },
                            if (r.reversal) "reversal" else if (r.reversedBy != null) "reversed" else "plain",
                        )
                    },
                    if (rows.isEmpty()) "هیچ سندی برای این حساب در بازه زمانی انتخابی ثبت نشده است." else null,
                )
            }
            return BalancesUiState(true, settings.themeRaw, kind, periodLabel, sheet, cards, drill, overlay)
        }
    }
}
