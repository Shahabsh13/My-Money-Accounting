package com.maymoney.app.ui.feature.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.BudgetPageSource
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.budgets.BudgetPageRules
import com.maymoney.app.domain.usecase.budgets.GetBudgetPageUseCase
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «بودجه‌بندی هوشمند» (۵k، `Mq`). داده را با [GetBudgetPageUseCase] از پایگاه دادهٔ Native می‌خواند
 * و نما را با [BudgetPageRules] می‌سازد. هیچ چیز نمی‌نویسد؛ «افزودن»، «مدل ۵۰-۳۰-۲۰»، «ثبت هزینه در این سرفصل»،
 * ویرایش، حذف و «تعریف سرفصل بودجه» فقط ظاهرند. [today] امروز تهران (`yyyy/MM/dd`).
 */
class BudgetsViewModel(
    private val getBudgetPage: GetBudgetPageUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> String,
) : ViewModel() {
    private val _state = MutableStateFlow(BudgetsUiState())
    val state: StateFlow<BudgetsUiState> = _state.asStateFlow()

    private var source: BudgetPageSource? = null
    private var currency: String = "rial"
    private var numFormat: String? = null

    init {
        refresh()
    }

    /** خواندن دوباره از پایگاه داده (باز شدن صفحه از «بیشتر»). */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            currency = if (storedValues.get(HomeSettings.KEY_CURRENCY)?.rawValue == "toman") "toman" else "rial"
            numFormat = storedValues.get(HomeSettings.KEY_NUM_FORMAT)?.rawValue
                ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT)?.rawValue
            source = getBudgetPage(today())
            render(_state.value.copy(loaded = true, themeRaw = theme))
        }
    }

    private fun money(value: Long): String = Numbers.formatMoney(value.toDouble(), currency, numFormat)

    private fun fa(value: Any): String = ReportCalendar.fa(value)

    private fun render(base: BudgetsUiState) {
        val src = source ?: run { _state.value = base; return }
        val view = BudgetPageRules.view(src)
        val o = view.overview
        _state.value = base.copy(
            view = view,
            periodText = view.monthName + " " + fa(view.year),
            limitText = money(o.limit),
            spentText = money(o.spent),
            remainingText = money(o.remaining),
            percentText = fa(o.percent) + "٪",
            zeroText = money(0),
            daysText = fa(o.daysLeft) + " روز",
            dailyText = money(o.dailyAllowance) + " / روز",
            countText = fa(view.cards.size) + " مورد",
            cards = view.cards.map { c ->
                BudgetCardUi(
                    card = c,
                    percentText = fa(c.percent) + "٪",
                    limitText = money(c.limit),
                    remainingText = money(c.remaining),
                    spentText = money(c.spent),
                )
            },
        )
    }
}
