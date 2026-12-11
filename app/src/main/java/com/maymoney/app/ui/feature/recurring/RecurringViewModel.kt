package com.maymoney.app.ui.feature.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.RecurringFilter
import com.maymoney.app.domain.model.RecurringPageSource
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.recurring.GetRecurringPageUseCase
import com.maymoney.app.domain.usecase.recurring.RecurringPageRules
import com.maymoney.app.domain.usecase.recurring.ShortcutPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «دوره‌ای و میانبرهای سریع» (بند ۳، `Aq` + `P9`). قواعد و میانبرها را با [GetRecurringPageUseCase] یک‌بار
 * می‌خواند و نماها را با [RecurringPageRules] و [ShortcutPageRules] می‌سازد. هیچ چیز نمی‌نویسد؛ زبانه و فیلتر فقط در حافظه‌اند.
 * [today] امروز تهران (`yyyy/MM/dd`).
 */
class RecurringViewModel(
    private val getRecurringPage: GetRecurringPageUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> String,
) : ViewModel() {
    private val _state = MutableStateFlow(RecurringUiState())
    val state: StateFlow<RecurringUiState> = _state.asStateFlow()

    private var source: RecurringPageSource? = null
    private var currency: String? = null
    private var numFormat: String? = null

    init {
        refresh()
    }

    /** باز کردن صفحه روی زبانهٔ [tab] (از «بیشتر»: «دوره‌ای»؛ از «تنظیم میانبرها» خانه: «میانبرهای سریع»)؛ فیلتر از نو. */
    fun open(tab: RecurringTab = RecurringTab.RECURRING) {
        _state.value = _state.value.copy(tab = tab, filter = RecurringFilter.ALL)
        refresh()
    }

    /** خواندن دوباره از پایگاه داده؛ زبانهٔ فعلی می‌ماند و فیلتر مثل WebView از «همه» شروع می‌شود. */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            currency = storedValues.get(HomeSettings.KEY_CURRENCY)?.rawValue
            numFormat = storedValues.get(HomeSettings.KEY_NUM_FORMAT)?.rawValue
                ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT)?.rawValue
            source = getRecurringPage(today())
            render(_state.value.copy(loaded = true, themeRaw = theme, filter = RecurringFilter.ALL))
        }
    }

    /** زبانه‌های «دوره‌ای / میانبرهای سریع» (در WebView دو صفحهٔ جدا با همان نوار زبانه). */
    fun selectTab(tab: RecurringTab) = render(_state.value.copy(tab = tab, filter = RecurringFilter.ALL))

    /** دکمه‌های فیلتر «همه / هزینه‌ها / درآمدها / انتقال‌ها / متوقف‌شده» (فقط نمایش). */
    fun selectFilter(filter: RecurringFilter) = render(_state.value.copy(filter = filter))

    private fun money(value: Double?): String = Numbers.formatMoney(value, currencyValue(), numFormat)

    private fun currencyValue(): String = if (currency?.trim()?.trim('"') == "toman") "toman" else "rial"

    private fun render(base: RecurringUiState) {
        val src = source ?: run { _state.value = base; return }
        val view = RecurringPageRules.view(src.rules, base.filter, src.today)
        val fa = { n: Int -> Numbers.toPersianDigits(n.toString()) }
        _state.value = base.copy(
            view = view,
            cards = view.cards.map { c ->
                RecurringCardUi(c, (if (c.sign.isEmpty()) "" else c.sign + " ") + money(c.amount), c.bankLogoKey?.let { src.bankLogos[it] })
            },
            expenseText = money(view.monthlyExpense),
            incomeText = money(view.monthlyIncome),
            dueText = if (view.dueCount > 0) fa(view.dueCount) else "",
            filterCounts = listOf(view.allCount, view.expenseCount, view.incomeCount, view.transferCount, view.pausedCount).map(fa),
            shortcuts = ShortcutPageRules.view(src.shortcuts, Numbers.currencyLabel(currencyValue()), Numbers.separatorFor(numFormat)),
        )
    }
}
