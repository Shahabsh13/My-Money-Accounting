package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ReportBreakdownView
import com.maymoney.app.domain.model.ReportCategory
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.SimpleReport
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.repository.StoredValueRepository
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

/**
 * صفحهٔ سادهٔ فقط-خواندنی «گزارش‌ها» (۵h-2، `rq`): وضعیت اولیه از `hesabno:simpleReports_*`، گزارش از
 * [GetSimpleReportUseCase] و تم/ارز/جداکننده از `stored_values`. انتخاب دوره، زبانه، نمودار و نمای تفکیک فقط در حافظه
 * می‌ماند (WebView با `__safeSet` ذخیره می‌کند؛ Native هیچ چیز نمی‌نویسد). [today] امروز تهران (`Rt`) و [localToday]
 * امروز دستگاه (برچسب‌های 105).
 */
class ReportsViewModel(
    private val getSimpleReport: GetSimpleReportUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
    private val localToday: () -> JalaliDate,
) : ViewModel() {
    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    private var settings: SimpleReportSettings? = null
    private var display = HomeSettings()
    private var sheetOpen = false
    private var job: Job? = null

    init {
        open()
    }

    /** باز کردن صفحه: تنظیمات نمایش دوباره خوانده می‌شود؛ وضعیت انتخاب در همین نشست حفظ می‌شود. */
    fun open() {
        sheetOpen = false
        launchRender(reloadDisplay = true)
    }

    fun previous() = update { ReportPeriodRules.previous(it, todayKey()) }

    fun next() = update { ReportPeriodRules.next(it, todayKey()) }

    fun selectSide(side: ReportSide) = update { it.copy(side = side) }

    fun selectChartMode(mode: ReportChartMode) = update { ReportPeriodRules.selectChartMode(it, mode) }

    fun selectBreakdown(view: ReportBreakdownView) = update { it.copy(breakdownView = view) }

    fun openSheet() {
        sheetOpen = true
        _state.value = _state.value.copy(sheetOpen = true)
    }

    fun closeSheet() {
        sheetOpen = false
        _state.value = _state.value.copy(sheetOpen = false)
    }

    /** گزینهٔ برگهٔ دوره؛ «بازه زمانی دلخواه» انتخابگر بازه را می‌خواهد که هنوز بومی نیست (فقط برگه بسته می‌شود). */
    fun selectPeriodType(type: ReportPeriodType) {
        sheetOpen = false
        if (type == ReportPeriodType.CUSTOM) {
            _state.value = _state.value.copy(sheetOpen = false)
            return
        }
        update { ReportPeriodRules.selectType(it, type) }
    }

    private fun todayKey(): String = today().toStorageString()

    private fun update(change: (SimpleReportSettings) -> SimpleReportSettings) {
        val current = settings ?: return
        settings = change(current)
        launchRender(reloadDisplay = false)
    }

    private fun launchRender(reloadDisplay: Boolean) {
        job?.cancel()
        job = viewModelScope.launch {
            if (reloadDisplay) {
                val numFormat = storedValues.get(HomeSettings.KEY_NUM_FORMAT)?.rawValue
                    ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT)?.rawValue
                val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
                display = HomeSettings(numberFormatRaw = numFormat, themeRaw = theme)
            }
            val s = settings ?: getSimpleReport.settings(todayKey()).also { settings = it }
            val report = getSimpleReport(s, todayKey())
            _state.value = state(report, display, localToday(), sheetOpen)
        }
    }

    companion object {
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
            val dailyAxis = when (s.periodType) {
                ReportPeriodType.YEARLY -> listOf("اسفند", "شهریور", "فروردین")
                ReportPeriodType.MONTHLY -> listOf(
                    "${ReportCalendar.fa(ReportCalendar.daysInMonth(s.year, s.month))} ${ReportCalendar.monthName(s.month)}",
                    "۱ ${ReportCalendar.monthName(s.month)}",
                )
                ReportPeriodType.WEEKLY -> listOfNotNull(report.days.lastOrNull()?.label, report.days.firstOrNull()?.label)
                // روزانه/دلخواه: برچسب تاریخ کامل با اسکریپت 105 بازنویسی می‌شود.
                else -> listOfNotNull(report.days.lastOrNull(), report.days.firstOrNull()).map { RelativeDateLabel.label(it.label, localToday) }
            }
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
                dailyAxis = dailyAxis,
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
            )
        }
    }
}
