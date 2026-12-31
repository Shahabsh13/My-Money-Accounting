package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.ReportAccountMark
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportDayAmount
import com.maymoney.app.domain.model.ReportDrillDown
import com.maymoney.app.domain.model.ReportRangePickerState
import com.maymoney.app.domain.model.ReportRangeStep
import com.maymoney.app.domain.model.ReportsMode
import com.maymoney.app.domain.model.ReportBreakdownView
import com.maymoney.app.domain.model.ReportCategory
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.SimpleReport
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.reports.EditReportsPreferencesUseCase
import com.maymoney.app.domain.usecase.reports.GetReportDrillDownUseCase
import com.maymoney.app.domain.usecase.reports.ReportDayTooltipRules
import com.maymoney.app.domain.usecase.reports.ReportDrillDownListRules
import com.maymoney.app.domain.usecase.reports.ReportDrillDownRules
import com.maymoney.app.domain.usecase.reports.ReportRangePickerRules
import com.maymoney.app.domain.usecase.reports.advanced.AdvancedReportMenuRules
import com.maymoney.app.domain.usecase.reports.advanced.GetReportsModeUseCase
import com.maymoney.app.domain.usecase.reports.GetSimpleReportUseCase
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import com.maymoney.app.domain.usecase.reports.SimpleReportRules
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.feature.home.HomeFormatter
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.maymoney.app.ui.state.BackgroundWork
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * صفحهٔ فقط-خواندنی «گزارش‌ها» (۵h-2، `rq`؛ بند ۹-۲): وضعیت اولیه از `hesabno:simpleReports_*`، گزارش از
 * [GetSimpleReportUseCase] و تم/ارز/جداکننده از `stored_values`. انتخاب دوره، زبانه، نمودار و نمای تفکیک فقط در حافظه
 * می‌ماند (WebView با `__safeSet` ذخیره می‌کند؛ Native هیچ چیز نمی‌نویسد). [today] امروز تهران (`Rt`) و [localToday]
 * امروز دستگاه (برچسب‌های 105).
 *
 * بند ۹-۲ (فاز A، همه در حافظه): حالت «ساده/پیشرفته» از `hesabno:reportsMode` ([getMode]، فقط خواندن؛ تصمیم ۸)، حباب ستون
 * روزانه، انتخابگر «بازه زمانی دلخواه» (`ul`)، صفحهٔ «ریز سرفصل» (`sq`، [getDrillDown]) با دوره، نمودار، حباب و بازهٔ خودش، و
 * منوی پیشرفته. لمس ردیف سند و ردیف‌های منو فقط در [unwired] ثبت می‌شوند.
 *
 * فاز C (C-8b3): با [editPreferences] ترجیح‌ها مثل WebView به‌یاد می‌مانند، فقط در `stored_values` پایگاه پیش‌نمایش: باز شدن صفحه ⇒
 * `hesabno:reports_dateFilter`؛ هر وضعیت گزارش ساده تا وقتی حالت «ساده» دیده می‌شود ⇒ `hesabno:simpleReports_*`؛ لمس «ساده»/«پیشرفته»
 * ⇒ `hesabno:reportsMode`. نوشتن‌ها به ترتیب و بیرون از کار رسم (که لغو می‌شود) انجام می‌شوند. بی [editPreferences] هیچ چیز نوشته
 * نمی‌شود (رفتار فاز A).
 */
