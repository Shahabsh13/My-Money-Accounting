package com.maymoney.app.ui.feature.reports

import com.maymoney.app.core.format.AccountCodeDisplay
import com.maymoney.app.core.format.NumberFormatPreference
import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.FinancialSummary
import com.maymoney.app.domain.model.FinancialSummaryChart
import com.maymoney.app.domain.model.FinancialSummaryPeriod
import com.maymoney.app.domain.model.FinancialSummaryPeriodKind
import com.maymoney.app.domain.model.FinancialSummarySelection
import com.maymoney.app.domain.model.FinancialSummarySelectionKind
import com.maymoney.app.domain.model.ReportRangePickerState
import com.maymoney.app.domain.model.ReportRangeStep
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.ReportRangePickerRules
import com.maymoney.app.domain.usecase.reports.advanced.FinancialSummaryPickerRules
import com.maymoney.app.domain.usecase.reports.advanced.FinancialSummaryRules
import com.maymoney.app.domain.usecase.reports.advanced.GetFinancialSummaryUseCase
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.feature.home.HomeFormatter
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «خلاصه گزارش مالی» (`U9`، بند 9-3). هر باز شدن مثل WebView از صفر است (بی انتخاب، «این ماه»)؛ انتخاب حساب
 * (برگهٔ کدینگ)، بازه، بازهٔ دلخواه (همان انتخابگر 9-2)، «مشاهده بیشتر اسناد»، «ستونی/افقی» و رفتن به معین از سرگروه فقط در
 * حافظه‌اند. خلاصه از [getSummary] (قاعده‌های دامنه با تصمیم‌های مالک)؛ هیچ چیز نوشته نمی‌شود. لمس ردیف سند (WebView: فرم ویرایش)
 * فقط در [unwired] ثبت می‌شود (تصمیم ۲ بند ۹).
 */
