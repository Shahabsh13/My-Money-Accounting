package com.maymoney.app.ui.feature.reports

import com.maymoney.app.core.format.AccountCodeDisplay
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ExpenseIncomeBreakdown
import com.maymoney.app.domain.model.ExpenseIncomeCategory
import com.maymoney.app.domain.model.ExpenseIncomeMonth
import com.maymoney.app.domain.model.ExpenseIncomeReport
import com.maymoney.app.domain.model.ExpenseIncomeRowSign
import com.maymoney.app.domain.model.ExpenseIncomeTotals
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.ExpenseIncomeRules
import com.maymoney.app.domain.usecase.reports.advanced.GetExpenseIncomeReportUseCase
import com.maymoney.app.ui.feature.home.HomeFormatter
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.maymoney.app.ui.state.BackgroundWork

/**
 * صفحهٔ فقط-خواندنی «گزارش هزینه و درآمد» (`V9`، بند 9-4). هر باز شدن مثل WebView از نو است (ماه امروز، «آمار و روند»، طرف
 * هزینه، بانک‌ها)؛ زبانه، ماه (قبل/بعد/«ماه جاری»/برگهٔ ماه و سال)، حباب ستون، جمع/باز شدن روزها، طرف و تفکیک تفصیلی، و
 * بانک/صندوق فقط در حافظه‌اند؛ هیچ چیز نوشته نمی‌شود. لمس ردیف سند (WebView: کاری ندارد) فقط در [unwired] ثبت می‌شود.
 *
 * اصلاح‌های Native در متن‌ها: «روزانه: …» همیشه از ماه نمایش‌داده (B24)، خلاصهٔ صندوق‌ها از صندوق‌ها (B23)، شمار تفصیلی‌ها و
 * «(N سند)» تازه (B27)، و بازگشت از صندوق‌ها به بانک‌ها بی‌خطا (B28).
 */
