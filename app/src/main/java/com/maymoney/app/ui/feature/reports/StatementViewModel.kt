package com.maymoney.app.ui.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.model.StatementSelection
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.ExpenseIncomeRules
import com.maymoney.app.domain.usecase.reports.advanced.GetBalancesReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.StatementRules
import com.maymoney.app.ui.feature.home.HomeFormatter
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «گزارش صورتحساب» (`mS`، بند 9-5). هر ورود از نو: بی انتخاب، «ماه جاری»، «جدید به قدیم». انتخاب گروه/حساب،
 * بازه، جست‌وجو، چیدمان، فیلتر عضو/پروژه و نمایش توضیحات/برچسب‌ها/مانده از قبل فقط در حافظه‌اند. خروجی‌ها، «تنظیم دستی تاریخ» و
 * لمس ردیف (فرم ویرایش) در فاز A فقط ثبت می‌شوند. گردش با گام دفترکل (B5/B35) و «مانده کل فعلی» بی شمارش دوبارهٔ زیرحساب (B34).
 */
class StatementViewModel(
    private val getReport: GetBalancesReportUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
) : ViewModel() {
    private val _state = MutableStateFlow(StatementUiState())
    val state: StateFlow<StatementUiState> = _state.asStateFlow()

    val unwired = mutableListOf<ReportsUnwiredAction>()

    private var display = HomeSettings()
    private var selection: StatementSelection? = null
    private var kind = "month"
    private var search = ""
    private var desc = true
    private var picker: String? = null
    private var settings = false
    private var family = "all"
    private var project = "all"
    private var showNotes = true
    private var showMeta = true
    private var showOpening = true
    private var accounts: List<Account>? = null
    private var docs: List<StatementDocument>? = null
    private var logoKeys: List<String> = emptyList()
    private val logos = HashMap<String, ByteArray?>()
    private var job: Job? = null

    /** فاز C (C-1): پس از ذخیره یا حذف سند از فرم Native، داده از نو خوانده می‌شود و وضعیت نمایش (بازه، زبانه، ریز) می‌ماند. */
    fun reloadData() {
        docs = null
        render()
    }

    fun open() {
        selection = null; kind = "month"; search = ""; desc = true; picker = null; settings = false
        family = "all"; project = "all"; showNotes = true; showMeta = true; showOpening = true
        accounts = null; docs = null
        render(reloadDisplay = true)
    }

    /** کاشی «انتخاب سریع» یا گزینهٔ گروه در برگه. */
    fun selectGroup(id: String) {
        StatementRules.GROUPS.firstOrNull { it.id == id }?.let { selection = StatementRules.groupSelection(it) }
        picker = null
        render()
    }

    /** «تغییر انتخاب» / «انتخاب حساب»: گروه برگه = گروه انتخاب، برای انتخاب گروهی «همه گروه‌ها». */
    fun openPicker() {
        picker = selection?.let { if (it.isGroup) "all_groups" else it.group } ?: "all_groups"
        render()
    }

    fun closePicker() { picker = null; render() }

    fun pickerGroup(group: String) { picker = group; render() }

    fun pickAccount(id: String) {
        val a = accounts?.firstOrNull { it.id?.text == id } ?: return
        selection = StatementRules.accountSelection(a)
        picker = null
        render()
    }

    /** گزینهٔ بازه؛ «تنظیم دستی تاریخ» (`custom`) در فاز A فقط ثبت می‌شود. */
    fun selectPeriod(value: String) {
        if (value == "custom") unwired += ReportsUnwiredAction.ADVANCED_REPORT else kind = value
        render()
    }

    fun setSearch(value: String) { search = value; render() }

    fun toggleSort() { desc = !desc; render() }

    fun openSettings() { settings = true; render() }

    fun closeSettings() { settings = false; render() }

    fun setFamily(value: String) { family = value; render() }

    fun setProject(value: String) { project = value; render() }

    fun toggleNotes() { showNotes = !showNotes; render() }

    fun toggleMeta() { showMeta = !showMeta; render() }

    fun toggleOpening() { showOpening = !showOpening; render() }

    fun export() { unwired += ReportsUnwiredAction.EXPORT }

    fun tapDocument(@Suppress("UNUSED_PARAMETER") position: Int) { unwired += ReportsUnwiredAction.DOCUMENT_ROW }

    private fun render(reloadDisplay: Boolean = false) {
        job?.cancel()
        job = viewModelScope.launch {
            if (reloadDisplay || !_state.value.loaded) {
                val numFormat = storedValues.get(HomeSettings.KEY_NUM_FORMAT)?.rawValue ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT)?.rawValue
                display = HomeSettings(numberFormatRaw = numFormat, themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue)
            }
            val list = accounts ?: getReport.accounts().also { accounts = it }
            if (logoKeys.isEmpty()) logoKeys = getReport.logoKeys()
            val sel = selection
            val all = if (sel == null) emptyList() else docs ?: getReport.documents().also { docs = it }
            val extra = ExpenseIncomeRules.AccountText { a, k -> getReport.extra(a, k) }
            for (a in list) {
                if (a.group != "bank" && extra.text(a, "bankName").isNullOrEmpty()) continue
                val key = ExpenseIncomeRules.logoKey(extra.text(a, "bankName") ?: a.name ?: "", logoKeys) ?: continue
                if (!logos.containsKey(key)) logos[key] = getReport.logo(key)
            }
            _state.value = state(
                list, all, sel, kind, today().toStorageString(), search, desc, picker, settings, family, project, showNotes, showMeta, showOpening,
                display, extra, logoKeys, logos,
            )
        }
    }

    companion object {
        private fun natureText(n: String) = when (n) { "bed" -> "بد"; "bes" -> "بس"; else -> "تسویه" }

        /** وضعیت صفحه. */
        fun state(
            accounts: List<Account>,
            docs: List<StatementDocument>,
            selection: StatementSelection?,
            kind: String,
            today: String,
            search: String,
            desc: Boolean,
            picker: String?,
            settings: Boolean,
            family: String,
            project: String,
            showNotes: Boolean,
            showMeta: Boolean,
            showOpening: Boolean,
            display: HomeSettings,
            extra: ExpenseIncomeRules.AccountText,
            logoKeys: List<String>,
            logos: Map<String, ByteArray?>,
        ): StatementUiState {
            fun money(v: Long) = HomeFormatter.money(v, display)
            fun logo(a: Account?): ByteArray? = a?.takeIf { it.group == "bank" || !extra.text(it, "bankName").isNullOrEmpty() }
                ?.let { ExpenseIncomeRules.logoKey(extra.text(it, "bankName") ?: it.name ?: "", logoKeys) }?.let { logos[it] }
            val range = StatementRules.period(kind, today)
            val pickerUi = picker?.let { g ->
                val chips = listOf("all_groups" to "همه گروه‌ها") + listOf("bank", "cash", "person", "expense", "income", "asset", "liability", "equity").map { it to StatementRules.groupLabel(it) }
                val options = if (g == "all_groups") StatementRules.GROUPS.map {
                    StatementOptionUi(it.id, it.name, "گردش تجمیعی کل", it.picture, null, false, selection?.id == it.id)
                } else {
                    val members = accounts.filter { it.active == true && it.group == g }
                    val roots = members.filter { m -> m.parentId == null || members.none { it.id == m.parentId } }
                    val quick = StatementRules.GROUPS.firstOrNull { it.group == g }
                    listOfNotNull(quick?.let { StatementOptionUi(it.id, it.name, "گردش تجمیعی کل", it.picture, null, false, selection?.id == it.id) }) +
                        roots.flatMap { r ->
                            listOf(r) + members.filter { it.parentId == r.id }
                        }.map { a ->
                            StatementOptionUi(a.id?.text ?: "", a.name ?: "", a.code ?: StatementRules.groupLabel(a.group), a.picture?.takeIf { it.isNotEmpty() } ?: "🏦", logo(a), a.parentId != null, selection?.account?.id == a.id)
                        }
                }
                StatementPickerUi(g, chips, options)
            }
            val settingsUi = if (settings) StatementSettingsUi(StatementRules.familyMembers(docs), StatementRules.projects(docs), family, project, showNotes, showMeta, showOpening) else null
            if (selection == null) return StatementUiState(true, display.themeRaw, null, kind, range.label, search, desc, picker = pickerUi, settings = settingsUi)
            val r = StatementRules.report(selection, docs, accounts, range, family, project)
            val group = selection.group
            val signed = StatementRules.signedDisplay(group)
            fun running(v: Long) = if (signed) money(v) else money(kotlin.math.abs(v))
            val headNature = StatementRules.nature(r.headerBalance, group)
            val head = StatementHeadUi(
                selection.picture?.takeIf { it.isNotEmpty() } ?: if (selection.isGroup) "📊" else "🏦", logo(selection.account), selection.name,
                if (selection.isGroup) "گردش تجمیعی کل" else StatementRules.groupLabel(group),
                if (r.headerBalance == 0L) "۰" else running(r.headerBalance), if (signed) null else natureText(headNature), headNature,
            )
            val rows = StatementRules.visible(r.rows, search, desc).map { row ->
                StatementRowUi(
                    key = row.key, position = row.position, dateText = ReportCalendar.fa(row.date),
                    amountText = if (row.debit > 0) "+ ${money(row.debit)}" else if (row.credit > 0) "- ${money(row.credit)}" else money(0),
                    amountTone = if (row.debit > 0) "emerald" else if (row.credit > 0) "rose" else "zero",
                    runningText = running(row.running), natureText = if (signed) null else natureText(row.nature), natureTone = row.nature,
                    partyIcon = StatementRules.partyIcon(row.type, row.partyAccount), partyLogo = logo(row.partyAccount), partyName = row.party,
                    notes = if (showNotes) row.notes else null,
                    chips = if (!showMeta) emptyList() else listOfNotNull(
                        row.project?.let { StatementChipUi("project", "پروژه: $it") }, row.familyMember?.let { StatementChipUi("family", "عضو خانواده: $it") },
                        if (row.reversal) StatementChipUi("reversal", "اصلاحیه # ${ReportCalendar.fa(row.reversalOf ?: "")}") else null,
                        row.checkNumber?.let { StatementChipUi("check", "چک ${ReportCalendar.fa(it)}") },
                    ),
                    reversal = row.reversal, invalidAmount = row.invalidAmount,
                )
            }
            val dn = StatementRules.debitNatured(group)
            val openNature = StatementRules.nature(r.opening, group)
            val sign = if (r.opening == 0L) "" else if ((r.opening > 0) == dn) "+ " else "- "
            val opening = if (!showOpening) null else StatementOpeningUi(
                sign + money(kotlin.math.abs(r.opening)), if (sign == "+ ") "emerald" else if (sign == "- ") "rose" else "zero",
                running(r.opening), if (signed) null else natureText(openNature), openNature, onTop = !desc,
            )
            return StatementUiState(
                true, display.themeRaw, head, kind, range.label, search, desc, rows, opening,
                if (rows.isEmpty()) "تراکنشی برای این حساب در بازه انتخابی یافت نشد." else null, pickerUi, settingsUi,
            )
        }
    }
}
