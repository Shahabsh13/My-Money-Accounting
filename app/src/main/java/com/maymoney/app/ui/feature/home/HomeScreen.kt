package com.maymoney.app.ui.feature.home

import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.semantics
import com.maymoney.app.ui.feature.more.MorePalette
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn
import androidx.compose.material3.Text
import com.maymoney.app.ui.motion.pressScale
import com.maymoney.app.ui.motion.rememberPressSource
import com.maymoney.app.ui.motion.rememberCountUpText
import com.maymoney.app.ui.components.AppButtonDefaults

/**
 * صفحهٔ خانه (مرحلهٔ ۵ب): سربرگ، خوشامد و تاریخ، کارت hero، سه دکمهٔ ثبت، کارت‌های ثابت چک/پیامبانک
 * (۵ب-۲) و ویجت‌ها به ترتیب `hesabno:homeWidgets`، و نوار پایین؛ اندازه‌ها از چیدمان واقعی WebView
 * (CSS px = dp، rem = 15px). ویجت‌های هنوز بومی‌نشده رسم نمی‌شوند.
 *
 * مثل WebView که textZoom ثابت دارد، اندازهٔ قلم با بزرگ‌نمایی متن سیستم تغییر نمی‌کند.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggleHidden: () -> Unit,
    modifier: Modifier = Modifier,
    onAction: (HomeAction) -> Unit = {},
    /** لمس ردیف فهرست امروز (ویرایش سند در WebView)؛ ورودی ترتیب سند در آرایهٔ اصلی است. */
    onOpenTransaction: (Int) -> Unit = {},
    /** زبانه‌های نمودار افقی سرفصل‌ها. */
    onBarsPeriod: (com.maymoney.app.domain.model.CategoryPeriod) -> Unit = {},
    onBarsMode: (Boolean) -> Unit = {},
    /** زبانه‌ها و برش‌های نمودار دایره‌ای. */
    onDonutPeriod: (com.maymoney.app.domain.model.CategoryPeriod) -> Unit = {},
    onDonutMode: (Boolean) -> Unit = {},
    onDonutSlice: (Int) -> Unit = {},
    /** لمس کاشی میانبر نوع‌دار: فرم ثبت با قالب آن (۵ه-۲). */
    onShortcut: (com.maymoney.app.domain.model.TransactionTemplate) -> Unit = {},
    /** فاز C (C-8b): باز/بستن منوی «…» ویجت (null = بستن). */
    onWidgetMenu: (String?) -> Unit = {},
    /** «مدیریت» منوی «…»: پنجرهٔ «تنظیمات صفحه اول». */
    onManageWidgets: () -> Unit = {},
    /** «حذف» منوی «…» (`ce`). */
    onRemoveWidget: (String) -> Unit = {},
    /** ۲۰۲۶-۱۲-۳۰: «موجودی کل» ⇒ `T9`، ردیف‌های بانک/صندوق ⇒ صورتحساب تمام‌صفحه `A9`. */
    taps: HomeTaps = HomeTaps(),
) {
    val onHomeAction: (HomeAction) -> Unit = { a ->
        when (a) {
            HomeAction.HeroBalance -> taps.openBalance()
            // سربرگ: تقویم (116) و زنگ «مرکز اعلان‌ها و یادآوری‌ها» (`i9` + 000b).
            HomeAction.Calendar -> taps.openCalendar()
            HomeAction.Notifications -> taps.openNotifications()
            // 4b: `Y("income"|"expense"), J(!0)` ⇒ پنجرهٔ «هزینه‌ها و درآمدها».
            HomeAction.HeroIncome -> taps.openBreakdown(false)
            HomeAction.HeroExpense -> taps.openBreakdown(true)
            else -> onAction(a)
        }
    }
    val density = LocalDensity.current
    val anchors = remember { mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>() }
    val menu = WidgetMenuState(state.widgetMenu, onToggle = { key -> onWidgetMenu(if (state.widgetMenu == key) null else key) }, anchors = anchors)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalHomePalette provides HomePalette.forTheme(state.themeRaw),
        // گذر میانی: خانه با مرجع موبایل سنجیده شده است.
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
        LocalWidgetMenu provides menu,
        // نمونهٔ طراحی ۲ (D5): سبک مبلغ‌ها فقط درون خانه.
        LocalAmountStyling provides true,
    ) {
        Box(modifier = modifier.fillMaxSize().background(HomeColors.ShellBackground)) {
            Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                HomeHeader(state, onToggleHidden = onToggleHidden, onAction = onHomeAction)
                // border-b سربرگ (۱px داخل ارتفاع ۵۹٫۱ WebView).
                Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.HeaderBorder))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(HomeColors.MainBackground)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
                    verticalArrangement = Arrangement.spacedBy(13.125.dp),
                ) {
                    GreetingRow(name = state.greetingName, dateLabel = state.dateLabel, onAction = onHomeAction)
                    // D7: تا دادهٔ اول، اسکلت درخشان به‌جای صفرها/جای خالی (خطا ⇒ اسکلت نه، متن خطا).
                    val loading = state.errorMessage == null
                    val hero = state.hero
                    if (hero != null) HeroCard(hero, onHomeAction) else if (loading) HomeSkeleton(heroOnly = true)
                    ActionButtons(onHomeAction)
                    if (state.cards == null && loading) HomeSkeletonCards()
                    state.cards?.let { cards ->
                        FixedDashboardCards(cards, onHomeAction)
                        state.widgets.forEach { widget ->
                            when (widget) {
                                HomeWidget.ReceivablesPayables -> ReceivablesPayablesWidget(cards, onHomeAction)
                                HomeWidget.TodayTransactions -> state.today?.let { TodayTransactionsWidget(it, onOpenTransaction, onHomeAction) }
                                HomeWidget.ChartCategoryBars -> state.categoryBars?.let { CategoryBarsWidget(it, onBarsPeriod, onBarsMode) }
                                HomeWidget.Shortcuts -> state.shortcuts?.let { ShortcutsWidget(it, onHomeAction, onShortcut) }
                                HomeWidget.Recurring -> state.recurring?.let { RecurringWidget(it, onHomeAction) }
                                HomeWidget.RecentTransactions -> state.recent?.let { RecentTransactionsWidget(it, onHomeAction, onOpenTransaction) }
                                HomeWidget.LoansCard -> state.loans?.let { LoansWidget(it, onHomeAction) }
                                HomeWidget.BanksCard -> state.banks?.let { BanksWidget(it, onHomeAction, taps.openStatement) }
                                HomeWidget.ChartDonut -> state.categoryDonut?.let { CategoryDonutWidget(it, onDonutPeriod, onDonutMode, onDonutSlice) }
                                // بقیهٔ ویجت‌ها در زیرمرحله‌های بعدی ۵ب بومی می‌شوند.
                                else -> Unit
                            }
                        }
                    }
                    state.errorMessage?.let { WebText(it, 11.25f, Color(0xFFFF637E)) }
                }
            }
            HomeBottomNav(modifier = Modifier.align(Alignment.BottomCenter), onAction = onHomeAction)
            WidgetMenuOverlay(menu, onManage = { onWidgetMenu(null); onManageWidgets() }, onRemove = { onWidgetMenu(null); onRemoveWidget(it) }, onDismiss = { onWidgetMenu(null) })
            state.balanceModal?.let { m ->
                HomeBalanceModal(m, state.themeRaw == "light", taps.closeBalance, taps.balanceTab, taps.toggleIncludeCash, taps.openStatement)
            }
            state.breakdown?.let { b ->
                HomeBreakdownModal(b, taps.closeBreakdown, taps.breakdownTab, taps.breakdownPeriod, taps.breakdownRow)
            }
            state.calendar?.let { HomeCalendarModal(it, taps.closeCalendar) }
            state.notificationPanel?.let { NotificationCenterPanel(it, taps.closeNotifications, taps.readAllNotifications, taps.openNotification) }
            state.accountStatement?.let { page ->
                com.maymoney.app.ui.feature.reports.AccountStatementPage(page, taps.closeStatement, taps.statementSort, taps.statementSummary, taps.statementRow, taps.statementPdf)
            }
        }
    }
}

