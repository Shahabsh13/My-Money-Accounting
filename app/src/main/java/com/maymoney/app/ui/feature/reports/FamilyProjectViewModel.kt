package com.maymoney.app.ui.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.NumberFormatPreference
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.FamilyProjectEntry
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.FamilyProjectRules
import com.maymoney.app.domain.usecase.reports.advanced.GetFamilyProjectReportUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.maymoney.app.ui.state.BackgroundWork

/**
 * «اعضای خانواده و پروژه‌ها» (لایهٔ 109، بند 9-6)، فقط-خواندنی. هر ورود مثل 109 از نو است (زبانهٔ «پروژه‌ها»، بی انتخاب)؛ زبانه و
 * مورد انتخاب‌شده فقط در حافظه‌اند. WebView هنگام باز شدن کلید قدیمی را در `familyMembers` می‌نویسد (B1)؛ Native فقط می‌خواند.
 * مبالغ با قاعدهٔ همهٔ گزارش‌ها (تصمیم ۴، B4/B9) و واحد همیشه ریال (`hesabno:currency` خوانده نمی‌شود).
 */
class FamilyProjectViewModel(
    private val getReport: GetFamilyProjectReportUseCase,
    private val storedValues: StoredValueRepository,
    private val localToday: () -> JalaliDate,
) : ViewModel() {
    private val _state = MutableStateFlow(FamilyProjectUiState())
    val state: StateFlow<FamilyProjectUiState> = _state.asStateFlow()

    private var type = FamilyProjectRules.PROJECT
    private var selected = ""
    private var themeRaw: String? = null
    /** فاز C (C-8b2): `numFormat || number_format` (B122: جداکنندهٔ مبالغ این گزارش). */
    private var numberFormatRaw: String? = null
    private var data: GetFamilyProjectReportUseCase.Data? = null
    private var job: Job? = null

    fun open() {
        type = FamilyProjectRules.PROJECT
        selected = ""
        data = null
        render(reloadDisplay = true)
    }

    /** زبانهٔ «پروژه‌ها» / «اعضای خانواده»: انتخاب پاک می‌شود (`state.selected = ""`). */
    fun selectTab(value: String) {
        type = if (value == FamilyProjectRules.FAMILY) FamilyProjectRules.FAMILY else FamilyProjectRules.PROJECT
        selected = ""
        render()
    }

    /** لمس مورد: «جزئیات «X»» زیر فهرست. */
    fun select(name: String) {
        selected = name
        render()
    }

    private fun render(reloadDisplay: Boolean = false) {
        job?.cancel()
        val loaded = _state.value.loaded
        val type = type; val selected = selected
        val known = data
        job = viewModelScope.launch {
            // N25 (B204): خواندن اسناد و ساختن گزارش اعضا/پروژه‌ها در پس‌زمینه؛ فقط انتشار روی رشتهٔ اصلی.
            val (d, next) = BackgroundWork.run {
                if (reloadDisplay || !loaded) {
                    themeRaw = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
                    numberFormatRaw = HomeSettings.numberFormat(storedValues)
                }
                val d = known ?: getReport()
                d to state(d, type, selected, themeRaw, localToday(), NumberFormatPreference.localeSeparator(numberFormatRaw))
            }
            data = d
            _state.value = next
        }
    }

    companion object {
        private const val RIAL = "ریال"

        /**
         * `toLocaleString("fa-IR")`: جداکنندهٔ «٬» و منفی «‎−». فاز C (C-8b2، B122): [separator] تنظیم «جداسازی ارقام» وقتی ذخیره
         * شده ([NumberFormatPreference.localeSeparator])؛ پیش‌فرض همان «٬» 109.
         */
        fun digits(value: Long, separator: String = NumberFormatPreference.FA_LOCALE_SEPARATOR): String {
            val text = ReportCalendar.fa(NumberFormatPreference.group(kotlin.math.abs(value).toString(), separator))
            return if (value < 0) "\u200e−$text" else text
        }

        fun state(
            d: GetFamilyProjectReportUseCase.Data,
            type: String,
            selected: String,
            themeRaw: String?,
            localToday: JalaliDate,
            separator: String = NumberFormatPreference.FA_LOCALE_SEPARATOR,
        ): FamilyProjectUiState {
            fun digits(value: Long) = FamilyProjectViewModel.digits(value, separator)
            fun kpi(tone: String, label: String, value: Long, invalid: Boolean = false) =
                FamilyKpiUi(tone, label, digits(value), RIAL, value < 0, invalid)
            val project = type == FamilyProjectRules.PROJECT
            val refund: (String) -> String? = { d.refunds[it] }
            val names = FamilyProjectRules.names(type, if (project) d.projects else d.familyMembers, d.documents)
            val entries: List<FamilyProjectEntry> = FamilyProjectRules.entries(type, names, d.documents, d.accounts, refund)
            val income = entries.sumOf { it.income }
            val expense = entries.sumOf { it.expense }
            val invalid = entries.any { it.invalidAmount }
            val kpis = listOf(
                kpi("income", "دریافت", income, invalid), kpi("expense", "هزینه", expense, invalid), kpi("net", "خالص گردش", income - expense, invalid),
                FamilyKpiUi("docs", "اسناد مرتبط", ReportCalendar.fa(entries.sumOf { it.documents.size }), "", false),
            )
            val chart = FamilyProjectRules.chart(entries).map {
                FamilyChartRowUi(it.name, digits(it.movement), it.totalShare.toFloat(), it.incomeShare.toFloat(), it.expenseShare.toFloat())
            }
            val items = entries.map {
                FamilyItemUi(it.name, ReportCalendar.fa(it.documents.size), digits(it.income), digits(it.expense), it.name == selected, it.invalidAmount)
            }
            val detail = selected.takeIf { it.isNotEmpty() }?.let { name ->
                val entry = FamilyProjectRules.entry(name, type, d.documents, d.accounts, refund)
                val rows = FamilyProjectRules.rows(entry, d.accounts, refund).map { r ->
                    FamilyDetailRowUi(
                        r.position, if (r.date.isEmpty()) "بدون تاریخ" else RelativeDateLabel.label(r.date, localToday), r.title, r.sign, digits(r.amount), r.invalidAmount,
                    )
                }
                FamilyDetailUi(
                    "جزئیات «$name»", ReportCalendar.fa(entry.documents.size),
                    listOf(
                        kpi("income", "دریافت", entry.income, entry.invalidAmount), kpi("expense", "هزینه", entry.expense, entry.invalidAmount),
                        kpi("net", "خالص", entry.net, entry.invalidAmount),
                    ),
                    rows, if (rows.isEmpty()) "برای این مورد سندی ثبت نشده است." else null,
                )
            }
            return FamilyProjectUiState(
                loaded = true, themeRaw = themeRaw, project = project,
                title = if (project) "گزارش پروژه‌ها" else "گزارش اعضای خانواده",
                overviewTitle = if (project) "گردش پروژه‌ها" else "گردش اعضای خانواده",
                badgeCount = ReportCalendar.fa(entries.count { it.documents.isNotEmpty() }),
                kpis = kpis, chart = chart,
                listTitle = if (project) "پروژه‌ها و مراکز هزینه" else "اعضای خانواده",
                listCount = ReportCalendar.fa(names.size), icon = if (project) "📁" else "👥", items = items, detail = detail,
            )
        }
    }
}
