package com.maymoney.app.ui.feature.home

/**
 * وضعیت صفحهٔ خانه (فقط-خواندنی). [hero] تا پایان بارگذاری null است؛ [hidden] همان دکمهٔ چشم است که مثل
 * WebView فقط در همین نشست نگه داشته می‌شود.
 */
data class HomeUiState(
    val greetingName: String = "کاربر",
    /** شکلک و کلید رنگ آواتار سربرگ از پروفایل (`i9`؛ تصمیم ۸ بند ۸): پیش‌فرض 👤 و زمردی. */
    val avatarEmoji: String = "👤",
    val avatarColor: String = "emerald",
    val dateLabel: String = "",
    val hidden: Boolean = false,
    /** مقدار خام `hesabno:theme`؛ پالت با [HomePalette.forTheme] انتخاب می‌شود (null = تیره). */
    val themeRaw: String? = null,
    /** B213 (UI-M8): قفل روشن با PIN معتبر (`hesabno:lock`/`hesabno:pin`، همان قاعدهٔ قفل شروع) ⇒ دکمهٔ قفل سربرگ. */
    val lockAvailable: Boolean = false,
    val hero: HomeHeroUi? = null,
    /** کارت‌های ثابت و نوار اشخاص؛ تا پایان بارگذاری null. */
    val cards: HomeCardsUi? = null,
    /** ویجت‌های قابل‌تنظیم به ترتیب `hesabno:homeWidgets` (فعلاً فقط نوار اشخاص بومی رسم می‌شود). */
    val widgets: List<HomeWidget> = emptyList(),
    /** ویجت «هزینه‌ها/درآمدهای امروز»؛ null تا بارگذاری یا وقتی هر دو بخش خاموش‌اند. */
    val today: HomeTodayUi? = null,
    /** نمودار افقی سرفصل‌ها؛ null تا بارگذاری. */
    val categoryBars: CategoryBarsUi? = null,
    /** نمودار دایره‌ای دسته‌ها؛ null تا بارگذاری. */
    val categoryDonut: CategoryDonutUi? = null,
    /** میانبرهای فعال؛ null تا بارگذاری. */
    val shortcuts: List<ShortcutUi>? = null,
    /** تراکنش‌های دوره‌ای فعال؛ null تا بارگذاری. */
    val recurring: List<RecurringCardUi>? = null,
    /** ویجت «کارت اقساط و وام‌های بانکی»؛ null تا بارگذاری. */
    val loans: LoansUi? = null,
    /** ردیف‌های «حساب‌های بانکی»؛ null تا بارگذاری. */
    val banks: List<BankRowUi>? = null,
    /** ردیف‌های «آخرین تراکنش‌ها»؛ null تا بارگذاری. */
    val recent: List<RecentRowUi>? = null,
    val errorMessage: String? = null,
    /** فاز C (C-8b): کلید ویجتی که منوی «…» آن باز است (`fc`، یکی در هر لحظه). */
    val widgetMenu: String? = null,
    /** فاز C (C-8b): پیام کوتاه محلی خانه (`W`)؛ میزبان روی همهٔ لایه‌ها نشانش می‌دهد. */
    val homeToast: HomeToastUi? = null,
    /** فاز C (C-8b): پیام کوتاه سراسری (`.hn-toast`، دکمهٔ تم). */
    val toast: com.maymoney.app.ui.feature.transactions.TransactionToastUi? = null,
    /** پنجرهٔ «موجودی نقد و بانک» (`T9`)؛ null = بسته. */
    val balanceModal: HomeBalanceModalUi? = null,
    /** صورتحساب تمام‌صفحهٔ بانک/صندوق (`A9`)؛ null = بسته. */
    val accountStatement: com.maymoney.app.ui.feature.reports.AccountStatementPageUi? = null,
    /** «PDF / اشتراک» صورتحساب تمام‌صفحه: فایل برای Downloads (میزبان)؛ null = چیزی در صف نیست. */
    val statementDownload: com.maymoney.app.domain.model.ExportFile? = null,
    /** متن خلاصهٔ `__hesabnoShareOrExportStatement` برای کلیپ‌بورد (میزبان). */
    val statementClipboard: String? = null,
    /** پنجرهٔ تقویم سربرگ؛ null = بسته. */
    val calendar: HomeCalendarUi? = null,
    /** نقطهٔ سبز «خوانده‌نشده» روی زنگ سربرگ. */
    val notificationsUnread: Boolean = false,
    /** پنجرهٔ «مرکز اعلان‌ها و یادآوری‌ها»؛ null = بسته. */
    val notificationPanel: NotificationPanelUi? = null,
    /** مقصد اعلانِ لمس‌شده برای میزبان (`home`/`checks`/`loans`/`sms:<id>`)؛ null = هیچ. */
    val notificationTarget: String? = null,
    /** پنجرهٔ «هزینه‌ها و درآمدها» (`D9`، لمس «درآمد»/«هزینه» کارت hero)؛ null = بسته. */
    val breakdown: HomeBreakdownUi? = null,
)