/** کارهایی که از خانه درخواست می‌شوند؛ تا بومی شدن صفحه‌های مقصد، میزبان تصمیم می‌گیرد چه کند. */
enum class HomeAction { Profile, Income, Expense, Transfer, Calendar, Notifications, Theme, LockNow, HeroIncome, HeroExpense, HeroBalance, Checks, PayamBank, Accounts, TabTransactions, TabReports, TabMore, ShortcutSettings, Recurring, Loans, BankStatement, AllTransactions }

@Composable
private fun HomeHeader(state: HomeUiState, onToggleHidden: () -> Unit, onAction: (HomeAction) -> Unit) {
    val hidden = state.hidden
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(HomeColors.HeaderBackground)
            .padding(start = 15.dp, end = 15.dp, top = 11.25.dp, bottom = 9.375.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
            // دکمهٔ «مشاهده و ویرایش پروفایل کاربری» (`i9`): شکلک و گرادیان از پروفایل (تصمیم ۸ بند ۸؛ جدول ۹ رنگی مشترک،
            // سنگی در تم روشن سفید مثل CSS 013).
            Box(
                modifier = Modifier
                    .size(37.5.dp)
                    .clickable(onClick = { onAction(HomeAction.Profile) })
                    .semantics { contentDescription = "مشاهده و ویرایش پروفایل کاربری" },
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(15.dp))
                        // to right top در LTR: از پایین‌چپ به بالاراست
                        .background(Brush.linearGradient(MorePalette.avatarGradient(state.avatarColor, HomeColors.isLight), start = androidx.compose.ui.geometry.Offset(0f, Float.POSITIVE_INFINITY), end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, 0f))),
                    contentAlignment = Alignment.Center,
                ) { WebText(state.avatarEmoji, 16.875f, HomeColors.White, FontWeight.Bold, lineHeight = 26.25f) }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-3.75).dp, y = 3.75.dp)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(HomeColors.AvatarBadgeBg)
                        .border(2.dp, HomeColors.Border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { WebText("✓", 8f, HomeColors.AvatarBadgeCheck, FontWeight.Bold, lineHeight = 12f) }
            }
            Column {
                WebText("My Money", 13.125f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 16.4f)
                Spacer(Modifier.height(1.875.dp))
                WebText("مدیریت حسابداری شخصی", 9f, HomeColors.AppSubtitle, FontWeight.Medium, lineHeight = 13.5f)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            // B213 (UI-M8): دکمهٔ قفل فقط وقتی قفل روشن است، کنار دکمهٔ تم با همان اندازه/سبک؛ لمس ⇒ قلاب بسته می‌شود و صفحهٔ قفل.
            if (state.lockAvailable) HeaderLockButton { onAction(HomeAction.LockNow) }
            // در تم روشن WebView آیکون ماه نشان داده می‌شود (رفتن به تیره).
            // N24: مرکز دکمهٔ تم برای دایرهٔ آشکارسازی تم تازه (میزبان).
            HeaderButton(
                if (HomeColors.isLight) Lucide.Moon else Lucide.Sun, HomeColors.ThemeIcon,
                modifier = Modifier.onGloballyPositioned { com.maymoney.app.ui.motion.ThemeRevealOrigin.center = it.boundsInWindow().center },
            ) { onAction(HomeAction.Theme) }
            HeaderButton(if (hidden) Lucide.EyeOff else Lucide.Eye, HomeColors.HeaderButtonIcon, onClick = onToggleHidden)
            // نقطهٔ `absolute top-1.5 right-1.5 w-2.5 h-2.5 bg-emerald-500 rounded-full ring-2 ring-stone-900 animate-pulse` با هر اعلان خوانده‌نشده.
            HeaderButton(Lucide.Bell, HomeColors.HeaderButtonIcon, unreadDot = state.notificationsUnread, description = "مرکز اعلان‌ها و یادآوری‌ها") { onAction(HomeAction.Notifications) }
        }
    }
}

