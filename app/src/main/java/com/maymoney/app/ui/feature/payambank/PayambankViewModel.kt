package com.maymoney.app.ui.feature.payambank

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.domain.model.BankSmsPageSource
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.payambank.BankSmsPageRules
import com.maymoney.app.domain.usecase.payambank.GetBankSmsPageUseCase
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «پیامبانک هوشمند» (۵l، `zq`، زبانهٔ صندوق). پیامک‌های ذخیره‌شدهٔ `bank_sms` را با
 * [GetBankSmsPageUseCase] می‌خواند و نما را با [BankSmsPageRules] می‌سازد. هیچ چیز نمی‌نویسد و پیامک گوشی را نمی‌خواند؛
 * فیلتر و جست‌وجو فقط در حافظه‌اند. [today] امروز تهران (`yyyy/MM/dd`).
 */
class PayambankViewModel(
    private val getBankSmsPage: GetBankSmsPageUseCase,
    private val storedValues: StoredValueRepository,
    private val today: () -> String,
) : ViewModel() {
    private val _state = MutableStateFlow(PayambankUiState())
    val state: StateFlow<PayambankUiState> = _state.asStateFlow()

    private var source: BankSmsPageSource? = null
    private var separator: String = "،"

    init {
        refresh()
    }

    /** خواندن دوباره از پایگاه داده (باز شدن صفحه از «بیشتر»)؛ فیلتر و جست‌وجو مثل WebView از نو شروع می‌شوند. */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            val toman = storedValues.get(HomeSettings.KEY_CURRENCY)?.rawValue == "toman"
            val format = storedValues.get(HomeSettings.KEY_NUM_FORMAT)?.rawValue
                ?: storedValues.get(HomeSettings.KEY_NUMBER_FORMAT)?.rawValue
            separator = when (format) {
                "slash" -> "/"
                "space" -> " "
                "standard" -> ","
                else -> "،"
            }
            source = getBankSmsPage(today())
            render(
                PayambankUiState(loaded = true, themeRaw = theme, currencyLabel = if (toman) "تومان" else "ریال"),
            )
        }
    }

    /** دکمه‌های فیلتر «همه / آماده ثبت / برداشت / واریز» (فقط نمایش). */
    fun selectFilter(filter: BankSmsFilter) = render(_state.value.copy(filter = filter))

    /** کادر «جستجو» (فقط نمایش). */
    fun setQuery(query: String) = render(_state.value.copy(query = query))

    private fun render(base: PayambankUiState) {
        val src = source ?: run { _state.value = base; return }
        val view = BankSmsPageRules.view(src, base.filter, base.query, separator)
        _state.value = base.copy(
            view = view,
            pendingText = if (view.pendingCount > 0) ReportCalendar.fa(view.pendingCount) else "",
        )
    }
}
