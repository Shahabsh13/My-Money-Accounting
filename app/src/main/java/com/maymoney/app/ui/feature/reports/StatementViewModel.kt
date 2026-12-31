package com.maymoney.app.ui.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountPickerView
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.model.StatementExportItem
import com.maymoney.app.domain.model.StatementExportTotals
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.model.StatementSelection
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.ExpenseIncomeRules
import com.maymoney.app.domain.usecase.reports.advanced.GetBalancesReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.StatementRules
import com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase
import com.maymoney.app.domain.usecase.exports.ExportFileRules
import com.maymoney.app.domain.usecase.exports.StatementExportRules
import com.maymoney.app.domain.usecase.transactions.AccountPickerRules
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.ui.feature.addtransaction.AccountPickerUiState
import com.maymoney.app.ui.feature.addtransaction.PickerItemUi
import com.maymoney.app.ui.feature.addtransaction.PickerParentUi
import com.maymoney.app.ui.feature.addtransaction.PickerTabUi
import com.maymoney.app.ui.feature.exported.ExportClock
import com.maymoney.app.ui.feature.exported.ExportMoment
import com.maymoney.app.ui.feature.home.HomeFormatter
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.maymoney.app.ui.state.BackgroundWork

/**
 * صفحهٔ فقط-خواندنی «گزارش صورتحساب» (`mS`، بند 9-5). هر ورود از نو: بی انتخاب، «ماه جاری»، «جدید به قدیم». انتخاب گروه/حساب،
 * بازه، جست‌وجو، چیدمان، فیلتر عضو/پروژه و نمایش توضیحات/برچسب‌ها/مانده از قبل فقط در حافظه‌اند. «تنظیم دستی تاریخ» و لمس ردیف
 * (فرم ویرایش) فقط ثبت می‌شوند. گردش با گام دفترکل (B5/B35) و «مانده کل فعلی» بی شمارش دوبارهٔ زیرحساب (B34).
 * فاز C (C-9b بخش ۲، با [edit]): «خروجی اکسل (Excel)» (`se` ⇒ `G$`) و «خروجی PDF و اشتراک‌گذاری» (`Le` ⇒ `W$` + متن خلاصه) روی
 * ردیف‌های دیده‌شده (جست‌وجو و چیدمان، مثل `$e`): رکورد در `hesabno:exported_files` پایگاه پیش‌نمایش، فایل در
 * [StatementUiState.download] و متن خلاصه در [StatementUiState.clipboard] برای میزبان، پیام بالای صفحه ([StatementUiState.toast]، ۳٫۵ ثانیه).
 * اصلاح‌های Native: B139/B140 و B143–B145 (`StatementExportRules`).
 * B158 (گزارش گوشی مالک ۲۰۲۶-۱۲-۳۰): برگهٔ انتخاب همان انتخابگر مشترک `Mr` است (`allowGroupSelection`، `hidePinned`، بی «افزودن»):
 * تمام‌صفحه، زبانه‌های گروه، جست‌وجو، درخت هزینه/درآمد، ردیف «کل <گروه>» (`onSelectGroup` ⇒ `group_<id>`/«کل <برچسب>») و انتخاب حساب
 * با [pickerChoose]؛ عنوان و متن ردیف گروه با اسکریپت‌های 175/173 («گزارش صورتحساب»، «کل <گروه>»).
 */