@Composable
private fun HeaderButton(icon: Lucide, tint: Color, unreadDot: Boolean = false, description: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val source = rememberPressSource()
    Box(
        modifier = modifier
            .pressScale(source, 0.92f)
            .size(33.75.dp)
            .clip(RoundedCornerShape(11.25.dp))
            .background(HomeColors.HeaderButtonBg)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        LucideIcon(icon, 18.75.dp, tint)
        if (unreadDot) UnreadDot(Modifier.align(Alignment.TopStart))
    }
}

/**
 * B213: دکمهٔ «قفل برنامه» سربرگ (۳۳٫۷۵، گوشهٔ ۱۱٫۲۵، همان سطح دکمهٔ تم). قفل باز رسم می‌شود؛ لمس ⇒ قلاب با فنر جهشی
 * ([Motion.lockShackle]) پایین می‌آید و بسته می‌شود، بدنه کمی می‌تپد و پس از [Motion.LOCK_SHACKLE_MS] [onLock] صدا زده می‌شود.
 */
@Composable
private fun HeaderLockButton(onLock: () -> Unit) {
    val source = rememberPressSource()
    val haptics = com.maymoney.app.ui.motion.rememberHaptics()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val closed = remember { androidx.compose.animation.core.Animatable(0f) }
    var busy by remember { androidx.compose.runtime.mutableStateOf(false) }
    val tint = HomeColors.ThemeIcon
    Box(
        modifier = Modifier
            .pressScale(source, 0.92f)
            .size(33.75.dp)
            .clip(RoundedCornerShape(11.25.dp))
            .background(HomeColors.HeaderButtonBg)
            .clickable(interactionSource = source, indication = null) {
                if (busy) return@clickable
                busy = true
                haptics.tick()
                scope.launch {
                    closed.snapTo(0f)
                    val anim = launch { closed.animateTo(1f, com.maymoney.app.ui.motion.Motion.lockShackle()) }
                    kotlinx.coroutines.delay(com.maymoney.app.ui.motion.Motion.LOCK_SHACKLE_MS)
                    haptics.confirm()
                    onLock()
                    anim.join()
                    kotlinx.coroutines.delay(600)
                    closed.snapTo(0f)
                    busy = false
                }
            }
            .semantics { contentDescription = "قفل برنامه" }
            .testTag("home-lock-button"),
        contentAlignment = Alignment.Center,
    ) {
        PadlockGlyph(closed.value, tint, Modifier.size(18.75.dp))
    }
}

