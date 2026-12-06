package com.maymoney.app.ui.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.HomeCards
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.model.ReceivablesPayables
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.UserProfileRepository
import com.maymoney.app.domain.usecase.GetHomeSummaryUseCase
import com.maymoney.app.domain.usecase.home.GetHomeCardsUseCase
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel خانه (مرحلهٔ ۵ب، فقط-خواندنی). هیچ نوشتنی انجام نمی‌دهد؛ اعداد از use case مرحلهٔ ۴ و
 * تنظیمات نمایشی از `stored_values` (همان کلیدهای localStorage) خوانده می‌شوند.
 */
class HomeViewModel(
    private val getHomeSummary: GetHomeSummaryUseCase,
    private val storedValues: StoredValueRepository,
    private val userProfiles: UserProfileRepository,
    private val today: () -> JalaliDate,
    private val getHomeCards: GetHomeCardsUseCase,
    /** تاریخ میلادی محلی دستگاه برای «سررسید نزدیک» (`new Date()` در اسکریپت 090). */
    private val gregorianToday: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    private var summary: HomeSummary? = null
    private var cards: HomeCards? = null
    private var settings = HomeSettings()

    /** وضعیت فعلی صفحه. */
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** خواندن دوبارهٔ همه‌چیز (مثلاً بعد از مهاجرت). */
    fun refresh() {
        viewModelScope.launch {
            try {
                val date = today()
                settings = HomeSettings(
                    currencyRaw = raw(HomeSettings.KEY_CURRENCY),
                    numberFormatRaw = raw(HomeSettings.KEY_NUM_FORMAT) ?: raw(HomeSettings.KEY_NUMBER_FORMAT),
                    includeCashRaw = raw(HomeSettings.KEY_INCLUDE_CASH),
                    dashboardPeriodRaw = raw(HomeSettings.KEY_DASHBOARD_PERIOD),
                )
                val profile = userProfiles.get()
                val widgets = HomeWidgetConfig.parse(raw(HomeWidgetConfig.KEY)).visibleWidgets()
                val loaded = getHomeSummary(date.toStorageString())
                val loadedCards = getHomeCards(gregorianToday())
                summary = loaded
                cards = loadedCards
                _state.update {
                    it.copy(
                        greetingName = HomeFormatter.greetingName(profile),
                        dateLabel = HomeFormatter.dateLabel(date),
                        hero = HomeFormatter.hero(loaded, settings, it.hidden),
                        cards = cardsUi(loaded, loadedCards, it.hidden),
                        widgets = widgets,
                        errorMessage = null,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.update { it.copy(errorMessage = error.message ?: error::class.java.simpleName) }
            }
        }
    }

    /** دکمهٔ چشم: پنهان/نمایش مبالغ (مثل WebView ذخیره نمی‌شود). */
    fun toggleHidden() {
        _state.update { current ->
            val hidden = !current.hidden
            current.copy(
                hidden = hidden,
                hero = summary?.let { HomeFormatter.hero(it, settings, hidden) },
                cards = summary?.let { s -> cards?.let { c -> cardsUi(s, c, hidden) } },
            )
        }
    }

    private fun cardsUi(summary: HomeSummary, cards: HomeCards, hidden: Boolean): HomeCardsUi =
        HomeFormatter.cards(cards, ReceivablesPayables.of(summary, cards), settings, hidden)

    private suspend fun raw(key: String): String? = storedValues.get(key)?.rawValue
}
