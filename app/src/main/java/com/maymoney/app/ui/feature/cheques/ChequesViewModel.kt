package com.maymoney.app.ui.feature.cheques

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.ChequePageSource
import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeTypeFilter
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.cheques.GetChequePageUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «مدیریت چک‌ها» (۵i، `B9`). داده را یک‌بار از پایگاه دادهٔ Native می‌خواند و زبانه/فیلتر/جست‌وجو را
 * بدون دیتابیس با [ChequePageRules] اعمال می‌کند. هیچ چیز نمی‌نویسد؛ دکمه‌های تأیید وصول/پاس، «برگشت چک»، «تغییر
 * وضعیت»، «تسویه یا لغو مانده» و «لغو ثبت پرداخت با حساب دیگر» فقط ظاهرند (وصل‌نشده).
 */
class ChequesViewModel(
    private val getChequePage: GetChequePageUseCase,
    private val storedValues: StoredValueRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ChequesUiState())
    val state: StateFlow<ChequesUiState> = _state.asStateFlow()

    private var source: ChequePageSource? = null
    private var currency: String = "rial"
    private var numFormat: String? = null

    init {
        refresh()
    }

    /** خواندن دوباره از پایگاه داده (مثلاً هنگام باز شدن صفحه)؛ انتخاب زبانه/فیلتر/جست‌وجو حفظ می‌شود. */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            currency = if (storedValues.get(HomeSettings.KEY_CURRENCY)?.rawValue == "toman") "toman" else "rial"
            numFormat = storedValues.get(HomeSettings.KEY_NUM_FORMAT)?.rawValue
                ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT)?.rawValue
            source = getChequePage()
            render(_state.value.copy(loaded = true, themeRaw = theme))
        }
    }

    fun selectType(type: ChequeTypeFilter) = render(_state.value.copy(type = type))

    fun selectStatus(status: ChequeStatusFilter) = render(_state.value.copy(status = status))

    fun setQuery(query: String) = render(_state.value.copy(query = query))

    private fun render(base: ChequesUiState) {
        val src = source
        if (src == null) {
            _state.value = base
            return
        }
        val view = ChequePageRules.view(src, base.type, base.status, base.query)
        _state.value = base.copy(
            pendingCountText = ChequePageRules.te(view.pendingCount.toString()),
            cards = view.cards.map { card ->
                ChequeCardUi(
                    card = card,
                    amountText = card.amountSign + Numbers.formatMoney(card.amount?.toDouble(), currency, numFormat),
                    bankLogo = card.bankLogoKey?.let { src.bankLogos[it] },
                )
            },
        )
    }
}