/** قفل lucide با قلاب متحرک: [progress] ۰ = باز (قلاب بالا و پایهٔ راست بیرون)، ۱ = بسته؛ بیش از ۱ (جهش فنر) قلاب کمی پایین‌تر و بدنه بزرگ‌تر. */
@Composable
private fun PadlockGlyph(progress: Float, color: Color, modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val u = size.minDimension / 24f
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val lift = (1f - progress) * 4f * u
        val bump = 1f + (progress - 1f).coerceAtLeast(0f) * 0.5f
        // بدنه (rect 3..21 × 11..22، گوشهٔ ۲) با تپش کوچک هنگام جهش.
        val bw = 18f * u * bump
        val bh = 11f * u * bump
        drawRoundRect(
            color, topLeft = androidx.compose.ui.geometry.Offset(12f * u - bw / 2, 16.5f * u - bh / 2),
            size = androidx.compose.ui.geometry.Size(bw, bh), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f * u), style = stroke,
        )
        // قلاب: M7 11V7 a5 5 0 0 1 10 0 v(4 × progress)
        val right = (4f * progress.coerceIn(0f, 1f)) * u
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(7f * u, 11f * u - lift)
            lineTo(7f * u, 7f * u - lift)
            arcTo(androidx.compose.ui.geometry.Rect(7f * u, 2f * u - lift, 17f * u, 12f * u - lift), 180f, 180f, false)
            lineTo(17f * u, 7f * u - lift + right)
        }
        drawPath(path, color, style = stroke)
    }
}

/** نقطهٔ خوانده‌نشده: ۹٫۳۷۵dp با حلقهٔ ۲dp `stone-900`، ۵٫۶۲۵dp از بالا و راست؛ `animate-pulse` (کدری ۱ ⇄ ۰٫۵ در ۲ ثانیه). */
@Composable
private fun UnreadDot(modifier: Modifier) {
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "unread")
    val alpha by pulse.animateFloat(
        1f, 0.5f,
        androidx.compose.animation.core.infiniteRepeatable<Float>(
            androidx.compose.animation.core.tween<Float>(1000, easing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 0.6f, 1f)),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "unread-alpha",
    )
    Box(
        modifier
            .offset(x = 3.625.dp, y = 3.625.dp)
            .size(13.375.dp)
            .graphicsLayer { this.alpha = alpha }
            .clip(CircleShape)
            // `ring-stone-900` (oklch(0.216 0.006 56.043)) در هر دو تم — تم روشن WebView حلقه را بازنویسی نمی‌کند (مرجع home-header-unread-light).
            .background(Color(0xFF1C1917))
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (HomeColors.isLight) Color(0xFF2B8A73) else Color(0xFF00BC7D))
            .testTag("home-unread-dot"),
    )
}