class ExpenseIncomeViewModel(
    private val getReport: GetExpenseIncomeReportUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
    private val localToday: () -> JalaliDate,
    private val bankLogos: BankLogoRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(ExpenseIncomeUiState())
    val state: StateFlow<ExpenseIncomeUiState> = _state.asStateFlow()

    /** کارهای فقط-ظاهر فاز A (لمس ردیف سند). */
    val unwired = mutableListOf<ReportsUnwiredAction>()

    private var display = HomeSettings()
    private var month: ExpenseIncomeMonth? = null
    private var tab = "stats"
    private var expenseSide = true
    private var drill: String? = null
    private var banks = true
    private var sheet = false
    private var bubble: Pair<Int, Boolean>? = null
    private val collapsed = HashSet<String>()
    private var report: ExpenseIncomeReport? = null
    private val logos = HashMap<String, ByteArray?>()
    private var job: Job? = null

    /** ورود از منوی پیشرفته: وضعیت تازه (`V9` هر بار از نو mount می‌شود). */
    /** فاز C (C-1): پس از ذخیره یا حذف سند از فرم Native، داده از نو خوانده می‌شود و وضعیت نمایش (بازه، زبانه، ریز) می‌ماند. */
    fun reloadData() {
        render(reload = true)
    }

    fun open() {
        month = ExpenseIncomeRules.monthOf(todayKey())
        tab = "stats"
        expenseSide = true
        drill = null
        banks = true
        sheet = false
        bubble = null
        collapsed.clear()
        report = null
        render(reload = true, reloadDisplay = true)
    }

    fun selectTab(value: String) {
        tab = value
        render()
    }

    /** «ماه قبلی» (`W`). */
    fun previousMonth() = shift(-1)

    /** «ماه بعدی» (`ce`). */
    fun nextMonth() = shift(1)

    private fun shift(offset: Int) {
        val m = month ?: return
        month = ExpenseIncomeRules.shift(m, offset)
        render(reload = true)
    }

    /** «ماه جاری» (`re`). */
    fun currentMonth() {
        month = ExpenseIncomeRules.monthOf(todayKey())
        render(reload = true)
    }

    fun openMonthSheet() {
        sheet = true
        render()
    }

    fun closeMonthSheet() {
        sheet = false
        render()
    }

    /** دکمه‌های سال برگه همان سال گزارش را عوض می‌کنند (`N(J => J ± 1)`)، برگه باز می‌ماند. */
    fun sheetYear(delta: Int) {
        val m = month ?: return
        month = ExpenseIncomeRules.month(m.year + delta, m.month)
        render(reload = true)
    }

    /** ماه برگه (`j(J); S(!1)`). */
    fun selectMonth(value: Int) {
        val m = month ?: return
        month = ExpenseIncomeRules.month(m.year, value)
        sheet = false
        render(reload = true)
    }

    /** لمس ستون [column] (۰ ماه قبل، ۱ انتخابی، ۲ بعد): حباب باز/بسته (`z`). */
    fun toggleBar(column: Int, income: Boolean) {
        bubble = if (bubble == column to income) null else column to income
        render()
    }

    fun dismissBubble() {
        if (bubble == null) return
        bubble = null
        render()
    }

    /** سربرگ روز (`Ce`): باز ⇄ بسته (پیش‌فرض باز). */
    fun toggleDay(date: String) {
        if (!collapsed.remove(date)) collapsed += date
        render()
    }

    fun selectSide(expense: Boolean) {
        expenseSide = expense
        drill = null
        render()
    }

    /** لمس سرفصل (برش، راهنما یا ردیف فهرست): تفکیک تفصیلی همان سرفصل (`f(name)`). */
    fun drill(name: String) {
        if (drill != null) return
        drill = name
        render()
    }

    fun backToAll() {
        drill = null
        render()
    }

    fun selectSources(bankTab: Boolean) {
        banks = bankTab
        render()
    }

    /** لمس ردیف سند: WebView کاری نمی‌کند؛ در فاز A فقط ثبت. */
    fun tapDocument(@Suppress("UNUSED_PARAMETER") position: Int) {
        unwired += ReportsUnwiredAction.DOCUMENT_ROW
    }

    private fun todayKey(): String = today().toStorageString()

    private fun render(reload: Boolean = false, reloadDisplay: Boolean = false) {
        job?.cancel()
        val loaded = _state.value.loaded
        val m = month ?: ExpenseIncomeRules.monthOf(todayKey()).also { month = it }
        val tab = tab; val expenseSide = expenseSide; val drill = drill; val banks = banks; val sheet = sheet; val bubble = bubble
        val collapsed = collapsed.toSet()
        val cachedReport = report
        job = viewModelScope.launch {
            // N25 (B204): گزارش ماه (و قالب‌بندی) در پس‌زمینه؛ فقط انتشار روی رشتهٔ اصلی.
            val (r, next) = BackgroundWork.run {
                if (reloadDisplay || !loaded) {
                    val numFormat = HomeSettings.numberFormat(storedValues)
                    val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
                    display = HomeSettings(numberFormatRaw = numFormat, themeRaw = theme)
                }
                val r = if (reload || cachedReport?.month != m) getReport(m) else cachedReport
                val logoBytes = HashMap<String, ByteArray?>()
                for (source in r.banks) {
                    val key = source.logoKey ?: continue
                    logoBytes[key] = if (logos.containsKey(key)) logos[key] else bankLogos?.logo(key).also { logos[key] = it }
                }
                r to state(r, display, localToday(), tab, expenseSide, drill, banks, sheet, bubble, collapsed, logoBytes)
            }
            // گزارش فقط روی رشتهٔ اصلی و فقط برای کار لغونشده نگه داشته می‌شود.
            report = r
            _state.value = next
        }
    }

    companion object {
        /** رنگ‌های `Sx`. */
        val COLORS = ExpenseIncomeRules.COLORS.map(ReportsViewModel::color)

        private fun fixed1(value: Double): String =
            ReportCalendar.fa(java.math.BigDecimal(value).setScale(1, java.math.RoundingMode.HALF_UP).toPlainString().replace('.', '/'))

        private fun fixed0(value: Double): String =
            ReportCalendar.fa(java.math.BigDecimal(value).setScale(0, java.math.RoundingMode.HALF_UP).toPlainString())

        /** وضعیت صفحه از گزارش دامنه. */
        fun state(
            r: ExpenseIncomeReport,
            settings: HomeSettings,
            localToday: JalaliDate,
            tab: String = "stats",
            expenseSide: Boolean = true,
            drill: String? = null,
            banksTab: Boolean = true,
            sheet: Boolean = false,
            bubble: Pair<Int, Boolean>? = null,
            collapsed: Set<String> = emptySet(),
            logos: Map<String, ByteArray?> = emptyMap(),
        ): ExpenseIncomeUiState {
            fun money(v: Long) = HomeFormatter.money(v, settings)
            fun signed(v: Long) = (if (v > 0) "+" else "") + money(v)
            val c = r.current
            val totals = listOf(r.previousTotals, r.current, r.nextTotals)
            val months = listOf(r.previous, r.month, r.next)
            val labels = months.map(ExpenseIncomeRules::label)
            val columns = (0..2).map { i ->
                ExpenseIncomeColumnUi(
                    label = labels[i], caption = when (i) { 0 -> "ماه قبل"; 2 -> "ماه بعد"; else -> null },
                    incomeHeight = r.chartHeights[i * 2], expenseHeight = r.chartHeights[i * 2 + 1], center = i == 1,
                    selectedIncome = bubble == i to true, selectedExpense = bubble == i to false,
                )
            }
            val bubbleUi = bubble?.let { (i, income) ->
                val t: ExpenseIncomeTotals = totals[i]
                ExpenseIncomeBubbleUi(
                    title = "${labels[i]} (${when (i) { 0 -> "ماه قبل"; 1 -> "ماه انتخابی"; else -> "ماه بعد" }})",
                    income = income, incomeText = "+" + money(t.income), expenseText = "-" + money(t.expense),
                    netText = (if (t.net >= 0) "+" else "") + money(t.net), netPositive = t.net >= 0,
                )
            }
            val days = r.days.map { d ->
                ExpenseIncomeDayUi(
                    date = d.date,
                    dateText = RelativeDateLabel.label(d.date, localToday),
                    countText = "(${ReportCalendar.fa(d.documentCount)} سند)",
                    sumText = signed(d.net),
                    sumTone = if (d.net > 0) "emerald" else if (d.net < 0) "rose" else "plain",
                    expanded = d.date !in collapsed,
                    rows = d.rows.map { row ->
                        ExpenseIncomeRowUi(
                            position = row.position, icon = row.icon, iconLabel = row.iconLabel, title = row.title, line = row.line,
                            amountText = when (row.sign) {
                                ExpenseIncomeRowSign.CORRECTION -> "(اصلاحی) -"
                                ExpenseIncomeRowSign.MINUS -> "-"
                                ExpenseIncomeRowSign.PLUS -> "+"
                                // B30: انتقال میان حساب‌های خود بی علامت.
                                ExpenseIncomeRowSign.NEUTRAL -> ""
                            } + money(row.amount),
                            tone = when (row.sign) {
                                ExpenseIncomeRowSign.CORRECTION -> "amber"
                                ExpenseIncomeRowSign.MINUS -> "rose"
                                ExpenseIncomeRowSign.PLUS -> "emerald"
                                ExpenseIncomeRowSign.NEUTRAL -> "neutral"
                            },
                            transfer = row.sign == ExpenseIncomeRowSign.NEUTRAL,
                            kind = if (row.sign == ExpenseIncomeRowSign.CORRECTION) "reversal" else if (row.reversed) "reversed" else "plain",
                            invalidAmount = row.invalidAmount,
                        )
                    },
                )
            }
            val b: ExpenseIncomeBreakdown = drill?.let { r.drills["${if (expenseSide) "expense" else "income"}:$it"] }
                ?: (if (expenseSide) r.expense else r.income).let { top -> if (drill != null) top.copy(parentName = drill, rows = emptyList(), total = 0) else top }
            val drilled = drill != null
            // تصمیم ۷: جمع ≤ ۰ ⇒ دونات، درصد و نوار سهم رسم نمی‌شوند.
            val drawable = b.rows.isNotEmpty() && b.total > 0
            // B29: ردیف‌های منفی (برگشت وجه/اصلاحی) فقط در فهرست؛ دونات و راهنمای آن فقط سهم‌های مثبت (تصمیم ۷).
            val shares = b.rows.filter { it.amount > 0L }
            val positive = shares.sumOf { it.amount }.coerceAtLeast(1L)
            var start = 0f
            val slices = if (!drawable) emptyList() else shares.map { row ->
                val sweep = (row.amount.toDouble() / positive).toFloat()
                val share = row.amount.toDouble() / b.total.coerceAtLeast(1L)
                val ui = ExpenseIncomeSliceUi(COLORS[row.colorIndex % COLORS.size], start, sweep, if (share < 0.07) null else "${fixed0(share * 100)}٪", row.name)
                start += sweep
                ui
            }
            fun category(i: Int, row: ExpenseIncomeCategory, picture: Boolean) = ExpenseIncomeCategoryUi(
                rank = ReportCalendar.fa(i + 1),
                name = row.name,
                // لایهٔ 162: شکلک سرفصل در راهنمای دونات همیشه، در فهرست فقط برای سرفصل‌های کل.
                picture = row.picture?.takeIf { picture && !it.startsWith("http") && !it.startsWith("data:") },
                countText = "(${ReportCalendar.fa(row.count)} سند)",
                amountText = money(row.amount),
                percentText = if (drawable) "(${fixed1(row.percent)}٪)" else null,
                width = if (drawable) minOf(row.percent, 100.0).coerceAtLeast(0.0).toFloat() else 0f,
                color = COLORS[row.colorIndex % COLORS.size],
            )
            val rows = b.rows.mapIndexed { i, row -> category(i, row, !drilled) }
            val legend = shares.take(5).mapIndexed { i, row -> category(i, row, true) }
            val sources = if (banksTab) r.banks else r.cash
            val balance = sources.sumOf { it.balance }
            val outflow = sources.sumOf { it.outflow }
            val inflow = sources.sumOf { it.inflow }
            val sourceInvalid = sources.any { it.invalidAmount }
            return ExpenseIncomeUiState(
                loaded = true,
                themeRaw = settings.themeRaw,
                tab = tab,
                monthText = ExpenseIncomeRules.label(r.month),
                daysText = "${ReportCalendar.fa(r.month.days)} روز",
                kpis = listOf(
                    ExpenseIncomeKpiUi("تراز خالص", "sky", money(c.net), if (c.net >= 0) "emerald" else "rose", if (c.net >= 0) "مازاد دوره" else "کسری دوره", c.invalidCount > 0),
                    ExpenseIncomeKpiUi("هزینه‌ها", "rose", money(c.expense), "rose", "روزانه: ${money(r.dailyAverageExpense)}", c.invalidCount > 0),
                    ExpenseIncomeKpiUi("درآمدها", "emerald", money(c.income), "emerald", "روزانه: ${money(r.dailyAverageIncome)}", c.invalidCount > 0),
                ),
                columns = columns,
                bubble = bubbleUi,
                dayCountText = "${ReportCalendar.fa(c.count)} سند",
                days = days,
                daysEmptyText = if (days.isEmpty()) "هیچ تراکنشی در این ماه ثبت نشده است." else null,
                expenseSide = expenseSide,
                expenseChip = "هزینه‌ها (${money(c.expense)})",
                incomeChip = "درآمدها (${money(c.income)})",
                drillName = drill,
                donutTitle = if (drilled) "سهم تفصیلی‌های $drill" else "سهم سرفصل‌ها از کل",
                // 099: «N حساب تفصیلی» ⇒ «تفصیلی N» (مثل WebView؛ B197)
                donutCount = AccountCodeDisplay.visible("${ReportCalendar.fa(b.rows.size)} ${if (drilled) "حساب تفصیلی" else "سرفصل"}").orEmpty(),
                donutCenter = if (drilled) "سرفصل" else "کل ماه",
                slices = slices,
                legend = if (drawable) legend else emptyList(),
                categoriesEmptyText = if (!drawable) "در این ماه رکوردی ثبت نشده است." else null,
                listTitle = if (drilled) "ریز اقلام تفصیلی سرفصل $drill" else "تفکیک کامل سرفصل‌ها به ترتیب بیشترین مبلغ",
                categories = rows,
                banksActive = banksTab,
                banksChip = "حساب‌های بانکی (${ReportCalendar.fa(r.banks.size)})",
                cashChip = "صندوق‌های نقدی (${ReportCalendar.fa(r.cash.size)})",
                summary = listOf(
                    ExpenseIncomeKpiUi("مانده دوره", "sky", signedPlus(balance, ::money), if (balance >= 0) "emerald" else "rose", "خالص ورودی و خروجی دوره", sourceInvalid),
                    ExpenseIncomeKpiUi("برداشتی", "rose", "-" + money(outflow), "rose", "خروجی دوره", sourceInvalid),
                    ExpenseIncomeKpiUi("واریزی", "emerald", "+" + money(inflow), "emerald", "ورودی دوره", sourceInvalid),
                ),
                sources = sources.map { s ->
                    ExpenseIncomeSourceUi(
                        heading = s.heading, line = s.numberLine, logo = s.logoKey?.let { logos[it] }, cash = s.group == "cash",
                        balanceText = signedPlus(s.balance, ::money), balancePositive = s.balance >= 0,
                        inflowText = "+" + money(s.inflow), outflowText = "-" + money(s.outflow), invalidAmount = s.invalidAmount,
                    )
                },
                sourcesEmptyText = if (sources.isEmpty()) (if (banksTab) "هیچ حساب بانکی تعریف نشده است." else "هیچ صندوق نقدی تعریف نشده است.") else null,
                monthSheet = if (!sheet) null else ExpenseIncomeMonthSheetUi(
                    "سال ${ReportCalendar.fa(r.month.year)}", (1..12).map { ReportCalendar.monthName(it) to (it == r.month.month) },
                ),
            )
        }

        /** «+» برای مقدار نامنفی (`>= 0 ? "+" : ""`). */
        private fun signedPlus(v: Long, money: (Long) -> String) = (if (v >= 0) "+" else "") + money(v)
    }
}
