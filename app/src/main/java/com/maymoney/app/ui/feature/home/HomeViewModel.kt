package com.maymoney.app.ui.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.CategoryBars
import com.maymoney.app.domain.model.CategoryDonut
import com.maymoney.app.domain.model.CategoryPeriod
import com.maymoney.app.domain.model.HomeBank
import com.maymoney.app.domain.model.RecentTransaction
import com.maymoney.app.domain.model.HomeCards
import com.maymoney.app.domain.model.HomeQuickLists
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.model.ReceivablesPayables
import com.maymoney.app.domain.model.TodayTransactions
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.UserProfileRepository
import com.maymoney.app.domain.usecase.profile.ProfileAvatarColors
import com.maymoney.app.domain.usecase.GetHomeSummaryUseCase
import com.maymoney.app.domain.usecase.home.GetCategoryBarsUseCase
import com.maymoney.app.domain.usecase.home.GetCategoryDonutUseCase
import com.maymoney.app.domain.usecase.home.GetHomeBanksUseCase
import com.maymoney.app.domain.usecase.home.GetRecentTransactionsUseCase
import com.maymoney.app.domain.usecase.home.GetHomeCardsUseCase
import com.maymoney.app.domain.usecase.home.GetHomeQuickListsUseCase
import com.maymoney.app.domain.usecase.home.GetTodayTransactionsUseCase
import com.maymoney.app.domain.usecase.home.EditHomeDisplayUseCase
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.ui.state.AmountsVisibility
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
    private val getTodayTransactions: GetTodayTransactionsUseCase,
    private val getCategoryBars: GetCategoryBarsUseCase,
    private val getCategoryDonut: GetCategoryDonutUseCase,
    private val getQuickLists: GetHomeQuickListsUseCase,
    private val getHomeBanks: GetHomeBanksUseCase,
    private val getRecentTransactions: GetRecentTransactionsUseCase,
    /** «امروز» شمسی در منطقهٔ زمانی دستگاه (اسکریپت 159 با `new Date()`). */
    private val localToday: () -> JalaliDate = today,
    /** تاریخ میلادی محلی دستگاه برای «سررسید نزدیک» (`new Date()` در اسکریپت 090). */
    private val gregorianToday: () -> LocalDate = { LocalDate.now() },
    /** فاز C (C-8b): منوی «…» (حذف ویجت) و دکمهٔ تم؛ بی آن خانه مثل ۵ب فقط‌خواندنی است. */
    private val editDisplay: EditHomeDisplayUseCase? = null,
    /** فاز C (C-8b2): وضعیت چشم مشترک با فهرست تراکنش‌ها (فقط حافظه، مثل `x` ریشهٔ WebView). */
    private val visibility: AmountsVisibility = AmountsVisibility(),
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState(hidden = visibility.hidden.value))
    private var summary: HomeSummary? = null
    private var cards: HomeCards? = null
    private var settings = HomeSettings()
    private var todayItems: TodayTransactions? = null
    private var widgetConfig = HomeWidgetConfig.parse(null)
    private var bars: CategoryBars? = null
    private var barsPeriod = CategoryPeriod.Days30
    private var barsExpense = true
    private var donut: CategoryDonut? = null
    private var donutPeriod = CategoryPeriod.Days30
    private var donutExpense = true
    private var donutSelected: Int? = null
    private var quickLists: HomeQuickLists? = null
    private var homeBanks: List<HomeBank>? = null
    private var recentItems: List<RecentTransaction>? = null

    /** وضعیت فعلی صفحه. */
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        refresh()
        viewModelScope.launch { visibility.hidden.collect { applyHidden(it) } }
    }

    /** فاز C (C-8b): منوی «…» ویجت [key] باز (null ⇒ بسته). بی [editDisplay] کاری نمی‌کند. */
    fun widgetMenu(key: String?) {
        if (editDisplay == null) return
        _state.update { it.copy(widgetMenu = key) }
    }

    /** «حذف» منوی «…» (`ce`): `hesabno:homeWidgets` با [key] = false، پیام محلی و خواندن دوباره. */
    fun removeWidget(key: String) {
        val e = editDisplay ?: return
        _state.update { it.copy(widgetMenu = null) }
        viewModelScope.launch {
            val text = e.removeWidget(key)
            _state.update { it.copy(homeToast = HomeToastUi.of(text)) }
            refresh()
        }
    }

    /** دکمهٔ تم سربرگ (`N`): `hesabno:theme` برعکس، پیام سراسری و خواندن دوباره. */
    fun toggleTheme() {
        val e = editDisplay ?: return
        viewModelScope.launch {
            val (_, text) = e.toggleTheme()
            _state.update { it.copy(toast = TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(text))) }
            refresh()
        }
    }

    /** پیام کوتاه محلی خانه از بیرون (پنجرهٔ «تنظیمات صفحه اول» باز از منوی «…»). */
    fun showToast(toast: HomeToastUi) {
        _state.update { it.copy(homeToast = toast) }
    }

    fun consumeHomeToast(id: Long) {
        _state.update { if (it.homeToast?.id == id) it.copy(homeToast = null) else it }
    }

    fun consumeToast() {
        _state.update { it.copy(toast = null) }
    }

    /** خواندن دوبارهٔ همه‌چیز (مثلاً بعد از مهاجرت). */
    fun refresh() {
        viewModelScope.launch {
            try {
                val date = today()
                settings = HomeSettings(
                    numberFormatRaw = HomeSettings.numberFormat(storedValues),
                    includeCashRaw = raw(HomeSettings.KEY_INCLUDE_CASH),
                    dashboardPeriodRaw = raw(HomeSettings.KEY_DASHBOARD_PERIOD),
                    themeRaw = raw(HomeSettings.KEY_THEME),
                )
                val profile = userProfiles.get()
                widgetConfig = HomeWidgetConfig.parse(raw(HomeWidgetConfig.KEY))
                val widgets = widgetConfig.visibleWidgets()
                val loaded = getHomeSummary(date.toStorageString())
                val loadedCards = getHomeCards(gregorianToday())
                val loadedToday = getTodayTransactions(date.toStorageString())
                val loadedBars = getCategoryBars(barsPeriod, date, localToday())
                bars = loadedBars
                val loadedDonut = getCategoryDonut(donutPeriod, date)
                donut = loadedDonut
                val loadedLists = getQuickLists()
                quickLists = loadedLists
                val loadedBanks = getHomeBanks(loaded.banks)
                homeBanks = loadedBanks
                val loadedRecent = getRecentTransactions()
                recentItems = loadedRecent
                summary = loaded
                cards = loadedCards
                todayItems = loadedToday
                _state.update {
                    it.copy(
                        themeRaw = settings.themeRaw,
                        greetingName = HomeFormatter.greetingName(profile),
                        // تصمیم ۸ بند ۸: آواتار سربرگ مثل `i9` (`avatarEmoji || "👤"`، جدول ۹ رنگی `Jj`؛ کلید ناشناخته ⇒ زمردی).
                        avatarEmoji = profile?.avatarEmoji.orEmpty().ifEmpty { ProfileAvatarColors.DEFAULT_EMOJI },
                        avatarColor = ProfileAvatarColors.of(profile?.avatarColor).id,
                        dateLabel = HomeFormatter.dateLabel(date),
                        hero = HomeFormatter.hero(loaded, settings, it.hidden),
                        cards = cardsUi(loaded, loadedCards, it.hidden),
                        widgets = widgets,
                        today = todayUi(loadedToday, it.hidden),
                        categoryBars = HomeFormatter.categoryBars(loadedBars, barsExpense, settings, it.hidden),
                        categoryDonut = donutUi(loadedDonut, it.hidden),
                        shortcuts = HomeFormatter.shortcuts(loadedLists.shortcuts, settings, it.hidden),
                        recurring = HomeFormatter.recurring(loadedLists.recurring, settings, it.hidden),
                        loans = HomeFormatter.loans(loadedLists.activeLoans, loadedCards.remainingInstallments, settings, it.hidden),
                        banks = HomeFormatter.banks(loadedBanks, settings, it.hidden),
                        recent = HomeFormatter.recent(loadedRecent, localToday(), settings, it.hidden),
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

    /** دکمهٔ چشم: پنهان/نمایش مبالغ (مثل WebView ذخیره نمی‌شود)؛ فاز C (C-8b2): همان وضعیت فهرست تراکنش‌ها. */
    fun toggleHidden() {
        visibility.toggle()
        applyHidden(visibility.hidden.value)
    }

    private fun applyHidden(hidden: Boolean) {
        _state.update { current ->
            if (current.hidden == hidden) return@update current
            current.copy(
                hidden = hidden,
                hero = summary?.let { HomeFormatter.hero(it, settings, hidden) },
                cards = summary?.let { s -> cards?.let { c -> cardsUi(s, c, hidden) } },
                today = todayItems?.let { todayUi(it, hidden) },
                categoryBars = bars?.let { HomeFormatter.categoryBars(it, barsExpense, settings, hidden) },
                categoryDonut = donut?.let { donutUi(it, hidden) },
                shortcuts = quickLists?.let { HomeFormatter.shortcuts(it.shortcuts, settings, hidden) },
                recurring = quickLists?.let { HomeFormatter.recurring(it.recurring, settings, hidden) },
                loans = quickLists?.let { q -> cards?.let { c -> HomeFormatter.loans(q.activeLoans, c.remainingInstallments, settings, hidden) } },
                banks = homeBanks?.let { HomeFormatter.banks(it, settings, hidden) },
                recent = recentItems?.let { HomeFormatter.recent(it, localToday(), settings, hidden) },
            )
        }
    }

    /** زبانهٔ بازهٔ نمودار افقی سرفصل‌ها (state محلی کامپوننت در WebView؛ ذخیره نمی‌شود). */
    fun selectBarsPeriod(period: CategoryPeriod) {
        if (period == barsPeriod && bars?.period == period) return
        barsPeriod = period
        viewModelScope.launch {
            try {
                val loaded = getCategoryBars(period, today(), localToday())
                if (period != barsPeriod) return@launch
                bars = loaded
                _state.update { it.copy(categoryBars = HomeFormatter.categoryBars(loaded, barsExpense, settings, it.hidden)) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.update { it.copy(errorMessage = error.message ?: error::class.java.simpleName) }
            }
        }
    }

    private fun donutUi(data: CategoryDonut, hidden: Boolean) =
        HomeFormatter.categoryDonut(data, donutExpense, donutSelected, settings, hidden)

    /** زبانهٔ بازهٔ نمودار دایره‌ای (برش انتخاب‌شده می‌ماند، مثل `N9`). */
    fun selectDonutPeriod(period: CategoryPeriod) {
        if (period == donutPeriod && donut?.period == period) return
        donutPeriod = period
        viewModelScope.launch {
            try {
                val loaded = getCategoryDonut(period, today())
                if (period != donutPeriod) return@launch
                donut = loaded
                _state.update { it.copy(categoryDonut = donutUi(loaded, it.hidden)) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.update { it.copy(errorMessage = error.message ?: error::class.java.simpleName) }
            }
        }
    }

    /** زبانهٔ هزینه/درآمد نمودار دایره‌ای؛ انتخاب برش پاک می‌شود. */
    fun selectDonutMode(expense: Boolean) {
        donutExpense = expense
        donutSelected = null
        _state.update { current -> current.copy(categoryDonut = donut?.let { donutUi(it, current.hidden) }) }
    }

    /** لمس برش یا ردیف: انتخاب یا لغو انتخاب. */
    fun toggleDonutSlice(index: Int) {
        donutSelected = if (donutSelected == index) null else index
        _state.update { current -> current.copy(categoryDonut = donut?.let { donutUi(it, current.hidden) }) }
    }

    /** زبانهٔ هزینه/درآمد نمودار افقی سرفصل‌ها. */
    fun selectBarsMode(expense: Boolean) {
        barsExpense = expense
        _state.update { current -> current.copy(categoryBars = bars?.let { HomeFormatter.categoryBars(it, expense, settings, current.hidden) }) }
    }

    private fun cardsUi(summary: HomeSummary, cards: HomeCards, hidden: Boolean): HomeCardsUi =
        HomeFormatter.cards(cards, ReceivablesPayables.of(summary, cards), settings, hidden)

    private fun todayUi(items: TodayTransactions, hidden: Boolean): HomeTodayUi? = HomeFormatter.today(
        items, widgetConfig.flag("todayExpenses"), widgetConfig.flag("todayIncomes"), settings, hidden,
    )

    private suspend fun raw(key: String): String? = storedValues.get(key)?.rawValue
}