@Composable
private fun GreetingRow(name: String, dateLabel: String, onAction: (HomeAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 3.75.dp, vertical = 3.75.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.875.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                WebText("سلام $name", 13.125f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 18.75f)
                WebText("👋", 15f, HomeColors.TextPrimary, lineHeight = 22.5f)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                WebText("امیدوارم امروز روز خوبی داشته باشی\u00a0", 10.5f, HomeColors.GreetingText, FontWeight.Medium, lineHeight = 15.75f)
                WebText("♡", 11.25f, HomeColors.TextMuted, FontWeight.Medium, lineHeight = 11.25f)
            }
        }
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(11.25.dp))
                .background(HomeColors.Chip)
                .clickable { onAction(HomeAction.Calendar) }
                // `title="مشاهده تقویم و تاریخ امروز"` (067).
                .semantics { contentDescription = "مشاهده تقویم و تاریخ امروز" }
                .padding(horizontal = 7.5.dp, vertical = 3.75.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                LucideIcon(Lucide.Calendar, 13.dp, HomeColors.TextMuted)
                WebText(dateLabel, 11f, HomeColors.DateText, FontWeight.Bold, lineHeight = 14.67f)
            }
            Spacer(Modifier.height(1.875.dp))
            Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            ) {
                WebText("امروز", 10f, HomeColors.DateToday, HomeColors.InheritedWeight, lineHeight = 15f)
                LucideIcon(Lucide.ChevronLeft, 11.dp, HomeColors.TextFaint)
            }
        }
    }
}

@Composable
private fun HeroCard(hero: HomeHeroUi, onAction: (HomeAction) -> Unit) {
    // نمونهٔ طراحی (مالک ۲۰۲۶-۱۲-۳۰): گوشهٔ کارت‌ها ۱۶dp هم‌خوان با دکمه‌ها (پیش‌تر ۲۲٫۵).
    val shape = AppButtonDefaults.CardShape
    // نمونهٔ طراحی ۲ (D3): حس کارت بانکی — گرادیان سبز ملایم مورب، دو دایرهٔ محو و خطوط مورب بسیار کم‌رنگ، سایهٔ سبز نرم؛ بی حاشیه در روشن.
    val gradient = HomeColors.HeroCardGradient
    val pattern = HomeColors.HeroPattern
    val stroke = HomeColors.HeroCardStroke
    val glow = HomeColors.HeroShadow
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (glow != Color.Transparent) Modifier.shadow(6.dp, shape, clip = false, ambientColor = glow, spotColor = glow) else Modifier)
            .clip(shape)
            .background(Brush.linearGradient(gradient, start = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, 0f), end = androidx.compose.ui.geometry.Offset(0f, Float.POSITIVE_INFINITY)))
            .drawBehind { drawHeroPattern(pattern) }
            .then(if (stroke != null) Modifier.border(BorderStroke(1.dp, stroke), shape) else Modifier)
            .padding(horizontal = 16.dp, vertical = 20.dp)
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.375.dp),
    ) {
        // flex-col با ردیف‌های justify-end: در RTL ردیف‌ها به چپ چیده می‌شوند تا دایره‌ها زیر هم بیفتند.
        Column(
            modifier = Modifier.padding(end = 1.875.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(9.375.dp),
        ) {
            HeroFlowRow(hero.incomeLabel, hero.incomeText, HomeColors.HeroIncomeValue, hero.currencyLabel, HomeColors.HeroIncomeCurrency,
                HomeColors.HeroIncomeCircle, HomeColors.HeroIncomeCircleBorder, HomeColors.HeroIncomeIcon, Lucide.ArrowUp) { onAction(HomeAction.HeroIncome) }
            HeroFlowRow(hero.expenseLabel, hero.expenseText, HomeColors.HeroExpenseValue, hero.currencyLabel, HomeColors.HeroExpenseCurrency,
                HomeColors.HeroExpenseCircle, HomeColors.HeroExpenseCircleBorder, HomeColors.HeroExpenseIcon, Lucide.ArrowDown) { onAction(HomeAction.HeroExpense) }
        }
        Box(
            modifier = Modifier
                .padding(horizontal = 1.875.dp, vertical = 9.375.dp)
                .width(1.dp)
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color.Transparent, HomeColors.HeroDivider, Color.Transparent))),
        )
        HeroBalance(hero, Modifier.weight(1f)) { onAction(HomeAction.HeroBalance) }
    }
}

