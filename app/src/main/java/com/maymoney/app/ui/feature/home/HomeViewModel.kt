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
import com.maymoney.app.domain.usecase.reports.advanced.ExpenseIncomeRules
import com.maymoney.app.domain.usecase.reports.advanced.GetBalancesReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.StatementRules
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BankBalance
import com.maymoney.app.domain.model.HomeBreakdownEntry
import com.maymoney.app.domain.usecase.home.GetHomeBreakdownUseCase
import com.maymoney.app.domain.usecase.home.HomeBreakdownRules
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportStamp
import com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase
import com.maymoney.app.domain.usecase.exports.ExportFileRules
import com.maymoney.app.domain.usecase.exports.StatementExportRules
import com.maymoney.app.domain.model.NotificationEntry
import com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase
import com.maymoney.app.ui.feature.exported.ExportClock
import com.maymoney.app.ui.feature.exported.ExportMoment
import com.maymoney.app.ui.feature.reports.AccountStatementPageUi
import com.maymoney.app.ui.feature.reports.StatementViewModel
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.ui.state.AmountsVisibility
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import com.maymoney.app.domain.model.LaunchLockSource
import com.maymoney.app.domain.usecase.lock.LaunchLockRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.maymoney.app.ui.state.BackgroundWork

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
    /**
     * لمس‌های خانه (۲۰۲۶-۱۲-۳۰): سرفصل‌ها، اسناد، فیلدهای کناری و لوگوها برای پنجرهٔ «موجودی نقد و بانک» (`T9`) و صورتحساب
     * تمام‌صفحه (`A9`) با قاعدهٔ «گزارش صورتحساب»؛ null ⇒ صورتحساب بی ردیف (آزمون‌های قدیمی).
     */
    private val report: GetBalancesReportUseCase? = null,
    /** 4b (۲۰۲۶-۱۲-۳۰): اسناد ماه پنجرهٔ «هزینه‌ها و درآمدها» (`D9`)؛ null ⇒ پنجره بی ردیف (آزمون‌های قدیمی). */
    private val breakdown: GetHomeBreakdownUseCase? = null,
    /**
     * «PDF / اشتراک» صورتحساب تمام‌صفحه (`A9`): رکورد در `hesabno:exported_files` (همان برش C-9b)؛ null ⇒ دکمه کاری نمی‌کند
     * (آزمون‌های قدیمی).
     */
    private val exports: EditExportedFilesUseCase? = null,
    private val clock: () -> ExportMoment = ExportClock::now,
    /** زنگ سربرگ: صندوق «مرکز اعلان‌ها و یادآوری‌ها» (000b)؛ null ⇒ صندوق خالی (آزمون‌های قدیمی). */
    private val notifications: NotificationCenterUseCase? = null,
    /** زمان نمایشی اعلان (`toLocaleString("fa-IR")` در منطقهٔ زمانی دستگاه). */
    private val notificationClock: (Long) -> ExportMoment = ExportClock::at,
    /**
     * گام ۷ (پیامک گوشی): مقصد `sms:<id>` فقط وقتی باز می‌شود (و اعلان خوانده می‌شود) که پیامک در صندوق باشد
     * (`navigate(target) && read(id)` در 000b)؛ null ⇒ همیشه (آزمون‌های قدیمی).
     */
    private val smsTargetOpenable: (suspend (String) -> Boolean)? = null,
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
    private var modalTab: String? = null
    private var statementAccountId: String? = null
    private var statementDesc = true
    private var statementExpanded = true
    private var breakdownExpense: Boolean? = null
    private var breakdownEntries: List<HomeBreakdownEntry> = emptyList()
    private val liquidityLogos = HashMap<String, Pair<Long, ByteArray?>>()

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

    // ─── سربرگ: تقویم (116) و «مرکز اعلان‌ها و یادآوری‌ها» (`i9` + 000b) ───────────────────────────────────────────────────────

    /** لمس «مشاهده تقویم و تاریخ امروز» (`B(!0)`). */
    fun openCalendar() { _state.update { it.copy(calendar = HomeFormatter.calendar(today(), settings.themeRaw)) } }

    /** «×» (116، `__hesabnoCloseDashboardCalendar`) یا Back. */
    fun closeCalendar() { _state.update { it.copy(calendar = null) } }

    /** نقطهٔ «خوانده‌نشده» زنگ و فهرست پنجرهٔ باز را دوباره از صندوق می‌خواند (پس از هر اعلان تازه یا بازگشت به برنامه). */
    fun reloadNotifications() {
        val use = notifications ?: return
        viewModelScope.launch {
            val list = use.list()
            _state.update { s -> s.copy(notificationsUnread = list.any { !it.read }, notificationPanel = s.notificationPanel?.let { panel(list) }) }
        }
    }

    /** لمس زنگ (`x(!0)`): فهرست صندوق؛ دیدن فهرست چیزی را خوانده نمی‌کند. */
    fun openNotifications() {
        val use = notifications
        if (use == null) { _state.update { it.copy(notificationPanel = panel(emptyList())) }; return }
        viewModelScope.launch {
            val list = use.list()
            _state.update { it.copy(notificationPanel = panel(list), notificationsUnread = list.any { n -> !n.read }) }
        }
    }

    /** «×» یا «متوجه شدم» (`x(!1)`). */
    fun closeNotifications() { _state.update { it.copy(notificationPanel = null) } }

    /** «خواندن همه» (`readAll`)؛ پنجره باز می‌ماند. */
    fun readAllNotifications() {
        val use = notifications ?: return
        viewModelScope.launch { use.readAll(); reloadNotifications() }
    }

    /**
     * لمس یک اعلان (`open(item)` = `navigate(target) && read(id)`، سپس `x(!1)`): مقصد برای میزبان ([HomeUiState.notificationTarget])،
     * اعلان خوانده و پنجره بسته می‌شود. `home`/`checks`/`loans` همیشه باز می‌شوند؛ `sms:<id>` فقط با پیامک موجود ([smsTargetOpenable]، وگرنه فقط پنجره بسته می‌شود).
     */
    fun openNotification(id: String) {
        val use = notifications ?: return
        viewModelScope.launch {
            // B228: دستهٔ پیامک‌های بانکی ⇒ همه خوانده و صندوق پیامبانک باز می‌شود.
            if (id.startsWith(com.maymoney.app.domain.usecase.notifications.NotificationGroupRules.GROUP_PREFIX)) {
                val group = com.maymoney.app.domain.usecase.notifications.NotificationGroupRules.group(use.list())
                    .firstOrNull { com.maymoney.app.domain.usecase.notifications.NotificationGroupRules.id(it) == id } ?: return@launch
                group.entries.forEach { if (!it.read) use.read(it.id) }
                _state.update {
                    it.copy(notificationPanel = null, notificationTarget = com.maymoney.app.domain.usecase.notifications.NotificationGroupRules.BATCH_TARGET)
                }
                reloadNotifications()
                return@launch
            }
            val item = use.list().firstOrNull { it.id == id } ?: return@launch
            if (item.target.startsWith("sms:") && smsTargetOpenable?.invoke(item.target) == false) {
                _state.update { it.copy(notificationPanel = null) }
                return@launch
            }
            use.read(item.id)
            _state.update { it.copy(notificationPanel = null, notificationTarget = item.target) }
            reloadNotifications()
        }
    }

    /**
     * لمس اعلان سیستمی یادآور (نسخهٔ نصبی؛ `HnNotificationCenter.readNative` + `navigate(target)`): اعلان صندوق با شناسهٔ سیستمی
     * [nativeId] خوانده می‌شود و میزبان به [target] می‌رود. مقصد خالی ⇒ خانه.
     */
    fun openSystemNotification(nativeId: String?, target: String?) {
        val goal = target?.ifBlank { null } ?: "home"
        _state.update { it.copy(notificationPanel = null, calendar = null, notificationTarget = goal) }
        val use = notifications ?: return
        if (nativeId.isNullOrBlank()) return
        viewModelScope.launch {
            if (goal.startsWith("sms:") && smsTargetOpenable?.invoke(goal) == false) return@launch
            use.readNative(nativeId)
            reloadNotifications()
        }
    }

    /** میزبان به مقصد اعلان رفت. */
    fun consumeNotificationTarget() { _state.update { it.copy(notificationTarget = null) } }

    // B228: ردیف‌های فشرده و دستهٔ پیامک‌های بانکی یک بار خواندن (`NotificationGroupRules`).
    private fun panel(list: List<NotificationEntry>) = NotificationPanelUi(
        items = com.maymoney.app.domain.usecase.notifications.NotificationGroupRules.group(list).map { g ->
            val n = g.head
            val m = notificationClock(n.createdAt)
            val second = (Math.floorMod(n.createdAt, 60_000L) / 1000L).toInt()
            val time = HomeFormatter.notificationTime(m.year, m.month, m.day, m.hour, m.minute, second)
            if (g.isBatch) {
                NotificationItemUi(
                    com.maymoney.app.domain.usecase.notifications.NotificationGroupRules.id(g),
                    com.maymoney.app.domain.usecase.notifications.NotificationGroupRules.batchTitle(g),
                    com.maymoney.app.domain.usecase.notifications.NotificationGroupRules.batchAmounts(g),
                    time,
                    g.entries.all { it.read },
                    count = g.entries.size,
                )
            } else {
                NotificationItemUi(n.id, n.title, n.body, time, n.read)
            }
        },
        anyUnread = list.any { !it.read },
        themeRaw = settings.themeRaw,
    )

    /** خواندن دوبارهٔ همه‌چیز (مثلاً بعد از مهاجرت). */
    fun refresh() {
        reloadNotifications()
        viewModelScope.launch {
            try {
                val date = today()
                val barsPeriod = barsPeriod
                val donutPeriod = donutPeriod
                // N25 (B204): همهٔ خواندن‌ها و محاسبهٔ کارت‌ها/ویجت‌ها در پس‌زمینه؛ قالب‌بندی و انتشار روی رشتهٔ اصلی (مثل قبل).
                val bundle = BackgroundWork.run {
                    val loadedSettings = HomeSettings(
                        numberFormatRaw = HomeSettings.numberFormat(storedValues),
                        includeCashRaw = raw(HomeSettings.KEY_INCLUDE_CASH),
                        dashboardPeriodRaw = raw(HomeSettings.KEY_DASHBOARD_PERIOD),
                        themeRaw = raw(HomeSettings.KEY_THEME),
                    )
                    val profile = userProfiles.get()
                    val config = HomeWidgetConfig.parse(raw(HomeWidgetConfig.KEY))
                    val loaded = getHomeSummary(date.toStorageString())
                    HomeLoad(
                        loadedSettings, profile, config, loaded, getHomeCards(gregorianToday()), getTodayTransactions(date.toStorageString()),
                        getCategoryBars(barsPeriod, date, localToday()), getCategoryDonut(donutPeriod, date), getQuickLists(),
                        getHomeBanks(loaded.banks), getRecentTransactions(),
                    )
                }
                settings = bundle.settings
                val profile = bundle.profile
                widgetConfig = bundle.widgetConfig
                val widgets = widgetConfig.visibleWidgets()
                val loaded = bundle.summary
                val loadedCards = bundle.cards
                val loadedToday = bundle.today
                val loadedBars = bundle.bars
                bars = loadedBars
                val loadedDonut = bundle.donut
                donut = loadedDonut
                val loadedLists = bundle.lists
                quickLists = loadedLists
                val loadedBanks = bundle.banks
                homeBanks = loadedBanks
                val loadedRecent = bundle.recent
                recentItems = loadedRecent
                summary = loaded
                cards = loadedCards
                todayItems = loadedToday
                // B213: دکمهٔ قفل سربرگ فقط با قفل روشن و PIN معتبر (همان `LaunchLockRules.start`، بی نوشتن).
                val lockOn = runCatching {
                    LaunchLockRules.start(LaunchLockSource(raw(LaunchLockRules.KEY_LOCK), raw(LaunchLockRules.KEY_PIN), null)).locked
                }.getOrDefault(false)
                _state.update {
                    it.copy(
                        lockAvailable = lockOn,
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
                if (modalTab != null) renderModal()
                if (statementAccountId != null) renderStatement()
                if (breakdownExpense != null) loadBreakdown()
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
        if (modalTab != null || statementAccountId != null) viewModelScope.launch { renderModal(); renderStatement() }
        if (breakdownExpense != null) renderBreakdown()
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

    // ─── لمس‌های خانه (۲۰۲۶-۱۲-۳۰): «موجودی کل» ⇒ `T9`، ردیف ⇒ `A9` ─────────────────────────────────────────────────────────────


    private fun extra(a: Account?, key: String): String? = a?.let { report?.extra?.invoke(it, key) }?.trim()?.takeIf { it.isNotEmpty() }

    /** لمس «موجودی کل» (`L(!0)`): پنجره با زبانهٔ «بانک‌ها» (`useState("bank")` هر بار از نو). */
    fun openBalanceModal() {
        modalTab = "bank"
        viewModelScope.launch { renderModal() }
    }

    fun closeBalanceModal() {
        modalTab = null
        _state.update { it.copy(balanceModal = null) }
    }

    fun balanceTab(tab: String) {
        if (modalTab == null) return
        modalTab = tab
        viewModelScope.launch { renderModal() }
    }

    /** کلید «محاسبه داشبورد» (`Se(!se)`): `hesabno:includeCashInDashboard` = "true"/"false"؛ کارت hero همان دم. */
    fun toggleIncludeCash() {
        val next = !settings.includeCash
        settings = settings.copy(includeCashRaw = next.toString())
        viewModelScope.launch {
            storedValues.save(StoredValue(HomeSettings.KEY_INCLUDE_CASH, next.toString()))
            _state.update { it.copy(hero = summary?.let { s -> HomeFormatter.hero(s, settings, it.hidden) }) }
            renderModal()
        }
    }

    private suspend fun liquidityLogo(name: String): Pair<Long, ByteArray?> = liquidityLogos[name] ?: run {
        val bank = getHomeBanks(listOf(BankBalance(name, 0))).firstOrNull()
        ((bank?.background ?: 0xFFF1F5F9) to bank?.logo).also { liquidityLogos[name] = it }
    }

    private suspend fun renderModal() {
        val tab = modalTab ?: return
        val s = summary ?: return
        val hidden = _state.value.hidden
        fun money(v: Long) = if (hidden) HIDDEN_MODAL else HomeFormatter.money(v, settings)
        val bankTotal = s.banks.sumOf { it.balance }
        val cashTotal = s.cashBoxes.sumOf { it.balance }
        val dashboard = if (settings.includeCash) bankTotal + cashTotal else bankTotal
        val list = if (tab == "bank") s.banks else s.cashBoxes
        val rows = list.mapNotNull { b ->
            val a = b.account ?: return@mapNotNull null
            if (tab == "bank") {
                val card = extra(a, "cardNumber")
                val number = extra(a, "accountNumber")
                val (bg, logo) = liquidityLogo(extra(a, "bankName") ?: b.name)
                HomeLiquidityRowUi(
                    accountId = a.id?.text.orEmpty(), cash = false, name = b.name,
                    sub = when {
                        card != null -> "کارت: " + Numbers.toPersianDigits(card.takeLast(4)) + "••••"
                        number != null -> "حساب: " + Numbers.toPersianDigits(number)
                        else -> "حساب بانکی فعال"
                    },
                    subMuted = card == null && number == null,
                    amountText = money(b.balance), negative = b.balance < 0, logoBackground = bg, logo = logo, emoji = "",
                )
            } else {
                val picture = a.picture?.takeIf { it.isNotEmpty() && !Regex("^(Banknote|Wallet|Landmark)$", RegexOption.IGNORE_CASE).matches(it) }
                HomeLiquidityRowUi(
                    accountId = a.id?.text.orEmpty(), cash = true, name = b.name, sub = extra(a, "description") ?: "صندوق نقدینگی", subMuted = false,
                    amountText = money(b.balance), negative = b.balance < 0, logoBackground = 0, logo = null, emoji = picture ?: "💵",
                )
            }
        }
        val total = if (tab == "bank") bankTotal else cashTotal
        _state.update {
            it.copy(
                balanceModal = HomeBalanceModalUi(
                    tab = tab, includeCash = settings.includeCash, dashboardText = money(dashboard), dashboardNegative = dashboard < 0,
                    bankCount = Numbers.toPersianDigits(s.banks.size.toString()), cashCount = Numbers.toPersianDigits(s.cashBoxes.size.toString()),
                    totalText = money(total), totalNegative = total < 0, rows = rows,
                ),
            )
        }
    }

    /**
     * ردیف پنجره (`c(N)`) یا ردیف ویجت «حساب‌های بانکی» (`U(xt)`): صورتحساب تمام‌صفحهٔ سرفصل [accountId] («جدید به قدیم»،
     * سطر جمع گردش از `hesabno:bankStatementSummaryExpanded`، نبودش = باز).
     */
    fun openAccountStatement(accountId: String) {
        statementAccountId = accountId
        statementDesc = true
        viewModelScope.launch {
            statementExpanded = raw(KEY_STATEMENT_SUMMARY)?.let { it == "true" } ?: true
            renderStatement()
        }
    }

    fun closeAccountStatement() {
        statementAccountId = null
        _state.update { it.copy(accountStatement = null) }
    }

    /** دکمهٔ چیدمان (`u(z => z === "desc" ? "asc" : "desc")`). */
    fun toggleStatementSort() {
        statementDesc = !statementDesc
        viewModelScope.launch { renderStatement() }
    }

    /** باز/بستن سطر جمع گردش (`m`)؛ ذخیره در `hesabno:bankStatementSummaryExpanded`. */
    fun toggleStatementSummary() {
        statementExpanded = !statementExpanded
        viewModelScope.launch {
            storedValues.save(StoredValue(KEY_STATEMENT_SUMMARY, statementExpanded.toString()))
            renderStatement()
        }
    }

    /**
     * «PDF / اشتراک» صورتحساب تمام‌صفحه (`A9` ⇒ `__hesabnoShareOrExportStatement`): فایل `W$` در «فایل‌های خروجی» و برای میزبان
     * ([HomeUiState.statementDownload] ⇒ Downloads) و متن خلاصه برای کلیپ‌بورد ([HomeUiState.statementClipboard]). ردیف‌ها همان
     * چیدمان صفحه‌اند؛ مبالغ پنهان (چشم) خروجی را عوض نمی‌کنند (WebView هم مبلغ واقعی را می‌دهد). A9 پیامی نشان نمی‌دهد.
     */
    fun exportStatementPdf() {
        val id = statementAccountId ?: return
        val use = report ?: return
        val edit = exports ?: return
        val desc = statementDesc
        viewModelScope.launch {
            val accounts = use.accounts()
            val account = accounts.firstOrNull { it.id?.text == id } ?: return@launch
            val todayText = today().toStorageString()
            val r = StatementRules.report(StatementRules.accountSelection(account), use.documents(), accounts, StatementRules.period("all", todayText))
            val m = clock()
            val stamp = ExportStamp(m.timestamp, ExportFileRules.createdAt(m.year, m.month, m.day, m.hour, m.minute), todayText, settings.numberFormatRaw)
            val out = StatementExportRules.accountStatementShare(account.name.orEmpty(), r, desc, stamp)
            edit.record(out.file)
            _state.update { it.copy(statementDownload = out.file, statementClipboard = out.summary) }
        }
    }

    /** میزبان فایل صورتحساب را در Downloads نوشت (یا نتوانست). */
    fun consumeStatementDownload() { _state.update { it.copy(statementDownload = null) } }

    /** میزبان متن خلاصه را در کلیپ‌بورد گذاشت. */
    fun consumeStatementClipboard() { _state.update { it.copy(statementClipboard = null) } }

    private suspend fun renderStatement() {
        val id = statementAccountId ?: return
        val use = report
        val accounts = use?.accounts().orEmpty()
        val account = accounts.firstOrNull { it.id?.text == id }
            ?: (summary?.banks.orEmpty() + summary?.cashBoxes.orEmpty()).firstOrNull { it.account?.id?.text == id }?.account
            ?: return
        val desc = statementDesc
        val display = settings
        // N25 (B204): همهٔ اسناد و ردیف‌های صورتحساب تمام‌صفحه در پس‌زمینه.
        val (page, r) = BackgroundWork.run {
            val docs = use?.documents().orEmpty()
            val logoKeys = use?.logoKeys().orEmpty()
            val textOf = ExpenseIncomeRules.AccountText { a, k -> use?.extra?.invoke(a, k) }
            val logos = HashMap<String, ByteArray?>()
            for (a in accounts) {
                if (a.group != "bank" && textOf.text(a, "bankName").isNullOrEmpty()) continue
                val key = ExpenseIncomeRules.logoKey(textOf.text(a, "bankName") ?: a.name ?: "", logoKeys) ?: continue
                if (!logos.containsKey(key)) logos[key] = use?.logo(key)
            }
            val selection = StatementRules.accountSelection(account)
            StatementViewModel.state(
                accounts, docs, selection, "all", today().toStorageString(), "", desc, null, false, "all", "all",
                showNotes = true, showMeta = true, showOpening = true, display = display, extra = textOf, logoKeys = logoKeys, logos = logos,
            ) to StatementRules.report(selection, docs, accounts, StatementRules.period("all", today().toStorageString()))
        }
        val hidden = _state.value.hidden
        fun money(v: Long) = HomeFormatter.money(v, settings)
        fun signed(v: Long, mask: String) = if (v < 0) "-" + (if (hidden) mask else money(-v)) else if (hidden) mask else money(v)
        val cash = account.group == "cash"
        val number = extra(account, "accountNumber")
        val bankName = extra(account, "bankName")
        val (bg, logo) = if (cash) (null to null) else liquidityLogo(bankName ?: account.name.orEmpty())
        val rows = page.rows.map { row ->
            row.copy(
                chips = row.chips.filter { it.kind != "family" },
                amountText = if (hidden) row.amountText.take(2) + HIDDEN_MODAL else row.amountText,
                runningText = if (hidden) (if (row.runningText.startsWith("-")) "-" else "") + HIDDEN_SHORT_RUN else row.runningText,
            )
        }
        val opening = page.opening?.let { o ->
            if (!hidden) o else o.copy(amountText = o.amountText.take(2) + HIDDEN_MODAL, runningText = (if (o.runningText.startsWith("-")) "-" else "") + HIDDEN_SHORT_RUN)
        }
        _state.update {
            it.copy(
                accountStatement = AccountStatementPageUi(
                    accountId = id, themeRaw = settings.themeRaw,
                    // 098: نام بانک (`bankName || name`)؛ زیرنویس «شماره حساب: …» یا «صندوق نقدینگی» / «حساب بانکی».
                    title = bankName ?: account.name.orEmpty(),
                    subtitle = number?.let { n -> "شماره حساب: " + Numbers.toPersianDigits(n) } ?: if (cash) "صندوق نقدینگی" else "حساب بانکی",
                    logo = logo, logoBackground = bg,
                    icon = account.picture?.takeIf { p -> p.isNotEmpty() && !Regex("^(Banknote|Wallet|Landmark)$", RegexOption.IGNORE_CASE).matches(p) } ?: if (cash) "💵" else "🏦",
                    desc = statementDesc, expanded = statementExpanded,
                    inflowText = if (hidden) HIDDEN_MODAL else money(r.totalDebits),
                    outflowText = if (hidden) HIDDEN_MODAL else money(r.totalCredits),
                    finalText = signed(r.closing, HIDDEN_MODAL),
                    rows = rows, opening = opening,
                ),
            )
        }
    }

    // ─── 4b (۲۰۲۶-۱۲-۳۰): «درآمد»/«هزینه» کارت hero ⇒ پنجرهٔ «هزینه‌ها و درآمدها» (`D9` + 152) ─────────────────────────────────

    /** لمس «درآمد»/«هزینه» کارت hero (`Y(side), J(!0)`): پنجره با زبانهٔ همان سمت. */
    fun openBreakdown(expense: Boolean) {
        breakdownExpense = expense
        viewModelScope.launch { loadBreakdown() }
    }

    fun closeBreakdown() {
        breakdownExpense = null
        _state.update { it.copy(breakdown = null) }
    }

    /** زبانه‌های «هزینه‌ها»/«درآمدها» (`m(...)`، فقط حافظه). */
    fun breakdownTab(expense: Boolean) {
        if (breakdownExpense == null) return
        breakdownExpense = expense
        renderBreakdown()
    }

    /** «امروز»/«ماهانه» (`A(...)`): `hesabno:dashboardPeriod` = "today"/"month"، کارت hero همان دم. */
    fun breakdownPeriod(today: Boolean) {
        val raw = if (today) "today" else "month"
        settings = settings.copy(dashboardPeriodRaw = raw)
        _state.update { it.copy(hero = summary?.let { s -> HomeFormatter.hero(s, settings, it.hidden) }) }
        renderBreakdown()
        viewModelScope.launch { storedValues.save(StoredValue(HomeSettings.KEY_DASHBOARD_PERIOD, raw)) }
    }

    private suspend fun loadBreakdown() {
        breakdownEntries = breakdown?.invoke(today().toStorageString()).orEmpty()
        renderBreakdown()
    }

    private fun renderBreakdown() {
        val expense = breakdownExpense ?: return
        val date = today().toStorageString().split("/")
        val month = date.getOrNull(1)?.toIntOrNull() ?: 0
        val day = date.getOrNull(2)?.toIntOrNull() ?: 0
        val todayMode = settings.isTodayPeriod
        val hidden = _state.value.hidden
        val inPeriod = breakdownEntries.filter { !todayMode || it.isToday }
        val expenses = inPeriod.filter { it.expenseAmount > 0 }
        val incomes = inPeriod.filter { it.incomeAmount > 0 }
        val expenseSum = expenses.sumOf { it.expenseAmount }
        val incomeSum = incomes.sumOf { it.incomeAmount }
        val list = if (expense) expenses else incomes
        fun money(v: Long) = HomeFormatter.money(v, settings)
        val rows = list.map { e ->
            val amount = if (expense) e.expenseAmount else e.incomeAmount
            HomeBreakdownRowUi(
                position = e.position,
                title = HomeBreakdownRules.title(e, expense),
                amountText = (if (expense) "- " else "+ ") + if (hidden) HIDDEN_MODAL else money(amount),
                picture = if (e.isCompound) "🔀" else if (expense) e.expensePicture else e.incomePicture,
                compound = e.isCompound,
                account = HomeBreakdownRules.accountText(e, expense),
                accountLogo = e.accountLogo,
                date = if (todayMode) "" else HomeBreakdownRules.dateLabel(e.date),
                description = e.manualDescription,
                chips = e.chips,
                footerElement = e.d9Footer || e.chips.isNotEmpty(),
            )
        }
        val net = incomeSum - expenseSum
        _state.update {
            it.copy(
                breakdown = HomeBreakdownUi(
                    expense = expense, today = todayMode, light = settings.themeRaw == "light",
                    todayLabel = Numbers.toPersianDigits(day.toString()) + " " + monthName(month),
                    monthName = monthName(month),
                    expenseCount = Numbers.toPersianDigits(expenses.size.toString()),
                    incomeCount = Numbers.toPersianDigits(incomes.size.toString()),
                    totalText = if (hidden) HIDDEN_MODAL else money(if (expense) expenseSum else incomeSum),
                    countText = Numbers.toPersianDigits(list.size.toString()) + " تراکنش",
                    rows = rows,
                    netText = if (hidden) HIDDEN_SHORT_RUN else money(net),
                    netNegative = net < 0,
                ),
            )
        }
    }

    /** `us(y) || "ماه جاری"`. */
    private fun monthName(month: Int): String = MONTHS.getOrNull(month - 1) ?: "ماه جاری"

    private companion object {
        const val HIDDEN_MODAL = "••••••"
        const val HIDDEN_SHORT_RUN = "••••"
        const val KEY_STATEMENT_SUMMARY = "hesabno:bankStatementSummaryExpanded"
        val MONTHS = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
    }
}