class ReportsViewModel(
    private val getSimpleReport: GetSimpleReportUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
    private val localToday: () -> JalaliDate,
    private val getDrillDown: GetReportDrillDownUseCase? = null,
    private val getMode: GetReportsModeUseCase? = null,
    private val bankLogos: BankLogoRepository? = null,
    private val editPreferences: EditReportsPreferencesUseCase? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(ReportsUiState(menu = AdvancedReportMenuRules.entries))
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    /** کارهای فقط-ظاهر فاز A که کاربر زده است (برای آزمون؛ هیچ اثری ندارند). */
    val unwired = mutableListOf<ReportsUnwiredAction>()

    private var settings: SimpleReportSettings? = null
    private var display = HomeSettings()
    private var sheetOpen = false
    private var mode: ReportsMode? = null
    private var advancedReport: String? = null
    private var selectedDay: String? = null
    private var job: Job? = null
    private val writeLock = Mutex()
    private var savedSimple: SimpleReportSettings? = null

    private var drillName: String? = null
    private var drillHeader: ReportRowUi? = null
    private var drillSettings: SimpleReportSettings? = null
    private var drillSelectedDay: String? = null
    private var drillSheetOpen = false
    private var accountList: List<Account>? = null
    private val logoCache = HashMap<String, ByteArray?>()

    private var picker: ReportRangePickerState? = null
    private var lastPicker: ReportRangePickerState? = null
    private var pickerForDrill = false

    init {
        open()
    }

    /** باز کردن صفحه: تنظیمات نمایش دوباره خوانده می‌شود؛ وضعیت انتخاب و حالت در همین نشست حفظ می‌شود. */
    /** فاز C (C-1): پس از ذخیره یا حذف سند از فرم Native، داده از نو خوانده می‌شود و وضعیت نمایش (بازه، زبانه، ریز) می‌ماند. */
    fun reloadData() {
        launchRender(reloadDisplay = false)
    }

    fun open() {
        advancedReport = null
        sheetOpen = false
        selectedDay = null
        closeDrillState()
        picker = null
        savedSimple = null
        persist { it.openPage() }
        launchRender(reloadDisplay = true)
    }

    /** نوشتن ترتیبی ترجیح‌ها (C-8b3)؛ بیرون از [job] تا رسم تازه آن را لغو نکند. */
    private fun persist(write: suspend (EditReportsPreferencesUseCase) -> Unit) {
        val edit = editPreferences ?: return
        viewModelScope.launch { writeLock.withLock { write(edit) } }
    }

    /** `useEffect` ذخیرهٔ `rq`: فقط وقتی گزارش ساده دیده می‌شود و وضعیت عوض شده است. */
    private fun persistSimple(mode: ReportsMode, s: SimpleReportSettings) {
        if (mode != ReportsMode.SIMPLE || s == savedSimple || editPreferences == null) return
        savedSimple = s
        persist { it.saveSimpleReport(s) }
    }

    fun previous() = update { ReportPeriodRules.previous(it, todayKey()) }

    fun next() = update { ReportPeriodRules.next(it, todayKey()) }

    fun selectSide(side: ReportSide) = update { it.copy(side = side) }

    fun selectChartMode(mode: ReportChartMode) = update { ReportPeriodRules.selectChartMode(it, mode) }

    fun selectBreakdown(view: ReportBreakdownView) = update(keepDay = true) { it.copy(breakdownView = view) }

    fun openSheet() {
        sheetOpen = true
        _state.value = _state.value.copy(sheetOpen = true)
    }

    fun closeSheet() {
        sheetOpen = false
        _state.value = _state.value.copy(sheetOpen = false)
    }

    /** گزینهٔ برگهٔ دوره؛ «بازه زمانی دلخواه» انتخابگر بازه را باز می‌کند (دوره فقط با تأیید عوض می‌شود). */
    fun selectPeriodType(type: ReportPeriodType) {
        sheetOpen = false
        if (type == ReportPeriodType.CUSTOM) {
            val s = settings ?: return
            openPicker(s.custom, forDrill = false)
            return
        }
        update { ReportPeriodRules.selectType(it, type) }
    }

    /**
     * «ساده/پیشرفته». فاز A فقط در حافظه بود (تصمیم ۸ بند ۹ و B1)؛ فاز C (C-8b3) با [editPreferences] مثل WebView
     * `hesabno:reportsMode` را با هر لمس (حتی دکمهٔ فعال) می‌نویسد.
     */
    fun selectMode(value: ReportsMode) {
        persist { it.saveMode(value) }
        if (mode == value) return
        mode = value
        launchRender(reloadDisplay = false)
    }

    /**
     * ردیف منوی پیشرفته: «خلاصه گزارش مالی» (`summary`، بند 9-3) و «گزارش هزینه و درآمد» (`pnl`، بند 9-4) صفحهٔ خودشان را باز
     * می‌کنند ([ReportsUiState.advancedReport]؛ پیش‌نمایش `FinancialSummaryViewModel`/`ExpenseIncomeViewModel` را نشان می‌دهد)؛
     * «گزارش مانده و دارایی‌ها» (`balances`) و «گزارش صورتحساب و گردش» (`statement`، بند 9-5) و «اعضای خانواده و پروژه‌ها» (`family`)
     * و «ترازنامه آزمایشی استاندارد» (`trialBalance`، بند 9-6) هم؛ شناسهٔ ناشناخته فقط ثبت می‌شود.
     */
    fun openAdvancedReport(id: String) {
        if (id !in OPEN_REPORTS) {
            unwired += ReportsUnwiredAction.ADVANCED_REPORT
            return
        }
        advancedReport = id
        _state.value = _state.value.copy(advancedReport = id)
    }

    /** «‹» گزارش پیشرفته یا Back سیستم: بازگشت به منوی پیشرفته. */
    fun closeAdvancedReport() {
        advancedReport = null
        _state.value = _state.value.copy(advancedReport = null)
    }

    /** لمس ستون نمودار روزانه/ماهانه: باز، و لمس دوبارهٔ همان ستون بسته. */
    fun selectDay(dateKey: String) {
        if (drillName != null) {
            drillSelectedDay = ReportDayTooltipRules.toggle(drillSelectedDay, dateKey)
        } else {
            selectedDay = ReportDayTooltipRules.toggle(selectedDay, dateKey)
        }
        launchRender(reloadDisplay = false)
    }

    // ── «ریز سرفصل» ──

    /** لمس ردیف «پولم کجا خرج شده؟/از کجا اومده؟». */
    fun openDrill(name: String) {
        val s = settings ?: return
        if (getDrillDown == null) return
        drillName = name
        drillHeader = _state.value.rows.firstOrNull { it.name == name }
        drillSettings = getDrillDown.initial(s)
        drillSelectedDay = null
        drillSheetOpen = false
        launchRender(reloadDisplay = false)
    }

    /** «بازگشت»، عنوان «گزارش‌ها» یا Back سیستم. */
    fun closeDrill() {
        closeDrillState()
        if (pickerForDrill) picker = null
        launchRender(reloadDisplay = false)
    }

    private fun closeDrillState() {
        drillName = null
        drillHeader = null
        drillSettings = null
        drillSelectedDay = null
        drillSheetOpen = false
    }

    fun drillPrevious() = updateDrill { ReportPeriodRules.previous(it, todayKey()) }

    fun drillNext() = updateDrill { ReportPeriodRules.next(it, todayKey()) }

    fun drillChartMode(mode: ReportChartMode) = updateDrill { ReportPeriodRules.selectChartMode(it, mode) }

    fun openDrillSheet() {
        drillSheetOpen = true
        _state.value = _state.value.copy(drillSheetOpen = true)
    }

    fun closeDrillSheet() {
        drillSheetOpen = false
        _state.value = _state.value.copy(drillSheetOpen = false)
    }

    fun drillPeriodType(type: ReportPeriodType) {
        drillSheetOpen = false
        if (type == ReportPeriodType.CUSTOM) {
            val s = drillSettings ?: return
            openPicker(s.custom, forDrill = true)
            return
        }
        updateDrill { ReportPeriodRules.selectType(it, type) }
    }

    /** لمس ردیف سند: WebView فرم ویرایش را باز می‌کند؛ در فاز A وصل نیست (تصمیم ۲ بند ۹). */
    fun tapDocument(@Suppress("UNUSED_PARAMETER") position: Int) {
        unwired += ReportsUnwiredAction.DOCUMENT_ROW
    }

    // ── «بازه زمانی دلخواه» ──

    private fun openPicker(range: ReportDateRange, forDrill: Boolean) {
        pickerForDrill = forDrill
        picker = ReportRangePickerRules.open(range.start, range.end, todayKey(), lastPicker)
        launchRender(reloadDisplay = false)
    }

    private fun updatePicker(change: (ReportRangePickerState) -> ReportRangePickerState) {
        val p = picker ?: return
        picker = change(p)
        launchRender(reloadDisplay = false)
    }

    fun pickerStep(step: ReportRangeStep) = updatePicker { ReportRangePickerRules.selectStep(it, step) }

    fun pickerPreviousMonth() = updatePicker(ReportRangePickerRules::previousMonth)

    fun pickerNextMonth() = updatePicker(ReportRangePickerRules::nextMonth)

    fun pickerToday() = updatePicker { ReportRangePickerRules.chipToday(it, todayKey()) }

    fun pickerMonthStart() = updatePicker { ReportRangePickerRules.chipMonthStart(it, todayKey()) }

    fun pickerYearStart() = updatePicker { ReportRangePickerRules.chipYearStart(it, todayKey()) }

    /** روز مرحلهٔ ۱ ⇒ مرحلهٔ ۲؛ روز مرحلهٔ ۲ ⇒ تأیید و بستن (`ul`). */
    fun pickerDay(day: Int) {
        val p = picker ?: return
        val (next, range) = ReportRangePickerRules.tapDay(p, day)
        if (range != null) applyRange(next, range) else updatePicker { next }
    }

    fun pickerConfirm() {
        val p = picker ?: return
        applyRange(p, ReportRangePickerRules.confirm(p))
    }

    /** «انصراف»، ✕ یا Back: بی‌تغییر. */
    fun pickerCancel() {
        lastPicker = picker ?: lastPicker
        picker = null
        launchRender(reloadDisplay = false)
    }

    private fun applyRange(state: ReportRangePickerState, range: ReportDateRange) {
        lastPicker = state
        picker = null
        if (pickerForDrill) {
            val s = drillSettings ?: return launchRender(reloadDisplay = false)
            drillSettings = ReportPeriodRules.selectType(s, ReportPeriodType.CUSTOM, range)
            drillSelectedDay = null
        } else {
            val s = settings ?: return launchRender(reloadDisplay = false)
            settings = ReportPeriodRules.selectType(s, ReportPeriodType.CUSTOM, range)
            selectedDay = null
        }
        launchRender(reloadDisplay = false)
    }

    private fun todayKey(): String = today().toStorageString()

    private fun update(keepDay: Boolean = false, change: (SimpleReportSettings) -> SimpleReportSettings) {
        val current = settings ?: return
        settings = change(current)
        if (!keepDay) selectedDay = null
        launchRender(reloadDisplay = false)
    }

    private fun updateDrill(change: (SimpleReportSettings) -> SimpleReportSettings) {
        val current = drillSettings ?: return
        drillSettings = change(current)
        drillSelectedDay = null
        launchRender(reloadDisplay = false)
    }

    private suspend fun logo(candidates: List<String>): ByteArray? {
        val repo = bankLogos ?: return null
        for (c in candidates) {
            val bytes = if (logoCache.containsKey(c)) logoCache[c] else repo.logo(c).also { logoCache[c] = it }
            if (bytes != null) return bytes
        }
        return null
    }

    private fun launchRender(reloadDisplay: Boolean) {
        job?.cancel()
        val sheetOpen = sheetOpen; val selectedDay = selectedDay; val advancedReport = advancedReport
        val drillName = drillName; val drillSettings = drillSettings; val drillHeader = drillHeader; val drillSelectedDay = drillSelectedDay
        val drillSheetOpen = drillSheetOpen; val picker = picker
        job = viewModelScope.launch {
            // N25 (B204): گزارش ساده/ماهانه، ریز سرفصل و قالب‌بندی در پس‌زمینه؛ فقط انتشار روی رشتهٔ اصلی.
            val next = BackgroundWork.run {
                if (reloadDisplay) {
                    val numFormat = HomeSettings.numberFormat(storedValues)
                    val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
                    display = HomeSettings(numberFormatRaw = numFormat, themeRaw = theme)
                }
                val m = mode ?: (getMode?.invoke() ?: ReportsMode.SIMPLE).also { mode = it }
                val s = settings ?: getSimpleReport.settings(todayKey()).also { settings = it }
                persistSimple(m, s)
                val report = getSimpleReport(s, todayKey())
                var ui = state(report, display, localToday(), sheetOpen, selectedDay).copy(
                    advanced = m == ReportsMode.ADVANCED, menu = AdvancedReportMenuRules.entries, advancedReport = advancedReport,
                )
                val name = drillName
                val ds = drillSettings
                val drillUseCase = getDrillDown
                if (name != null && ds != null && drillUseCase != null) {
                    val d = drillUseCase(name, ds, todayKey())
                    val accounts = accountList ?: drillUseCase.accounts().also { accountList = it }
                    val marks = HashMap<String, ReportAccountMark>()
                    val logos = HashMap<String, ByteArray?>()
                    for (r in d.rows) {
                        val bank = ReportDrillDownListRules.bankLabel(r.source.document)
                        if (bank !in marks) {
                            val mark = ReportDrillDownListRules.mark(bank, accounts)
                            marks[bank] = mark
                            logos[bank] = logo(mark.logoCandidates)
                        }
                    }
                    val header = drillHeader ?: ui.rows.firstOrNull { it.name == name }
                    ui = ui.copy(drill = drillState(d, header, display, localToday(), drillSelectedDay, marks, logos), drillSheetOpen = drillSheetOpen)
                }
                val p = picker
                if (p != null) ui = ui.copy(picker = pickerState(p, todayKey(), localToday()))
                ui
            }
            _state.value = next
        }
    }

    companion object {
        /** گزارش‌های پیشرفته‌ای که صفحهٔ Native دارند (9-3 خلاصه، 9-4 هزینه و درآمد، 9-5 مانده‌ها و صورتحساب، 9-6 خانواده/پروژه‌ها و ترازنامه). */
        val OPEN_REPORTS = setOf("summary", "pnl", "balances", "statement", "family", "trialBalance")

        private val lucideNames = Regex("^(Landmark|Banknote|Wallet|TrendingUp|TrendingDown|User|Users|Gem|HandCoins|Scale)$", RegexOption.IGNORE_CASE)
        private val cashName = Regex("صندوق|تنخواه|کیف پول")

        /** آیکون lucide برای نام `nq`. */
        fun icon(key: String): Lucide = when (key) {
            "heart-pulse" -> Lucide.HeartPulse
            "utensils" -> Lucide.Utensils
            "shopping-bag" -> Lucide.ShoppingBag
            "shirt" -> Lucide.Shirt
            "house" -> Lucide.House
            "car" -> Lucide.Car
            "wrench" -> Lucide.Wrench
            "gamepad-2" -> Lucide.Gamepad2
            "briefcase" -> Lucide.Briefcase
            "trending-up" -> Lucide.TrendingUp
            "gift" -> Lucide.Gift
            "graduation-cap" -> Lucide.GraduationCap
            "phone" -> Lucide.Phone
            "building-2" -> Lucide.Building2
            "sparkles" -> Lucide.Sparkles
            else -> Lucide.Tag
        }

        fun color(hex: String): Color = Color(0xFF000000 or hex.removePrefix("#").toLong(16))

        /** ردیف تفکیک با قاعدهٔ آیکون `Fh`. */
        fun row(c: ReportCategory, settings: HomeSettings, sharesVisible: Boolean = true): ReportRowUi {
            val account = c.matchedAccount
            val picture = account?.picture?.takeIf { it.isNotEmpty() && !lucideNames.matches(it) }
            val bank = account?.group == "bank"
            val emoji = when {
                bank -> null
                picture != null -> picture
                account?.group == "cash" || cashName.containsMatchIn(c.name) -> "💵"
                else -> null
            }
            return ReportRowUi(
                name = c.name,
                emoji = emoji,
                icon = if (bank || emoji != null) null else icon(c.meta.iconKey),
                bankLogo = bank,
                color = color(c.meta.color),
                percentText = if (sharesVisible) SimpleReportRules.percentText(c.percentage) else null,
                totalText = HomeFormatter.money(c.total, settings),
                widthPercent = if (sharesVisible) SimpleReportRules.rowWidth(c.percentage).toFloat() else null,
            )
        }

        fun state(
            report: SimpleReport,
            settings: HomeSettings,
            localToday: JalaliDate,
            sheetOpen: Boolean = false,
            selectedDay: String? = null,
        ): ReportsUiState {
            val s = report.settings
            val expense = s.side == ReportSide.EXPENSE
            val sideWord = if (expense) "هزینه" else "درآمد"
            val yearly = s.periodType == ReportPeriodType.YEARLY
            val p = report.period
            val (prevH, curH, nextH) = SimpleReportRules.compareHeights(report)
            val y = report.difference
            val summaryKind: String
            val summaryText: String
            val summaryAmount: String
            if (s.chartMode == ReportChartMode.COMPARE) {
                if (yearly) {
                    summaryKind = "fiscal"; summaryText = "سال مالی ${ReportCalendar.fa(s.year)}"; summaryAmount = ""
                } else {
                    summaryKind = "diff"; summaryText = "اختلاف با ${ReportPeriodRules.previousWord(s.periodType)}"
                    summaryAmount = HomeFormatter.money(kotlin.math.abs(y), settings)
                }
            } else {
                summaryKind = "average"
                summaryText = "میانگین $sideWord ${if (yearly) "ماهانه" else "روزانه"} "
                summaryAmount = HomeFormatter.money(report.average, settings)
            }
            val center = if (s.periodType == ReportPeriodType.MONTHLY) ReportCalendar.monthName(s.month) else p.label
            val hasPrevious = !yearly && p.previousName.isNotEmpty()
            val days = report.days.map { ReportDayUi(it.dateKey, it.label, SimpleReportRules.dayHeight(it.amount, report.maxDayAmount).toFloat()) }
            val axis = dailyAxis(s, report.days, localToday)
            return ReportsUiState(
                loaded = true,
                themeRaw = settings.themeRaw,
                periodType = s.periodType,
                side = s.side,
                chartMode = s.chartMode,
                breakdownView = s.breakdownView,
                periodLabel = p.label,
                caption = "$sideWord ${p.label}",
                valueText = HomeFormatter.money(report.value, settings),
                summaryKind = summaryKind,
                summaryText = summaryText,
                summaryAmount = summaryAmount,
                diffIcon = when { y < 0 -> Lucide.ArrowDownRight; y > 0 -> Lucide.ArrowUpRight; else -> Lucide.ArrowLeftRight },
                diffIconRole = when { y < 0 -> "emerald"; y > 0 -> "amber"; else -> "neutral" },
                diffAmountRole = if (expense) { if (y <= 0) "emerald" else "amber" } else { if (y >= 0) "emerald" else "rose" },
                expenseShare = report.expenseShare.toFloat(),
                incomeShare = report.incomeShare.toFloat(),
                yearly = yearly,
                previousHeight = if (hasPrevious) prevH.toFloat() else null,
                currentHeight = curH.toFloat(),
                nextHeight = if (!yearly && p.nextName.isNotEmpty()) nextH.toFloat() else null,
                compareAxisLabel = if (hasPrevious) p.previousName else center,
                compareAxisIsCenter = !hasPrevious,
                days = days,
                dailyAxis = axis,
                dailyToggleLabel = if (yearly) "ماهانه" else "روزانه",
                dailyDisabled = s.periodType == ReportPeriodType.DAILY,
                breakdownTitle = if (expense) "پولم کجا خرج شده؟" else "پولم از کجا اومده؟",
                rows = report.categories.map { row(it, settings, report.sharesVisible) },
                // تصمیم سؤال ۷: با جمع تفکیک ≤ ۰ نمودار دایره‌ای رسم نمی‌شود (فهرست خالی ⇒ بدون Donut).
                slices = if (!report.sharesVisible) emptyList() else SimpleReportRules.donut(report.categories).map {
                    ReportSliceUi(it.startDegrees.toFloat(), it.sweepDegrees.toFloat(), color(it.color), it.fullCircle)
                },
                emptyText = "هیچ تراکنشی برای ${if (expense) "هزینه‌ها" else "درآمدها"} در این دوره ثبت نشده است.",
                sheetOpen = sheetOpen,
                tooltip = if (s.chartMode == ReportChartMode.DAILY) tooltip(report.days, report.maxDayAmount, selectedDay, settings) else null,
            )
        }

        /** برچسب‌های محور نمودار روزانه/ماهانه (`rq` و `sq` یکی‌اند). */
        fun dailyAxis(s: SimpleReportSettings, days: List<ReportDayAmount>, localToday: JalaliDate): List<String> = when (s.periodType) {
            ReportPeriodType.YEARLY -> listOf("اسفند", "شهریور", "فروردین")
            ReportPeriodType.MONTHLY -> listOf(
                "${ReportCalendar.fa(ReportCalendar.daysInMonth(s.year, s.month))} ${ReportCalendar.monthName(s.month)}",
                "۱ ${ReportCalendar.monthName(s.month)}",
            )
            ReportPeriodType.WEEKLY -> listOfNotNull(days.lastOrNull()?.label, days.firstOrNull()?.label)
            // روزانه/دلخواه: برچسب تاریخ کامل با اسکریپت 105 بازنویسی می‌شود.
            else -> listOfNotNull(days.lastOrNull(), days.firstOrNull()).map { RelativeDateLabel.label(it.label, localToday) }
        }

        /** حباب ستون [selectedDay] (`P`/`X` با جایگاه لایهٔ 122). */
        fun tooltip(days: List<ReportDayAmount>, maxDayAmount: Long, selectedDay: String?, settings: HomeSettings): ReportTooltipUi? {
            val t = ReportDayTooltipRules.tooltip(days, maxDayAmount, selectedDay) ?: return null
            return ReportTooltipUi(
                index = t.index, dateKey = t.dateKey, label = t.label,
                amountText = if (t.showsAmount) HomeFormatter.money(t.amount, settings) else "۰",
                anchor = t.anchor, bubbleBottomPercent = t.bubbleBottomPercent.toFloat(),
                lineBottomPercent = t.lineBottomPercent.toFloat(), lineHeightPercent = t.lineHeightPercent.toFloat(),
            )
        }

        /**
         * صفحهٔ «ریز سرفصل» (`sq`): سربرگ از ردیف گزارش ساده ([header])، جمع و اختلاف (`le <= 0` سبز، وگرنه کهربایی، در هر دو طرف)
         * یا «میانگین روزانه/ماهانه»، نمودار و فهرست اسناد با سرگروه تاریخ (121) و نشان حساب (139).
         */
        fun drillState(
            d: ReportDrillDown,
            header: ReportRowUi?,
            settings: HomeSettings,
            localToday: JalaliDate,
            selectedDay: String?,
            marks: Map<String, ReportAccountMark>,
            logos: Map<String, ByteArray?>,
        ): ReportDrillDownUiState {
            val s = d.settings
            val yearly = s.periodType == ReportPeriodType.YEARLY
            val p = d.period
            val (prevH, curH, nextH) = ReportDrillDownRules.compareHeights(d)
            val y = d.difference
            val summaryKind: String
            val summaryText: String
            val summaryAmount: String
            if (s.chartMode == ReportChartMode.COMPARE) {
                if (yearly) {
                    summaryKind = "fiscal"; summaryText = "سال مالی ${ReportCalendar.fa(s.year)}"; summaryAmount = ""
                } else {
                    summaryKind = "diff"; summaryText = "اختلاف با ${ReportPeriodRules.previousWord(s.periodType)}"
                    summaryAmount = HomeFormatter.money(kotlin.math.abs(y), settings)
                }
            } else {
                summaryKind = "average"
                summaryText = "میانگین ${if (yearly) "ماهانه" else "روزانه"} "
                summaryAmount = HomeFormatter.money(d.averageDaily, settings)
            }
            val center = if (s.periodType == ReportPeriodType.MONTHLY) ReportCalendar.monthName(s.month) else p.label
            val hasPrevious = !yearly && p.previousName.isNotEmpty()
            val chart = ReportsUiState(
                loaded = true,
                themeRaw = settings.themeRaw,
                periodType = s.periodType,
                side = s.side,
                chartMode = s.chartMode,
                breakdownView = s.breakdownView,
                periodLabel = p.label,
                caption = d.caption,
                valueText = HomeFormatter.money(d.value, settings),
                summaryKind = summaryKind,
                summaryText = summaryText,
                summaryAmount = summaryAmount,
                diffIcon = when { y < 0 -> Lucide.ArrowDownRight; y > 0 -> Lucide.ArrowUpRight; else -> Lucide.ArrowLeftRight },
                diffIconRole = when { y < 0 -> "emerald"; y > 0 -> "amber"; else -> "neutral" },
                diffAmountRole = if (y <= 0) "emerald" else "amber",
                yearly = yearly,
                previousHeight = if (hasPrevious) prevH.toFloat() else null,
                currentHeight = curH.toFloat(),
                nextHeight = if (!yearly && p.nextName.isNotEmpty()) nextH.toFloat() else null,
                compareAxisLabel = if (hasPrevious) p.previousName else center,
                compareAxisIsCenter = !hasPrevious,
                days = d.days.map { ReportDayUi(it.dateKey, it.label, SimpleReportRules.dayHeight(it.amount, d.maxDayAmount).toFloat()) },
                dailyAxis = dailyAxis(s, d.days, localToday),
                dailyToggleLabel = if (yearly) "ماهانه" else "روزانه",
                dailyDisabled = s.periodType == ReportPeriodType.DAILY,
                tooltip = if (s.chartMode == ReportChartMode.DAILY) tooltip(d.days, d.maxDayAmount, selectedDay, settings) else null,
            )
            var previousDate = ""
            val rows = d.rows.map { r ->
                val doc = r.source.document
                val date = RelativeDateLabel.label(doc.date, localToday)
                val heading = if (date != previousDate) date else null
                previousDate = date
                val bank = ReportDrillDownListRules.bankLabel(doc)
                val mark = marks[bank] ?: ReportAccountMark(emptyList(), "💵")
                ReportDrillDownRowUi(
                    position = doc.position,
                    dateHeading = heading,
                    bank = bank,
                    logo = logos[bank],
                    glyph = mark.glyph,
                    amountText = HomeFormatter.money(r.amount, settings),
                    invalidAmount = r.invalidAmount,
                    description = ReportDrillDownListRules.description(doc, d.name, bank),
                )
            }
            return ReportDrillDownUiState(
                name = d.name,
                emoji = header?.emoji,
                icon = header?.icon ?: if (header == null) icon("") else null,
                iconColor = header?.color ?: color("#94A3B8"),
                chart = chart,
                title = "تراکنش‌های «${d.name}»",
                countText = "${ReportCalendar.fa(d.rows.size)} مورد",
                rows = rows,
                emptyText = ReportDrillDownRules.EMPTY_TEXT,
            )
        }

        /** انتخابگر بازه برای رسم. */
        fun pickerState(p: ReportRangePickerState, today: String, localToday: JalaliDate): ReportRangePickerUi {
            val grid = ReportRangePickerRules.grid(p, today)
            val start = p.step == ReportRangeStep.START
            return ReportRangePickerUi(
                step = p.step,
                title = if (start) ReportRangePickerRules.TITLE_START else ReportRangePickerRules.TITLE_END,
                hint = if (start) ReportRangePickerRules.HINT_START else ReportRangePickerRules.HINT_END,
                startLabel = RelativeDateLabel.label(p.start, localToday),
                endLabel = RelativeDateLabel.label(p.end, localToday),
                yearText = ReportCalendar.fa(grid.year),
                monthName = grid.monthName,
                leadingBlanks = grid.leadingBlanks,
                days = grid.days,
            )
        }
    }
}