@Composable
private fun HeroFlowRow(
    label: String,
    value: String,
    valueColor: Color,
    currency: String,
    currencyColor: Color,
    circleColor: Color,
    circleBorder: Color,
    iconColor: Color,
    icon: Lucide,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        Column(horizontalAlignment = Alignment.End) {
            WebText(label, 11f, HomeColors.HeroLabel, FontWeight.Medium, lineHeight = 13.75f)
            Spacer(Modifier.height(1.875.dp))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                // نمونهٔ حرکت (بند ۷): مبلغ با تغییر کوتاه می‌شمارد (فقط نمایش؛ متن مقصد همان متن ViewModel).
                // D4/D5: صفر کم‌رنگ؛ «ریال» کوچک‌تر از عدد.
                val zero = isZeroAmount(value)
                WebText(rememberCountUpText(value), 12.5f, if (zero) HomeColors.HeroMutedValue else valueColor, FontWeight.Bold, lineHeight = 15f, ltr = true)
                WebText(currency, 9f, if (zero) HomeColors.HeroMutedValue else currencyColor, FontWeight.Medium, lineHeight = 15f)
            }
        }
        Box(
            modifier = Modifier
                .size(26.25.dp)
                .clip(CircleShape)
                .background(circleColor)
                .border(1.dp, circleBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(icon, 15.dp, iconColor, strokeWidth = 2.5f) }
    }
}

@Composable
private fun HeroBalance(hero: HomeHeroUi, modifier: Modifier, onClick: () -> Unit) {
    val viewport = LocalConfiguration.current.screenWidthDp.toFloat()
    // D3: عدد «موجودی کل» بزرگ‌تر (۱٫۳۵ برابر قاعدهٔ اندازهٔ WebView که با طول عدد کوچک می‌شود).
    val valueSize = HomeFormatter.balanceFontSize(hero.balanceText, viewport) * 1.35f
    val balanceZero = isZeroAmount(hero.balanceText)
    // بلوک dir=ltr و justify-start: آیکون کیف پول در چپ، متن‌ها کنارش.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
                .padding(start = 1.875.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.375.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.125.dp)
                    .clip(RoundedCornerShape(11.25.dp))
                    .background(HomeColors.HeroIncomeCircle)
                    .border(1.dp, HomeColors.HeroIncomeCircleBorder, RoundedCornerShape(11.25.dp)),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.Wallet, 16.dp, HomeColors.HeroIncomeIcon) }
            Column(modifier = Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.Start) {
                WebText("موجودی کل", 11f, HomeColors.HeroLabel, FontWeight.Medium, lineHeight = 13.75f)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 1.875.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
                    ) {
                        // `items-baseline` مثل WebView (مرجع موبایل): «ریال» روی خط پایهٔ عدد، نه پایین جعبهٔ آن (۵dp پایین‌تر بود).
                        WebText(hero.currencyLabel, 10f, if (balanceZero) HomeColors.HeroMutedValue else HomeColors.HeroBalanceCurrency, FontWeight.Medium, lineHeight = 15f, modifier = Modifier.alignByBaseline())
                        WebText(rememberCountUpText(hero.balanceText), valueSize, if (balanceZero) HomeColors.HeroMutedValue else HomeColors.HeroBalanceValue, FontWeight.Bold, lineHeight = valueSize * 1.3f, ltr = true, modifier = Modifier.alignByBaseline())
                    }
                }
                WebText(hero.balanceKind, 10.2f, HomeColors.HeroBalanceKind, FontWeight.Bold, lineHeight = 14.28f)
            }
        }
    }
}

@Composable
private fun ActionButtons(onAction: (HomeAction) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
        ActionButton("دریافت", Lucide.ArrowDownRight, 26.dp, HomeColors.ActionIncome, Modifier.weight(1f)) { onAction(HomeAction.Income) }
        ActionButton("پرداخت", Lucide.ArrowUpLeft, 26.dp, HomeColors.ActionExpense, Modifier.weight(1f)) { onAction(HomeAction.Expense) }
        ActionButton("انتقال", Lucide.ArrowLeftRight, 24.dp, HomeColors.ActionTransfer, Modifier.weight(1f)) { onAction(HomeAction.Transfer) }
    }
}

