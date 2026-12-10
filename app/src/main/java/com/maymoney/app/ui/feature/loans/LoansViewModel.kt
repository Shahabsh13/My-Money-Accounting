package com.maymoney.app.ui.feature.loans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.InstallmentStatusFilter
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LoanListFilter
import com.maymoney.app.domain.model.LoanPageSource
import com.maymoney.app.domain.model.LoanPageTab
import com.maymoney.app.domain.model.LoanScheduleSelection
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.loans.GetLoanPageUseCase
import com.maymoney.app.domain.usecase.loans.LoanPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «وام‌ها و تسهیلات» / «خرید و اقساط» (۵j، `Sq`). داده را یک‌بار از پایگاه دادهٔ Native می‌خواند
 * و زبانه، وضعیت و زمان‌بندی اقساط را بدون دیتابیس با [LoanPageRules] می‌سازد. هیچ چیز نمی‌نویسد؛ «ثبت وام/قسط
 * جدید»، ویرایش، حذف، «پرداخت»، لغو پرداخت و «ثبت دریافت وجه قرعه» فقط ظاهرند. [today] امروز تهران (`yyyy/MM/dd`).
 */
class LoansViewModel(
    private val getLoanPage: GetLoanPageUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> String,
) : ViewModel() {
    private val _state = MutableStateFlow(LoansUiState())
    val state: StateFlow<LoansUiState> = _state.asStateFlow()

    private var source: LoanPageSource? = null
    private var currency: String = "rial"
    private var numFormat: String? = null

    init {
        refresh()
    }

    /** باز شدن صفحه از «بیشتر»: زبانهٔ وام‌ها، «در حال پرداخت» و فهرست (مثل 195)، سپس خواندن دوباره. */
    fun open() {
        _state.value = _state.value.copy(tab = LoanPageTab.LOANS, filter = LoanListFilter.ACTIVE, schedule = null)
        refresh()
    }

    /** خواندن دوباره از پایگاه داده؛ انتخاب‌ها حفظ می‌شوند. */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            currency = if (storedValues.get(HomeSettings.KEY_CURRENCY)?.rawValue == "toman") "toman" else "rial"
            numFormat = storedValues.get(HomeSettings.KEY_NUM_FORMAT)?.rawValue
                ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT)?.rawValue
            source = getLoanPage(today())
            render(_state.value.copy(loaded = true, themeRaw = theme))
        }
    }

    /** زبانهٔ بالا؛ مثل 195 هر زبانه با «در حال پرداخت» و فهرست باز می‌شود. */
    fun selectTab(tab: LoanPageTab) = render(_state.value.copy(tab = tab, filter = LoanListFilter.ACTIVE, schedule = null))

    fun selectFilter(filter: LoanListFilter) = render(_state.value.copy(filter = filter))

    /** «مشاهده و تسویه اقساط این …»: زمان‌بندی با فیلتر همان مورد. */
    fun openSchedule(loanId: LegacyId?) =
        render(_state.value.copy(schedule = LoanScheduleSelection(loanId, _state.value.schedule?.status ?: InstallmentStatusFilter.ALL)))

    /** «بازگشت به فهرست …». */
    fun closeSchedule() = render(_state.value.copy(schedule = null))

    fun selectScheduleStatus(status: InstallmentStatusFilter) {
        val current = _state.value.schedule ?: return
        render(_state.value.copy(schedule = current.copy(status = status)))
    }

    fun selectScheduleLoan(loanId: LegacyId?) {
        val current = _state.value.schedule ?: return
        render(_state.value.copy(schedule = current.copy(loanId = loanId)))
    }

    private fun money(value: Long): String = Numbers.formatMoney(value.toDouble(), currency, numFormat)

    private fun render(base: LoansUiState) {
        val src = source
        if (src == null) {
            _state.value = base
            return
        }
        val view = LoanPageRules.view(src, base.tab, base.filter, base.schedule)
        val s = view.summary
        val purchase = base.tab == LoanPageTab.PURCHASES
        _state.value = base.copy(
            view = view,
            currencyLabel = Numbers.currencyLabel(currency),
            summaryTexts = listOf(
                money(s.totalValue),
                money(if (purchase) s.downPayments else s.totalRepay),
                money(s.paidAmount),
                money(s.remaining),
            ),
            cards = view.cards.map { card ->
                LoanCardUi(
                    card = card,
                    amountText = money(card.amount),
                    secondText = money(card.secondAmount),
                    paidText = money(card.paidSum) + card.paidCountText,
                    remainingText = money(card.remaining),
                    feeText = card.upfrontFee?.let(::money),
                    fallbackAmountText = card.detailFallbackAmount?.let(::money),
                )
            },
            rows = view.schedule?.rows.orEmpty().map { InstallmentRowUi(it, money(it.amount)) },
        )
    }
}