class FinancialSummaryViewModel(
    private val getSummary: GetFinancialSummaryUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
    private val localToday: () -> JalaliDate,
) : ViewModel() {
    private val _state = MutableStateFlow(FinancialSummaryUiState())
    val state: StateFlow<FinancialSummaryUiState> = _state.asStateFlow()

    /** کارهای فقط-ظاهر فاز A (لمس ردیف سند). */
    val unwired = mutableListOf<ReportsUnwiredAction>()

    private var display = HomeSettings()
    private var accounts: List<Account>? = null
    private var selection: FinancialSummarySelection? = null
    private var kind = FinancialSummaryPeriodKind.THIS_MONTH
    private var customStart = ""
    private var customEnd = ""
    private var expanded = false
    private var horizontal = false
    private var periodSheet = false
    private var pickerOpen = false
    private var pickerGroup = "expense"
    private var pickerQuery = ""
    private var pending: FinancialSummarySelection? = null
    private var pickerExpanded: Int? = null
    private var range: ReportRangePickerState? = null
    private var lastRange: ReportRangePickerState? = null
    private var job: Job? = null

    /** ورود از منوی پیشرفته: وضعیت تازه (`U9` هر بار از نو mount می‌شود). */
    /** فاز C (C-1): پس از ذخیره یا حذف سند از فرم Native، داده از نو خوانده می‌شود و وضعیت نمایش (بازه، زبانه، ریز) می‌ماند. */
    fun reloadData() {
        accounts = null
        render()
    }

    fun open() {
        selection = null
        kind = FinancialSummaryPeriodKind.THIS_MONTH
        customStart = ""
        customEnd = ""
        expanded = false
        horizontal = false
        periodSheet = false
        pickerOpen = false
        pickerGroup = "expense"
        pickerQuery = ""
        pending = null
        pickerExpanded = null
        range = null
        render(reloadDisplay = true)
    }

    // ── برگهٔ کدینگ ──

    /** «انتخاب حساب» یا دکمهٔ حالت خالی (`Fe`): انتخاب فعلی پیش‌انتخاب و گروه آن زبانهٔ فعال است. */
    fun openPicker() {
        pending = selection
        selection?.groupId?.takeIf { it.isNotEmpty() }?.let { pickerGroup = it }
        pickerQuery = ""
        pickerOpen = true
        render()
    }

    fun closePicker() {
        pickerOpen = false
        render()
    }

    fun pickerTab(groupId: String) {
        pickerGroup = groupId
        render()
    }

    fun pickerSearch(query: String) {
        pickerQuery = query
        render()
    }

    fun pickerTop() {
        pending = FinancialSummaryRules.topGroup(pickerGroup)
        render()
    }

    /** لمس ردیف معین: باز/بسته (فقط یکی باز). */
    fun pickerToggle(key: Int) {
        pickerExpanded = if (pickerExpanded == key) null else key
        render()
    }

    /** دایرهٔ ردیف معین (هزینه/درآمد) یا ردیف حساب گروه‌های دیگر / زیرحساب. */
    fun pickerSelect(key: Int, parent: Boolean) {
        val account = accounts?.getOrNull(key) ?: return
        pending = if (parent) FinancialSummaryPickerRules.parent(account) else FinancialSummaryPickerRules.tafsili(account)
        render()
    }

    /** «تأیید و اعمال در گزارش» (`De`). */
    fun pickerConfirm() {
        val p = pending ?: return
        selection = p
        expanded = false
        pickerOpen = false
        render()
    }

    /** «تغییر حساب» (`l(null)`): بازگشت به حالت خالی. */
    fun resetSelection() {
        selection = null
        expanded = false
        render()
    }

    // ── بازه ──

    fun openPeriodSheet() {
        periodSheet = true
        render()
    }

    fun closePeriodSheet() {
        periodSheet = false
        render()
    }

    /** گزینهٔ برگهٔ بازه؛ «بازه دلخواه» انتخابگر را هم باز می‌کند (`f(id); k(!1); id === "custom" && _(!0)`). */
    fun selectPeriod(value: FinancialSummaryPeriodKind) {
        kind = value
        periodSheet = false
        expanded = false
        if (value == FinancialSummaryPeriodKind.CUSTOM) openRange() else render()
    }

    /** دکمهٔ بنفش «تغییر بازه». */
    fun openRange() {
        val t = todayKey()
        val y = t.substringBefore('/')
        range = ReportRangePickerRules.open(customStart.ifEmpty { "$y/01/01" }, customEnd.ifEmpty { t }, t, lastRange)
        render()
    }

    private fun updateRange(change: (ReportRangePickerState) -> ReportRangePickerState) {
        val r = range ?: return
        range = change(r)
        render()
    }

    fun rangeStep(step: ReportRangeStep) = updateRange { ReportRangePickerRules.selectStep(it, step) }

    fun rangePreviousMonth() = updateRange(ReportRangePickerRules::previousMonth)

    fun rangeNextMonth() = updateRange(ReportRangePickerRules::nextMonth)

    fun rangeToday() = updateRange { ReportRangePickerRules.chipToday(it, todayKey()) }

    fun rangeMonthStart() = updateRange { ReportRangePickerRules.chipMonthStart(it, todayKey()) }

    fun rangeYearStart() = updateRange { ReportRangePickerRules.chipYearStart(it, todayKey()) }

    fun rangeDay(day: Int) {
        val r = range ?: return
        val (next, picked) = ReportRangePickerRules.tapDay(r, day)
        if (picked != null) applyRange(next, picked.start, picked.end) else updateRange { next }
    }

    fun rangeConfirm() {
        val r = range ?: return
        val picked = ReportRangePickerRules.confirm(r)
        applyRange(r, picked.start, picked.end)
    }

    /** «انصراف»، ✕ یا Back: بازه بی‌تغییر (گزینهٔ «بازه دلخواه» می‌ماند، مثل WebView). */
    fun rangeCancel() {
        lastRange = range ?: lastRange
        range = null
        render()
    }

    private fun applyRange(state: ReportRangePickerState, start: String, end: String) {
        lastRange = state
        range = null
        customStart = start
        customEnd = end
        kind = FinancialSummaryPeriodKind.CUSTOM
        render()
    }

    // ── صفحه ──

    fun toggleStatement() {
        expanded = !expanded
        render()
    }

    fun selectHorizontal(value: Boolean) {
        horizontal = value
        render()
    }

    /** لمس برش/ستون/ردیف راهنما در سرگروه (`Y`): رفتن به معین همان سرفصل. */
    fun drill(name: String) {
        val s = selection ?: return
        val list = accounts ?: return
        val next = FinancialSummaryRules.drillTo(name, s, list) ?: return
        selection = next
        expanded = false
        render()
    }

    /** «بازگشت به کل هزینه/درآمد» در معین. */
    fun backToTop() {
        val s = selection ?: return
        selection = FinancialSummaryRules.backToTop(s)
        expanded = false
        render()
    }

    /** لمس ردیف صورتحساب: WebView فرم ویرایش را باز نمی‌کند (ردیف کلیک ندارد)؛ در فاز A فقط ثبت. */
    fun tapDocument(@Suppress("UNUSED_PARAMETER") position: Int) {
        unwired += ReportsUnwiredAction.DOCUMENT_ROW
    }

    private fun todayKey(): String = today().toStorageString()

    private fun render(reloadDisplay: Boolean = false) {
        job?.cancel()
        job = viewModelScope.launch {
            if (reloadDisplay || !_state.value.loaded) {
                val numFormat = HomeSettings.numberFormat(storedValues)
                val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
                display = HomeSettings(numberFormatRaw = numFormat, themeRaw = theme)
            }
            val list = accounts ?: getSummary.accounts().also { accounts = it }
            val period = FinancialSummaryRules.period(kind, todayKey(), customStart, customEnd)
            val s = selection
            val summary = if (s != null) getSummary(s, period) else null
            _state.value = state(
                summary, period, s, list, display, localToday(), expanded, horizontal, customStart, customEnd,
            ).copy(
                periodSheetOpen = periodSheet,
                picker = if (pickerOpen) picker(list, pickerGroup, pickerQuery, pending, pickerExpanded) else null,
                rangePicker = range?.let { ReportsViewModel.pickerState(it, todayKey(), localToday()) },
            )
        }
    }

    companion object {
        /** رنگ‌های `uN` (سهم‌ها) به ترتیب. */
        val SHARE_COLORS: List<Color> = listOf(
            "#10b981", "#06b6d4", "#f59e0b", "#ef4444", "#8b5cf6", "#3b82f6", "#ec4899", "#14b8a6", "#f97316", "#6366f1",
        ).map(ReportsViewModel::color)

        /** رنگ زبانهٔ فعال هر گروه (`dN[...].activeTabClass`، `bg-*-500` تیلویند ۴). */
        private val TAB_COLORS = mapOf(
            "expense" to 0xFFFF2056, "income" to 0xFF00BC7D, "bank" to 0xFF00A6F4, "cash" to 0xFFFE9A00,
            "person" to 0xFFAD46FF, "asset" to 0xFF00BBA7, "liability" to 0xFFFF6900, "equity" to 0xFF615FFF,
        )

        private val TAB_ICONS = mapOf(
            "expense" to Lucide.TrendingDown, "income" to Lucide.TrendingUp, "bank" to Lucide.Landmark, "cash" to Lucide.Banknote,
            "person" to Lucide.Users, "asset" to Lucide.Gem, "liability" to Lucide.HandCoins, "equity" to Lucide.BadgeDollarSign,
        )

        /**
         * `Intl.NumberFormat("fa-IR")` محور «مقایسه جزیی» (جداکنندهٔ «٬»). فاز C (C-8b2، B122): [separator] تنظیم «جداسازی ارقام»
         * وقتی ذخیره شده ([NumberFormatPreference.localeSeparator])، پیش‌فرض همان «٬».
         */
        fun axisNumber(value: Long, separator: String = NumberFormatPreference.FA_LOCALE_SEPARATOR): String {
            val digits = NumberFormatPreference.group(kotlin.math.abs(value).toString(), separator)
            return (if (value < 0) "-" else "") + ReportCalendar.fa(digits)
        }

        private fun subLabel(p: FinancialSummaryPeriod, localToday: JalaliDate): String {
            p.monthYear?.let { return it }
            val from = p.subFrom
            val to = p.subTo
            return when {
                from != null && to == null -> "از ${RelativeDateLabel.label(from, localToday)} تا امروز"
                from != null && to != null -> "از ${RelativeDateLabel.label(from, localToday)} تا ${RelativeDateLabel.label(to, localToday)}"
                to != null -> RelativeDateLabel.label(to, localToday)
                else -> p.label
            }
        }

        private fun image(mark: String): ByteArray? {
            if (!mark.startsWith("data:image/")) return null
            val data = mark.substringAfter("base64,", "")
            return if (data.isEmpty()) null else runCatching { Base64.decode(data, Base64.DEFAULT) }.getOrNull()
        }

        /** وضعیت صفحه از خلاصهٔ دامنه ([summary] null یعنی حالت خالی). */
        fun state(
            summary: FinancialSummary?,
            period: FinancialSummaryPeriod,
            selection: FinancialSummarySelection?,
            accounts: List<Account>,
            settings: HomeSettings,
            localToday: JalaliDate,
            expanded: Boolean = false,
            horizontal: Boolean = false,
            customStart: String = "",
            customEnd: String = "",
        ): FinancialSummaryUiState {
            fun money(v: Long) = HomeFormatter.money(v, settings)
            val custom = period.kind == FinancialSummaryPeriodKind.CUSTOM
            val base = FinancialSummaryUiState(
                loaded = true,
                themeRaw = settings.themeRaw,
                selected = summary != null && selection != null,
                selectionName = selection?.name ?: "انتخاب حساب",
                periodKind = period.kind,
                periodLabel = period.label,
                periodSub = subLabel(period, localToday),
                daysText = "${ReportCalendar.fa(period.daysCount)} روز",
                customRangeText = if (!custom) null else if (customStart.isNotEmpty() && customEnd.isNotEmpty()) {
                    "از ${ReportCalendar.fa(customStart)} تا ${ReportCalendar.fa(customEnd)}"
                } else "انتخاب بازه تاریخ در تقویم",
                horizontal = horizontal,
            )
            if (summary == null || selection == null) return base
            val entries = summary.entries
            val shown = if (expanded) entries else entries.take(5)
            val rows = shown.map { e ->
                val doc = e.source.document
                val negative = e.amount < 0
                val mark = FinancialSummaryRules.entryMark(e.title, accounts)
                FinancialSummaryRowUi(
                    position = doc.position,
                    mark = if (mark.startsWith("http") || mark.startsWith("data:")) "📄" else mark,
                    markImage = image(mark),
                    title = e.title,
                    // «• سند #N» کنار تاریخ در مرجع دیده نمی‌شود (لایه‌های DOM آن را برمی‌دارند)؛ مثل مرجع فقط تاریخ.
                    dateText = RelativeDateLabel.label(doc.date, localToday),
                    amountText = (if (negative) "- " else if (e.isIncome) "+ " else "") + money(kotlin.math.abs(e.amount)),
                    tone = if (e.isReversal || negative) "amber" else if (e.isIncome) "emerald" else "plain",
                    invalidAmount = e.invalidAmount,
                    reversalBadge = if (e.isReversal) "اصلاحیه #${ReportCalendar.fa(e.reversalOfDocNumber ?: "")}" else null,
                    reversed = e.isReversed,
                )
            }
            val top = selection.kind == FinancialSummarySelectionKind.TOP_GROUP
            val total = summary.total
            var start = 0f
            val slices = if (summary.chart != FinancialSummaryChart.DRAWN) emptyList() else summary.shares.map { share ->
                val sweep = if (total != 0L) (share.amount.toDouble() / total).toFloat() else 0f
                val ui = FinancialSummarySliceUi(
                    name = share.name,
                    color = SHARE_COLORS[share.colorIndex % SHARE_COLORS.size],
                    start = start,
                    sweep = sweep,
                    label = if (sweep < 0.05f) null else "${FinancialSummaryRules.slicePercent(share, total)}٪",
                    percentText = "(${ReportCalendar.fa(share.percent)}٪)",
                    amountText = money(share.amount),
                )
                start += sweep
                ui
            }
            val bars = summary.bars.mapIndexed { i, share ->
                FinancialSummaryBarUi(
                    name = share.name,
                    heightPercent = summary.barHeights[i].toFloat(),
                    color = SHARE_COLORS[share.colorIndex % SHARE_COLORS.size],
                    amountText = money(share.amount),
                    percentText = "${ReportCalendar.fa(share.percent)}٪",
                )
            }
            val y = summary.difference
            val income = selection.groupId == "income"
            return base.copy(
                balanceText = money(total),
                countText = "${ReportCalendar.fa(entries.size)} قلم سند ثبت‌شده",
                rows = rows,
                moreText = if (entries.size > 5) (if (expanded) "بستن ریز اسناد ↑" else "مشاهده بیشتر اسناد ↓") else null,
                overallName = selection.name,
                overallAmount = money(total),
                backText = if (selection.kind == FinancialSummarySelectionKind.PARENT_CATEGORY) {
                    "بازگشت به ${if (income) "کل درآمد" else "کل هزینه"}"
                } else null,
                hintKind = when (selection.kind) {
                    FinancialSummarySelectionKind.TOP_GROUP -> "top"
                    FinancialSummarySelectionKind.PARENT_CATEGORY -> "parent"
                    else -> null
                },
                hintName = selection.name,
                chart = summary.chart,
                chartMessage = when (summary.chart) {
                    FinancialSummaryChart.EMPTY -> "داده‌ای برای ترسیم نمودار در این بازه ثبت نشده است."
                    FinancialSummaryChart.ADJUSTMENTS -> "به‌دلیل تعدیلات اصلاحی، نمودار دایره‌ای نمایش داده نمی‌شود؛ فهرست مبالغ خالص را ببینید."
                    FinancialSummaryChart.DRAWN -> ""
                },
                slices = slices,
                legend = slices.take(6),
                drillable = top,
                bars = bars,
                axis = if (bars.isEmpty()) emptyList() else summary.axis.map { axisNumber(it, NumberFormatPreference.localeSeparator(settings.numberFormatRaw)) } + "۰",
                detailEmptyText = if (bars.isEmpty()) "داده‌ای برای مقایسه جزیی وجود ندارد." else null,
                compareTitle = "مقایسه با ${period.previousLabel}",
                previousText = money(summary.previousTotal),
                previousLabel = period.previousLabel,
                currentText = money(total),
                currentLabel = period.label,
                changeText = (if (y > 0) "↑ +" else if (y < 0) "↓ " else "") + money(kotlin.math.abs(y)),
                changeRole = if (y > 0) "rose" else if (y < 0) "emerald" else "neutral",
                changePercentText = "(${ReportCalendar.fa(summary.changePercent)}٪)",
                averageTitle = if (income) "متوسط درآمد روزانه" else "متوسط مصرف روزانه",
                averageText = money(summary.averageDaily),
                averageDaysText = "میانگین در ${ReportCalendar.fa(period.daysCount)} روز",
            )
        }

        /** برگهٔ کدینگ برای رسم. */
        fun picker(
            accounts: List<Account>,
            groupId: String,
            query: String,
            pending: FinancialSummarySelection?,
            expanded: Int?,
        ): FinancialSummaryPickerUi {
            val side = FinancialSummaryPickerRules.isSideGroup(groupId)
            fun keyOf(a: Account) = accounts.indexOf(a)
            val rows = FinancialSummaryPickerRules.rows(groupId, accounts, query).map { r ->
                val key = keyOf(r.account)
                val open = side && (expanded == key || query.isNotEmpty())
                FinancialSummaryPickerRowUi(
                    key = key,
                    picture = r.picture,
                    name = r.account.name ?: "",
                    // B197: «کد X» / «کد X • ۰ زیرمجموعه» پنهان (کد حساب هیچ‌جا دیده نمی‌شود)
                    subtitle = AccountCodeDisplay.visible(r.subtitle).orEmpty(),
                    moeinBadge = r.moeinBadge,
                    selected = FinancialSummaryPickerRules.isSelected(
                        pending, if (side) FinancialSummarySelectionKind.PARENT_CATEGORY else FinancialSummarySelectionKind.TAFSILI_ACCOUNT, r.account,
                    ),
                    expandable = side,
                    expanded = open,
                    children = if (!open) emptyList() else r.children.map { c ->
                        FinancialSummaryPickerRowUi(
                            key = keyOf(c.account), picture = c.picture, name = c.account.name ?: "", subtitle = AccountCodeDisplay.visible(c.subtitle).orEmpty(), moeinBadge = false,
                            selected = FinancialSummaryPickerRules.isSelected(pending, FinancialSummarySelectionKind.TAFSILI_ACCOUNT, c.account),
                            expandable = false, expanded = false, children = emptyList(),
                        )
                    },
                )
            }
            return FinancialSummaryPickerUi(
                title = FinancialSummaryPickerRules.TITLE,
                subtitle = FinancialSummaryPickerRules.SUBTITLE,
                query = query,
                tabs = FinancialSummaryPickerRules.groups.map {
                    FinancialSummaryPickerTabUi(it.id, it.label, TAB_ICONS[it.id] ?: Lucide.Tag, it.id == groupId, Color(TAB_COLORS[it.id] ?: 0xFF00BC7D))
                },
                topTitle = FinancialSummaryPickerRules.topTitle(groupId),
                topSelected = pending?.kind == FinancialSummarySelectionKind.TOP_GROUP && pending.groupId == groupId,
                heading = FinancialSummaryPickerRules.heading(groupId),
                side = side,
                rows = rows,
                emptyText = if (!side && rows.isEmpty()) FinancialSummaryPickerRules.NO_ACCOUNT else null,
                footerName = pending?.name ?: FinancialSummaryPickerRules.NOTHING_SELECTED,
                canConfirm = pending != null,
            )
        }
    }
}