@Composable
private fun ActionButton(label: String, icon: Lucide, iconSize: Dp, style: HomeActionStyle, modifier: Modifier, onClick: () -> Unit) {
    // نمونهٔ طراحی: گوشهٔ ۱۶ و بازخورد فشردن ۰٫۹۷ با فنر (بی موج لمسی).
    val shape = AppButtonDefaults.CardShape
    val source = rememberPressSource()
    Column(
        modifier = modifier
            .pressScale(source)
            .clip(shape)
            .background(style.background)
            .border(1.dp, style.border, shape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            // p-3 داخل border یک‌پیکسلی (۱۱٫۲۵ + ۱) تا ارتفاع ۸۶ مثل WebView شود.
            .padding(12.25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        Box(
            // linear-gradient(135deg, …) در تم روشن؛ در تم تیره هر دو سر یک رنگ است.
            modifier = Modifier
                .size(41.25.dp)
                .clip(RoundedCornerShape(11.25.dp))
                .background(Brush.linearGradient(listOf(style.boxStart, style.boxEnd), start = androidx.compose.ui.geometry.Offset.Zero, end = androidx.compose.ui.geometry.Offset.Infinite)),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(icon, iconSize, style.icon, strokeWidth = 2.7f) }
        WebText(label, 11.25f, style.label, FontWeight.Bold, lineHeight = 15f)
    }
}

/**
 * D3: طرح محو پشت کارت «موجودی کل»: دو دایرهٔ بزرگ نیمه‌بیرون (گوشهٔ بالا-چپ و پایین-راست) و چند خط مورب نازک، همه با [color] کم‌رنگ.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeroPattern(color: Color) {
    val w = size.width
    val h = size.height
    drawCircle(color, radius = h * 0.95f, center = androidx.compose.ui.geometry.Offset(w * 0.08f, -h * 0.25f))
    drawCircle(color.copy(alpha = color.alpha * 0.7f), radius = h * 0.75f, center = androidx.compose.ui.geometry.Offset(w * 0.98f, h * 1.15f))
    val stroke = 1.dp.toPx()
    val step = 14.dp.toPx()
    var x = -h
    while (x < w * 0.45f) {
        drawLine(color.copy(alpha = color.alpha * 0.55f), androidx.compose.ui.geometry.Offset(x, h), androidx.compose.ui.geometry.Offset(x + h, 0f), stroke)
        x += step
    }
}

/**
 * نوار پایین مشترک؛ [activeIndex] زبانهٔ فعال (۰ خانه، ۱ تراکنش‌ها، ۲ گزارش‌ها، ۳ بیشتر).
 *
 * N7/B185 (نمونهٔ طراحی ۲، مالک ۲۰۲۶-۱۲-۳۰ ۲۲:۴۰): نوار ۷۲dp نمونهٔ اول نوار خاکستری هم‌رنگ صفحه با قرص کدر، آیکون‌های بزرگ نازک و
 * برچسب‌های درشت بود. اکنون: سطح سفید/تیرهٔ جدا ([HomePalette.NavSurface]) با سایهٔ نرم بالا، بلندی ۶۴dp (نزدیک WebView)، آیکون ۲۴dp،
 * برچسب ۱۱٫۵sp؛ زبانهٔ فعال: قرص پررنگ‌تر ته‌رنگ اصلی و آیکون/برچسب رنگ اصلی، فنر کوچک و لرزش سبک. رنگ همین نوار زیر نوار ناوبری
 * سیستم هم ادامه دارد (D1، ریشهٔ Activity). B182: جای نوار ناوبری را ریشهٔ Activity نگه می‌دارد (این‌جا inset دوباره گرفته نمی‌شود).
 */
@Composable
internal fun HomeBottomNav(modifier: Modifier, onAction: (HomeAction) -> Unit, activeIndex: Int = 0, onHome: () -> Unit = {}) {
    val haptics = com.maymoney.app.ui.motion.rememberHaptics()
    val shadow = HomeColors.NavShadow
    Column(modifier = modifier.fillMaxWidth()) {
        // سایهٔ نرم بالای نوار (گرادیان رسم‌شده؛ بی لایهٔ ارتفاع تا روی بوم نرم‌افزاری آزمون‌ها هم یکسان باشد).
        Box(Modifier.fillMaxWidth().height(NAV_SHADOW_DP.dp).background(Brush.verticalGradient(listOf(Color.Transparent, shadow))))
        Column(Modifier.fillMaxWidth().background(HomeColors.NavSurface)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.NavTopLine))
            Row(
                modifier = Modifier.fillMaxWidth().height(NAV_HEIGHT_DP.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavItem("خانه", Lucide.House, active = activeIndex == 0, Modifier.weight(1f)) { haptics.tick(); onHome() }
                NavItem("تراکنش‌ها", Lucide.ReceiptText, active = activeIndex == 1, Modifier.weight(1f)) { haptics.tick(); onAction(HomeAction.TabTransactions) }
                NavItem("گزارش‌ها", Lucide.ChartPie, active = activeIndex == 2, Modifier.weight(1f)) { haptics.tick(); onAction(HomeAction.TabReports) }
                NavItem("بیشتر", Lucide.LayoutGrid, active = activeIndex == 3, Modifier.weight(1f)) { haptics.tick(); onAction(HomeAction.TabMore) }
            }
        }
    }
}

/** N7: بلندی ردیف نوار پایین (بی خط بالا و سایه). */
internal const val NAV_HEIGHT_DP = 64

/** N7: بلندی سایهٔ نرم بالای نوار. */
internal const val NAV_SHADOW_DP = 10

@Composable
private fun NavItem(label: String, icon: Lucide, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tint = if (active) HomeColors.NavPillContent else HomeColors.NavIdle
    val source = com.maymoney.app.ui.motion.rememberPressSource()
    // فنر کوچک هنگام انتخاب: قرص فعال از ۰٫۸۶ با فنر نرم به ۱ می‌رسد.
    val pop = remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(active) {
        if (active) {
            pop.snapTo(0.86f)
            pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = com.maymoney.app.ui.motion.Motion.STIFFNESS_PRESS))
        }
    }
    Column(
        modifier = modifier
            .pressScale(source)
            .fillMaxHeight()
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier
                .size(width = 56.dp, height = 30.dp)
                .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                .clip(RoundedCornerShape(15.dp))
                .background(if (active) HomeColors.NavPill else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(icon, 24.dp, tint, strokeWidth = if (active) 2.3f else 1.9f) }
        WebText(label, 11.5f, tint, if (active) FontWeight.Bold else FontWeight.Medium, lineHeight = 14f)
    }
}