class StatementViewModel(
    private val getReport: GetBalancesReportUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
    private val edit: EditExportedFilesUseCase? = null,
    private val clock: () -> ExportMoment = ExportClock::now,
    /** B158: حساب‌های انتخابگر `Mr` (لوگوی بانک، ریشهٔ صریح)؛ null ⇒ از همان حساب‌های گزارش (آزمون‌ها). */
    private val pickerAccounts: (suspend () -> List<PickerAccount>)? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(StatementUiState())
    val state: StateFlow<StatementUiState> = _state.asStateFlow()

    val unwired = mutableListOf<ReportsUnwiredAction>()

    private var display = HomeSettings()
    private var selection: StatementSelection? = null
    private var kind = "month"
    private var search = ""
    private var desc = true
    private var pickerOpen = false
    private var pickerTab = "expense"
    private var pickerQuery = ""
    private var pickerExpanded: List<LegacyId> = emptyList()
    private var pickerItems: List<PickerAccount> = emptyList()
    private var pickerKeys: Map<PickerAccount, Int> = emptyMap()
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
        selection = null; kind = "month"; search = ""; desc = true; pickerOpen = false; settings = false
        family = "all"; project = "all"; showNotes = true; showMeta = true; showOpening = true
        accounts = null; docs = null
        render(reloadDisplay = true)
    }

    /** کاشی «انتخاب سریع» یا گزینهٔ گروه در برگه. */
    fun selectGroup(id: String) {
        StatementRules.GROUPS.firstOrNull { it.id == id }?.let { selection = StatementRules.groupSelection(it) }
        pickerOpen = false
        render()
    }

    /**
     * «تغییر انتخاب» / «مشاهده و انتخاب از ساختار کامل …» ⇒ `Mr`: زبانهٔ اول = گروه حساب انتخاب‌شده، وگرنه `f.group || "expense"`
     * (`defaultGroupId`)؛ سرگروه حساب انتخاب‌شده باز؛ جست‌وجوی خالی.
     */
    fun openPicker() {
        viewModelScope.launch {
            if (pickerItems.isEmpty()) {
                pickerItems = pickerAccounts?.invoke() ?: (accounts ?: getReport.accounts().also { accounts = it })
                    .map { PickerAccount(it, it.parentId == null, null, null) }
                pickerKeys = pickerItems.withIndex().associate { it.value to it.index }
            }
            val sel = selection
            val selectedId = if (sel != null && !sel.isGroup) sel.account?.id else null
            pickerTab = AccountPickerRules.initialGroup(pickerItems, AccountPickerRules.GROUPS, selectedId, sel?.group?.takeIf { it.isNotEmpty() } ?: "expense")
            pickerExpanded = AccountPickerRules.initialExpanded(pickerItems, selectedId)
            pickerQuery = ""
            pickerOpen = true
            render()
        }
    }

    fun closePicker() { pickerOpen = false; render() }

    /** زبانهٔ گروه (`E(id), ee([]), X("")`). */
    fun pickerGroup(group: String) {
        pickerTab = group; pickerExpanded = emptyList(); pickerQuery = ""
        render()
    }

    fun pickerSearch(text: String) { pickerQuery = text; render() }

    /** سرگروه: فقط یکی باز. */
    fun pickerToggle(key: Int) {
        pickerExpanded = AccountPickerRules.toggle(pickerExpanded, pickerItems.getOrNull(key)?.account?.id)
        render()
    }

    /** ردیف حساب (`onSelect` ⇒ `m({type: "account", …})`، بستن). */
    fun pickerChoose(key: Int) {
        val a = pickerItems.getOrNull(key)?.account ?: return
        val match = accounts?.firstOrNull { it.id == a.id && it.name == a.name } ?: accounts?.firstOrNull { it.id == a.id } ?: a
        selection = StatementRules.accountSelection(match)
        pickerOpen = false
        render()
    }

    /** ردیف «کل <گروه>» (`onSelectGroup(U, re.label)` ⇒ `{type: "group", id: "group_"+U, name: "کل "+label, picture: "📊"}`). */
    fun pickerSelectGroup() {
        val g = AccountPickerRules.GROUPS.firstOrNull { it.id == pickerTab } ?: return
        selection = StatementRules.pickerGroupSelection(g.id, g.label)
        pickerOpen = false
        render()
    }

    fun pickAccount(id: String) {
        val a = accounts?.firstOrNull { it.id?.text == id } ?: return
        selection = StatementRules.accountSelection(a)
        pickerOpen = false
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

    fun export() = exportExcel()

    /** «خروجی اکسل (Excel)» (`se`). */
    fun exportExcel() = exportFile(pdf = false)

    /** «خروجی PDF و اشتراک‌گذاری» (`Le`). */
    fun exportPdf() = exportFile(pdf = true)

    /** میزبان فایل را ذخیره کرد (یا نتوانست). */
    fun consumeDownload() { _state.value = _state.value.copy(download = null) }

    /** میزبان متن خلاصه را در کلیپ‌بورد گذاشت. */
    fun consumeClipboard() { _state.value = _state.value.copy(clipboard = null) }

    private var toastJob: Job? = null

    private fun exportFile(pdf: Boolean) {
        val use = edit ?: run { unwired += ReportsUnwiredAction.EXPORT; return }
        val sel = selection ?: return
        viewModelScope.launch {
            val list = accounts ?: getReport.accounts().also { accounts = it }
            val all = docs ?: getReport.documents().also { docs = it }
            val range = StatementRules.period(kind, today().toStorageString())
            val r = StatementRules.report(sel, all, list, range, family, project)
            val items = exportItems(StatementRules.visible(r.rows, search, desc))
            // B144: جمع گردش بدهکار/بستانکار بازه و ماندهٔ پایان بازه (WebView فیلدهای ناموجود `_e` را می‌دهد).
            val totals = StatementExportTotals(r.totalDebits, r.totalCredits, r.closing)
            val m = clock()
            val stamp = ExportStamp(m.timestamp, ExportFileRules.createdAt(m.year, m.month, m.day, m.hour, m.minute), today().toStorageString(), display.numberFormatRaw)
            var clipboard: String? = null
            val file = if (pdf) {
                StatementExportRules.share(sel.name, items, totals, stamp).also { clipboard = it.summary }.file
            } else {
                StatementExportRules.excel(sel.name, items, stamp)
            }
            use.record(file)
            _state.value = _state.value.copy(download = file, clipboard = clipboard, toast = StatementExportRules.toast(sel.name, pdf))
            toastJob?.cancel()
            toastJob = viewModelScope.launch {
                delay(3500)
                _state.value = _state.value.copy(toast = null)
            }
        }
    }

    fun tapDocument(@Suppress("UNUSED_PARAMETER") position: Int) { unwired += ReportsUnwiredAction.DOCUMENT_ROW }

    private fun render(reloadDisplay: Boolean = false) {
        job?.cancel()
        val loaded = _state.value.loaded
        val sel = selection
        val picker = if (pickerOpen) pickerUi(sel) else null
        val kind = kind; val search = search; val desc = desc; val settings = settings; val family = family; val project = project
        val showNotes = showNotes; val showMeta = showMeta; val showOpening = showOpening
        val knownAccounts = accounts; val knownDocs = docs
        job = viewModelScope.launch {
            // N25 (B204): خواندن همهٔ اسناد و ساختن صورتحساب در پس‌زمینه؛ فقط انتشار روی رشتهٔ اصلی.
            val (loadedData, next) = BackgroundWork.run {
                if (reloadDisplay || !loaded) {
                    val numFormat = HomeSettings.numberFormat(storedValues)
                    display = HomeSettings(numberFormatRaw = numFormat, themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue)
                }
                val list = knownAccounts ?: getReport.accounts()
                if (logoKeys.isEmpty()) logoKeys = getReport.logoKeys()
                val loadedDocs = if (sel == null) knownDocs else knownDocs ?: getReport.documents()
                val all = if (sel == null) emptyList() else loadedDocs.orEmpty()
                val extra = ExpenseIncomeRules.AccountText { a, k -> getReport.extra(a, k) }
                for (a in list) {
                    if (a.group != "bank" && extra.text(a, "bankName").isNullOrEmpty()) continue
                    val key = ExpenseIncomeRules.logoKey(extra.text(a, "bankName") ?: a.name ?: "", logoKeys) ?: continue
                    if (!logos.containsKey(key)) logos[key] = getReport.logo(key)
                }
                (list to loadedDocs) to state(
                    list, all, sel, kind, today().toStorageString(), search, desc, picker, settings, family, project, showNotes, showMeta, showOpening,
                    display, extra, logoKeys, HashMap(logos),
                )
            }
            // داده فقط روی رشتهٔ اصلی و فقط برای کار لغونشده نگه داشته می‌شود (بارگذاری کهنه پس از `reload` جای دادهٔ تازه را نمی‌گیرد).
            accounts = loadedData.first
            docs = loadedData.second
            val prev = _state.value
            _state.value = next.copy(download = prev.download, clipboard = prev.clipboard, toast = prev.toast)
        }
    }

    /** B158: برگهٔ `Mr` (`hidePinned`؛ ردیف گروه فقط بی متن جست‌وجو `j && !V`). */
    private fun pickerUi(sel: com.maymoney.app.domain.model.StatementSelection?): StatementPickerUi {
        val groups = AccountPickerRules.GROUPS
        val view: AccountPickerView = AccountPickerRules.view(pickerItems, groups, pickerTab, pickerQuery, pickerExpanded, null, hidePinned = true)
        val selectedId = if (sel != null && !sel.isGroup) sel.account?.id else null
        fun item(p: PickerAccount) = PickerItemUi(
            key = pickerKeys[p] ?: -1,
            name = p.account.name.orEmpty(),
            picture = p.account.picture.orEmpty(),
            description = p.description,
            // `Ce = ce === xe.id || c === xe.name` (c = نام انتخاب، حتی گروهی).
            selected = (selectedId != null && p.account.id == selectedId) || (sel != null && p.account.name == sel.name),
            pinned = p.account.pinned == true,
            bankBackground = p.bankLogo?.background,
            bankLogo = p.bankLogo?.image,
        )
        val sheet = AccountPickerUiState(
            title = "گزارش صورتحساب",
            tabs = view.groups.map { PickerTabUi(it.id, it.label, it.iconName, it.id == pickerTab) },
            query = pickerQuery,
            countText = Numbers.toPersianDigits(view.total.toString()) + " سرفصل/حساب",
            pinnedCountText = Numbers.toPersianDigits(view.pinned.size.toString()) + " / ۱۵",
            pinned = view.pinned.map(::item),
            hierarchical = view.hierarchical,
            parents = view.parents.map { PickerParentUi(item(it.item), it.childCount, it.expanded, it.children.map(::item), pickerQuery.isNotEmpty()) },
            flat = view.flat.map(::item),
            groupLabel = view.group.label,
        )
        // 175: «گردش تجمیعی کل سرفصل‌های «X»» ⇒ «کل X» (X = زبانهٔ فعال)؛ شرح زیر آن پنهان.
        val groupSelected = sel != null && sel.isGroup && (sel.id == "group_$pickerTab" || sel.id == pickerTab)
        return StatementPickerUi(pickerTab, sheet, "کل " + view.group.label, groupSelected, pickerQuery.isEmpty())
    }

    companion object {
        /** ردیف‌های دیده‌شده ⇒ اقلام خروجی (`$e`)؛ همان [StatementExportRules.items]. */
        fun exportItems(rows: List<com.maymoney.app.domain.model.StatementRow>): List<StatementExportItem> = StatementExportRules.items(rows)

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
            pickerUi: StatementPickerUi?,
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