/**
 * متن با اندازه/ارتفاع خط به px وب (dp)، قلم وزیرمتن و بدون padding اضافهٔ فونت. در صفحه‌ای که [LocalWebTextMetrics] را روشن
 * کرده (گذر میانی، صفحه‌به‌صفحه): advanceهای خطی WebView (`WebText.Motion`) و ارتفاع دقیق جعبهٔ سطر CSS (`webLineBox`).
 */
@Composable
internal fun WebText(
    text: String,
    sizePx: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = sizePx * 1.5f,
    ltr: Boolean = false,
    modifier: Modifier = Modifier,
    overflow: TextOverflow = TextOverflow.Clip,
    /** `font-mono` WebView؛ از UI-M3 ارقام متناسب‌اند ([PROPORTIONAL_DIGITS]) و `letter-spacing` به px وب. */
    mono: Boolean = false,
    letterSpacingPx: Float = 0f,
) {
    val metrics = LocalWebTextMetrics.current
    // نمونهٔ طراحی ۲ (D4/D5): درون خانه «… ریال» با عدد پررنگ و «ریال» کوچک‌تر/کم‌رنگ‌تر، «۰ ریال» کم‌رنگ؛ متن همان متن ViewModel است.
    val styled = if (LocalAmountStyling.current) styledAmount(text, sizePx, color, HomeColors.AmountMuted) else null
    Text(
        text = styled?.first ?: androidx.compose.ui.text.AnnotatedString(text),
        modifier = modifier.webLineBox(sizePx, lineHeight, metrics),
        maxLines = 1,
        softWrap = false,
        overflow = overflow,
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = weight,
            fontSize = sizePx.sp,
            lineHeight = lineHeight.sp,
            color = styled?.second ?: color,
            textDirection = if (ltr) TextDirection.Ltr else TextDirection.Rtl,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = if (metrics) WebMetrics.Motion else null,
            fontFeatureSettings = PROPORTIONAL_DIGITS,
            letterSpacing = if (letterSpacingPx != 0f) letterSpacingPx.sp else TextUnit.Unspecified,
        ),
    )
}
