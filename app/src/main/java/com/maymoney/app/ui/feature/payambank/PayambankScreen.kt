package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import com.maymoney.app.domain.model.BankSmsCard
import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ «پیامبانک هوشمند» (۵l، `zq`) در تم تیره و روشن. فیلتر و جست‌وجو فقط نمایش را عوض می‌کنند. فاز C (C-4b): زبانه‌ها،
 * «واریز»/«پرداخت»، وضعیت ثبت، حذف، «ثبت تراکنش»/«ثبت مجدد سند»، «خالی کردن صندوق» (پنجرهٔ 004)، «بارگذاری پیامک‌های تستی
 * شتاب»، زبانهٔ «پردازش و تست پیامک» و زبانهٔ «الگوهای پیامک» با [actions] وصل‌اند؛ «دریافت از گوشی» [onUnwired] را صدا می‌زند
 * (گام ۷: میزبان صندوق پیامک گوشی را می‌خواند). زیرعنوان سربرگ مثل WebView در ۳۹۳px پنهان است.
 */
@Composable
fun PayambankScreen(
    state: PayambankUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onFilter: (BankSmsFilter) -> Unit = {},
    onQuery: (String) -> Unit = {},
    onUnwired: (PayambankUnwiredAction) -> Unit = {},
    actions: PayambankActions = PayambankActions(),
) {
    val density = LocalDensity.current
    val p = PayambankPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        // هم‌ترازی A-1 (تصمیم مالک ۲۰۲۶-۱۲-۱۳، تقسیم تأییدشدهٔ ۲۰۲۶-۱۲-۱۹): advanceهای خطی Blink و جعبهٔ سطر CSS.
        LocalWebTextMetrics provides true,
    ) {
        Box(modifier = modifier.fillMaxSize().background(p.Page)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
            ) {
                Header(state, p, onBack)
                Spacer(Modifier.height(15.dp))
                Tabs(state, p, actions)
                Spacer(Modifier.height(15.dp))
                when (state.tab) {
                    PayambankTab.ANALYZER -> AnalyzerTab(state, actions)
                    PayambankTab.PATTERNS -> PatternsTab(state, actions)
                    PayambankTab.INBOX -> Inbox(state, p, onFilter, onQuery, onUnwired, actions)
                }
            }
            if (state.tab == PayambankTab.PATTERNS && state.patternForm.pickerOpen) BankPickerPage(state, actions)
            if (state.clearConfirm) ClearConfirm(state, actions)
        }
    }
}

@Composable
private fun Inbox(
    state: PayambankUiState,
    p: PayambankPalette,
    onFilter: (BankSmsFilter) -> Unit,
    onQuery: (String) -> Unit,
    onUnwired: (PayambankUnwiredAction) -> Unit,
    actions: PayambankActions,
) {
    Column {
                Tools(state, p, onFilter, onQuery, onUnwired, actions)
                val view = state.view
                if (view != null) {
                    Spacer(Modifier.height(15.dp))
                    if (view.cards.isEmpty()) EmptyBox(p, actions)
                    // A-1: کارت‌ها با جای کسری (`space-y-3`)؛ گرد کردن px هر جزء کارت را ~۱dp بلندتر می‌کرد (رانش تجمعی).
                    if (view.cards.isNotEmpty()) {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val raw = rememberRawFits(view.cards, maxWidth - 32.dp, p)
                            FracStack(11.25.dp, heights = view.cards.map { cardHeight(raw.getValue(it.rawText)) }) {
                                view.cards.forEach { card -> SmsCard(card, raw.getValue(card.rawText), state.currencyLabel, p, actions) }
                            }
                        }
                    }
                }
    }
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun Modifier.box(bg: Color?, border: Color?, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    var m = this.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    return m
}

private fun Modifier.topLine(color: Color): Modifier =
    this.drawBehind { drawLine(color, Offset(0f, 0.5f * density), Offset(size.width, 0.5f * density), 1.dp.toPx()) }

private fun Modifier.bottomLine(color: Color): Modifier = this.drawBehind {
    val y = size.height - 0.5f * density
    drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
}

private val OvalShape = GenericShape { size, _ -> addOval(Rect(0f, 0f, size.width, size.height)) }

@Composable
private fun Header(state: PayambankUiState, p: PayambankPalette, onBack: () -> Unit) {
    Row(
        // A-1: حاشیهٔ Compose داخل جعبه رسم می‌شود و حاشیهٔ CSS بیرون padding؛ padding = CSS + ۱dp (سربرگ ۶۷ مثل WebView).
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.HeaderBg).padding(16.dp).height(35.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(35.dp).box(p.BackBg, null, 15.dp).tap(onBack), contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.ArrowRight, 20.dp, p.BackIcon)
        }
        Spacer(Modifier.width(11.25.dp))
        LucideIcon(Lucide.MessageSquareText, 22.dp, p.TitleIcon)
        Spacer(Modifier.width(5.625.dp))
        WebText("پیامبانک هوشمند", 15f, p.Title, FontWeight.Black, lineHeight = 22.5f)
        Spacer(Modifier.weight(1f))
        if (state.pendingText.isNotEmpty()) {
            Row(
                modifier = Modifier.height(24.5.dp).box(p.BadgeBg, p.BadgeBorder, 15.dp).padding(horizontal = 9.375.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // نقطهٔ `animate-ping` در WebView مدام محو و بزرگ می‌شود؛ جای آن (۷٫۵dp) نگه داشته و رسم نمی‌شود.
                Spacer(Modifier.width(7.5.dp))
                Spacer(Modifier.width(5.625.dp))
                WebText(state.pendingText + " پیامک آماده ثبت", 11.25f, p.BadgeText, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun Tabs(state: PayambankUiState, p: PayambankPalette, actions: PayambankActions) {
    Row(
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.HeaderBg).padding(6.625.dp), // A-1: CSS ۵٫۶۲۵ + حاشیه
        horizontalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        val pending = state.pendingText.isNotEmpty()
        // در WebView آیکون‌ها در flex فشرده می‌شوند (عرض ۱۰٫۹/۱۳٫۶/۱۰٫۷/۱۵px)؛ همان اندازه‌ها.
        // عرض متن‌ها هم همان عرض WebView است (۵۴٫۴/۶۸٫۲، ۷۱٫۱، ۶۶٫۸px). هر سه برچسب در Chromium دوخطی می‌شوند؛
        // «الگوهای پیامک» (۶۷٫۱px) فقط ۰٫۳px از جا بیشتر است و با متریک Robolectric/دستگاه یک‌خطی می‌ماند، پس شکستن خط
        // صریح و همان نقطهٔ شکست WebView است (۵l-2). متن معنایی همان برچسب یک‌خطی می‌ماند.
        Tab(Lucide.FileText, if (pending) 10.9.dp else 13.6.dp, if (pending) 54.4.dp else 68.2.dp, "صندوق پیامک‌ها", "صندوق\nپیامک‌ها", state.tab == PayambankTab.INBOX, p, if (pending) state.pendingText else null) {
            actions.onTab(PayambankTab.INBOX)
        }
        Tab(Lucide.Sparkles, 10.7.dp, 71.1.dp, "پردازش و تست پیامک", "پردازش و تست\nپیامک", state.tab == PayambankTab.ANALYZER, p, null) {
            actions.onTab(PayambankTab.ANALYZER)
        }
        Tab(Lucide.CircleQuestionMark, 15.dp, 66.8.dp, "الگوهای پیامک", "الگوهای\nپیامک", state.tab == PayambankTab.PATTERNS, p, null) {
            actions.onTab(PayambankTab.PATTERNS)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Tab(
    icon: Lucide,
    iconSize: Dp,
    textWidth: Dp,
    label: String,
    lines: String,
    active: Boolean,
    p: PayambankPalette,
    badge: String?,
    onClick: () -> Unit,
) {
    val fg = if (active) Color.White else p.TabIdleText
    Row(
        modifier = Modifier.weight(1f).height(45.dp).box(if (active) p.TabActiveBg else p.TabIdleBg, null, 11.25.dp)
            .tap(onClick).padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        LucideIcon(icon, iconSize, if (active) Color.White else p.TabIdleText)
        Spacer(Modifier.width(5.625.dp))
        Text(
            text = lines,
            modifier = Modifier.widthIn(max = textWidth).webLineBox(11.25f, 15f).clearAndSetSemantics { text = AnnotatedString(label) },
            maxLines = 2,
            style = TextStyle(
                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 11.25.sp, lineHeight = 15.sp, color = fg,
                textAlign = TextAlign.Center, textDirection = TextDirection.Rtl,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                textMotion = WebMetrics.Motion,
            ),
        )
        if (badge != null) {
            Spacer(Modifier.width(5.625.dp))
            // زبانهٔ غیرفعال (C-4b): نشان `bg-sky-500 text-white`.
            Box(Modifier.width(10.9.dp).height(15.dp).clip(OvalShape).background(if (active) Color.White else Color(0xFF00A6F4)), contentAlignment = Alignment.Center) {
                WebText(badge, 10f, if (active) p.TabBadgeText else Color.White, FontWeight.Bold, lineHeight = 13.33f)
            }
        }
    }
}

@Composable
private fun Tools(
    state: PayambankUiState,
    p: PayambankPalette,
    onFilter: (BankSmsFilter) -> Unit,
    onQuery: (String) -> Unit,
    onUnwired: (PayambankUnwiredAction) -> Unit,
    actions: PayambankActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.375.dp)) {
        SearchField(state.query, p, onQuery)
        Row(
            modifier = Modifier.fillMaxWidth().height(33.5.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.HeaderBg).padding(3.75.dp),
            horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BankSmsFilter.values().forEach { f ->
                val active = state.filter == f
                Box(
                    modifier = Modifier.height(24.dp).box(if (active) p.FilterActiveBg else null, null, 11.25.dp)
                        .tap { onFilter(f) }.padding(horizontal = 9.375.dp),
                    contentAlignment = Alignment.Center,
                ) { WebText(f.label, 11f, if (active) p.FilterActiveText else p.FilterIdleText, FontWeight.Bold, lineHeight = 16.5f) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(33.5.dp).box(p.FetchBg, p.FetchBorder, 11.25.dp)
                .tap { onUnwired(PayambankUnwiredAction.FETCH_FROM_PHONE) },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.RefreshCw, 13.dp, p.FetchIcon)
            Spacer(Modifier.width(5.625.dp))
            WebText("دریافت از گوشی", 11f, p.FetchText, FontWeight.Bold, lineHeight = 16.5f)
        }
        if ((state.view?.totalCount ?: 0) > 0) {
            // «پاک‌سازی» در WebView `hidden sm:inline` است؛ در ۳۹۳px فقط آیکون.
            Box(
                modifier = Modifier.fillMaxWidth().height(30.dp).box(p.ClearBg, p.ClearBorder, 11.25.dp)
                    .tap(actions.onClear),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.Trash2, 13.dp, p.ClearIcon) }
        }
    }
}

@Composable
private fun SearchField(query: String, p: PayambankPalette, onQuery: (String) -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    val style = TextStyle(
        fontFamily = Vazirmatn, fontSize = 12.sp, lineHeight = 16.sp, color = p.InputText, textDirection = TextDirection.Rtl,
        textMotion = WebMetrics.Motion,
    )
    Box(
        modifier = Modifier.fillMaxWidth().height(33.dp).clip(shape).background(p.InputBg).border(1.dp, p.InputBorder, shape),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(p.InputText),
            modifier = Modifier.fillMaxWidth().padding(start = 33.75.dp, end = 11.25.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text("جستجو", style = style.copy(color = p.Placeholder))
                    inner()
                }
            },
        )
        LucideIcon(Lucide.Search, 16.dp, p.SearchIcon, modifier = Modifier.align(Alignment.CenterStart).padding(start = 11.25.dp))
    }
}

@Composable
private fun SmsCard(card: BankSmsCard, raw: RawFit, currency: String, p: PayambankPalette, actions: PayambankActions) {
    val tone = if (card.neutral) p.Neutral else if (card.isIncome) p.Income else p.Expense
    // A-1: padding = CSS ۱۵ + حاشیه؛ سه بخش (سربرگ، متن خام، پایین) با جای کسری و ارتفاع CSS هر بخش.
    FracStack(
        11.25.dp,
        modifier = Modifier.fillMaxWidth().alpha(if (card.registered) 0.8f else 1f)
            .softCard(p.isLight, RoundedCornerShape(22.5.dp), p.HeaderBg).padding(horizontal = 16.dp),
        top = 16.dp,
        bottom = 16.dp,
        heights = listOf(HEAD_HEIGHT, raw.cssHeight, FOOT_HEIGHT),
    ) {
        // سربرگ کارت (flex-wrap): ردیف اول بانک و دکمه‌های نوع، ردیف دوم مبلغ و مانده.
        // `border-b` (۱px) بیرون `pb-3` است؛ خط داخل جعبه رسم می‌شود، پس ۱۱٫۲۵ + ۱ (کل ۸۷٫۲۵).
        Column(Modifier.fillMaxWidth().height(HEAD_HEIGHT).bottomLine(p.Border).padding(bottom = 12.25.dp)) {
            Row(Modifier.fillMaxWidth().height(41.25.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(33.75.dp).box(tone.iconBg, tone.iconBorder, 15.dp),
                    contentAlignment = Alignment.Center,
                ) { LucideIcon(Lucide.Building2, 18.dp, tone.icon) }
                Spacer(Modifier.width(9.375.dp))
                Column(Modifier.weight(1f)) {
                    WebText(card.bankName, 13.125f, p.Bank, FontWeight.Black, lineHeight = 18.75f)
                    Box(Modifier.height(22.5.dp).padding(top = 3.9.dp)) {
                        // ساعت/روز/سال در WebView `font-mono` است؛ tnum فقط روی رقم‌ها اثر دارد.
                        WebText(card.receivedLabel, 10f, p.Received, lineHeight = 15f, mono = true)
                    }
                }
                TypeToggle(card, p, actions)
            }
            Spacer(Modifier.height(11.25.dp))
            Row(Modifier.height(22.5.dp)) {
                Text(
                    text = card.amountText,
                    modifier = Modifier.alignByBaseline(),
                    maxLines = 1,
                    // `font-mono tracking-tight` = وزیرمتن + tnum (A-1؛ بی tnum مبلغ حدود ۲۰dp باریک‌تر بود).
                    style = numberStyle(15f, 22.5f, tone.amount, FontWeight.Black).copy(letterSpacing = (-0.375).sp, fontFeatureSettings = PROPORTIONAL_DIGITS),
                )
                Spacer(Modifier.width(3.75.dp))
                Text(currency, Modifier.alignByBaseline(), maxLines = 1, style = numberStyle(10f, 15f, p.Muted, FontWeight.Normal))
                val balance = card.balanceText
                if (balance != null) {
                    Text(balance, Modifier.alignByBaseline(), maxLines = 1, style = numberStyle(10f, 15f, p.Muted, FontWeight.Normal).copy(fontFeatureSettings = PROPORTIONAL_DIGITS))
                }
            }
        }
        RawText(card.rawText, raw, p)
        Row(
            modifier = Modifier.fillMaxWidth().topLine(p.Border).padding(top = 4.75.dp).height(30.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val done = p.done
            Row(
                modifier = Modifier.height(24.5.dp)
                    .box(if (card.registered) done.bg else p.PendingBg, if (card.registered) done.border else p.PendingBorder, 11.25.dp)
                    .tap { actions.onStatus(card.position) }
                    .padding(horizontal = 9.375.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(if (card.registered) Lucide.CircleCheck else Lucide.Clock, 13.dp, if (card.registered) done.icon else p.PendingIcon)
                Spacer(Modifier.width(5.625.dp))
                WebText(card.statusLabel, 11.25f, if (card.registered) done.text else p.PendingText, FontWeight.Bold, lineHeight = 15f)
            }
            val account = card.accountName
            if (account != null) {
                Spacer(Modifier.width(7.5.dp))
                LucideIcon(Lucide.Landmark, 12.dp, p.Account)
                Spacer(Modifier.width(3.75.dp))
                WebText(account, 11f, p.Account, FontWeight.Medium, lineHeight = 16.5f)
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(30.dp).box(p.TrashBg, null, 11.25.dp).tap { actions.onDelete(card.position) },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.Trash2, 15.dp, p.TrashIcon) }
            Spacer(Modifier.width(7.5.dp))
            val fg = if (card.registered) p.ReActionText else Color.White
            Row(
                modifier = Modifier.height(26.25.dp).box(if (card.registered) p.ReActionBg else tone.action, null, 11.25.dp)
                    .tap { actions.onRegister(card.position) }
                    .padding(horizontal = 13.125.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Plus, 14.dp, if (card.registered) p.ReActionIcon else Color.White)
                Spacer(Modifier.width(5.625.dp))
                WebText(card.actionLabel, 11.25f, fg, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun TypeToggle(card: BankSmsCard, p: PayambankPalette, actions: PayambankActions) {
    Row(
        modifier = Modifier.height(30.25.dp).box(p.ToggleBg, p.Border, 11.25.dp).padding(1.875.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToggleButton("واریز", card.incomeSelected, p.Income, p) { actions.onType(card.position, "income") }
        ToggleButton("پرداخت", card.expenseSelected, p.Expense, p) { actions.onType(card.position, "expense") }
    }
}

@Composable
private fun ToggleButton(label: String, active: Boolean, tone: PayambankPalette.Tone, p: PayambankPalette, onClick: () -> Unit) {
    Row(
        modifier = Modifier.height(if (active) 24.5.dp else 22.5.dp)
            .box(if (active) tone.activeBg else null, if (active) tone.activeBorder else null, 7.5.dp)
            .tap(onClick).padding(horizontal = if (active) 12.25.dp else 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // آیکون تیک در حالت غیرفعال `opacity-0` است ولی جایش می‌ماند.
        LucideIcon(Lucide.Check, 13.dp, if (active) tone.check else Color.Transparent)
        Spacer(Modifier.width(5.625.dp))
        WebText(label, 11.25f, if (active) tone.activeText else p.ToggleIdle, FontWeight.Bold, lineHeight = 15f)
    }
}

/**
 * قلم `font-mono` در WebView با `data-font=vazirmatn`: `--font-mono: "Vazirmatn", …` همراه `font-feature-settings: "tnum" 1`
 * (رقم‌های هم‌پهنا). اسکریپت 240 عرض را با همین قلم می‌سنجد؛ پس Native هم با همین می‌سنجد و رسم می‌کند (۵l-2).
 */
private fun rawStyle(size: Float, color: Color) =
    numberStyle(size, size * 1.625f, color, FontWeight.Normal).copy(fontFeatureSettings = PROPORTIONAL_DIGITS)

private fun numberStyle(size: Float, lineHeight: Float, color: Color, weight: FontWeight) = TextStyle(
    fontFamily = Vazirmatn, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp, color = color,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    // A-1: advanceهای خطی Blink (عرض متن خام پیامک هم با همین سنجیده می‌شود، مثل اسکریپت 240).
    textMotion = WebMetrics.Motion,
)

/** ارتفاع CSS سربرگ کارت (۴۱٫۲۵ + ۱۱٫۲۵ + ۲۲٫۵ + ۱۱٫۲۵ + حاشیهٔ ۱) و پایین کارت (حاشیه ۱ + ۳٫۷۵ + ۳۰). */
private val HEAD_HEIGHT = 87.25.dp
private val FOOT_HEIGHT = 34.75.dp

private fun cardHeight(raw: RawFit): Dp = 16.dp + HEAD_HEIGHT + 11.25.dp + raw.cssHeight + 11.25.dp + FOOT_HEIGHT + 16.dp

/**
 * اندازهٔ متن خام یک پیامک مثل اسکریپت 240: [size] قلم، [fits] یعنی بی‌کوچک‌سازی با `whitespace-pre-wrap`، [lines] شمار سطرها و
 * [cssHeight] ارتفاع CSS کل بلوک (کادر با padding و حاشیه + فاصلهٔ خط پایه‌ای که WebView زیر کادر کوچک‌شده می‌گذارد).
 */
private class RawFit(val size: Float, val fits: Boolean, val lines: Int) {
    val cssHeight: Dp get() = (24.5f + lines * size * 1.625f + if (fits) 0f else 8.5f).dp
}

/**
 * مثل اسکریپت 240 (`font-mono` = وزیرمتن + tnum، با رقم)، اگر متن یک‌خطی در [boxMax] جا نشود در یک خط با قلم کوچک‌شده
 * (`11.25 × جا / عرض × 0.97`، سپس گام ۰٫۵ تا کف ۷px) نمایش داده می‌شود؛ وگرنه همان `whitespace-pre-wrap` با خط‌های اصلی.
 */
@Composable
private fun rememberRawFits(cards: List<BankSmsCard>, boxMax: Dp, p: PayambankPalette): Map<String, RawFit> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(cards, boxMax, density) {
        val maxPx = with(density) { boxMax.toPx() }
        val padPx = with(density) { 22.5.dp.toPx() }
        cards.map { it.rawText }.distinct().associateWith { text ->
            val oneLine = text.replace(Regex("\\s+"), " ").trim()
            fun width(size: Float): Float = measurer.measure(
                oneLine, rawStyle(size, p.RawText), softWrap = false, maxLines = 1, density = density,
            ).size.width.toFloat()
            val base = 11.25f
            val hasDigit = text.any { it in '0'..'9' || it in '۰'..'۹' || it in '٠'..'٩' }
            val natural = width(base)
            val fits = !hasDigit || natural + padPx <= maxPx + 0.5f * density.density
            if (fits) {
                // کادر `inline-block` تا عرض کارت: شمار سطرهای `pre-wrap` در عرض درونی (عرض − padding − حاشیه).
                val inner = (maxPx - padPx - with(density) { 2.dp.toPx() }).toInt().coerceAtLeast(1)
                val lines = measurer.measure(
                    text, rawStyle(base, p.RawText), constraints = Constraints(maxWidth = inner), density = density,
                ).lineCount
                RawFit(base, true, lines)
            } else {
                var size = maxOf(7f, base * maxPx / (natural + padPx) * 0.97f)
                var attempts = 0
                while (attempts < 10 && size > 7f && width(size) + padPx > maxPx + 0.5f * density.density) {
                    size = maxOf(7f, size - 0.5f)
                    attempts++
                }
                RawFit(size, false, 1)
            }
        }
    }
}

/** متن خام پیامک: کادر به اندازهٔ متن (حداکثر عرض کارت)، با اندازهٔ [fit] (۵l-2). */
@Composable
private fun RawText(text: String, fit: RawFit, p: PayambankPalette) {
    val oneLine = text.replace(Regex("\\s+"), " ").trim()
    Column(Modifier.fillMaxWidth()) {
        Box(
            (if (fit.fits) Modifier.wrapContentWidth(Alignment.Start) else Modifier.fillMaxWidth())
                .height((24.5f + fit.lines * fit.size * 1.625f).dp)
                .softCard(p.isLight, RoundedCornerShape(15.dp), p.RawBg).padding(horizontal = 11.25.dp, vertical = 11.25.dp)
                .padding(1.dp).clipToBounds(),
        ) {
            // در WebView (`dir=rtl`، `nowrap` + `overflow: hidden`) آغاز متن در سمت راست می‌ماند و انتهای آن از چپ بریده
            // می‌شود؛ متنِ پهن‌تر از کادر از سمت Start (راست) چیده می‌شود تا همان بخش دیده شود.
            Text(
                text = if (fit.fits) text else oneLine,
                modifier = if (fit.fits) Modifier else Modifier.wrapContentWidth(Alignment.Start, unbounded = true),
                maxLines = if (fit.fits) Int.MAX_VALUE else 1,
                softWrap = fit.fits,
                overflow = TextOverflow.Clip,
                style = rawStyle(fit.size, p.RawText),
            )
        }
        // شکاف خط پایه‌ای که WebView زیر کادر inline-block کوچک‌شده می‌گذارد (۴۴٫۴ در برابر ۳۵٫۹).
        if (!fit.fits) Spacer(Modifier.height(8.5.dp))
    }
}

/**
 * ستون با جای کسری هر فرزند (مثل چیدمان WebView؛ گرد کردن فقط هنگام گذاشتن، مثل `EiStack` گزارش‌ها): [heights] ارتفاع CSS هر
 * فرزند (null = ارتفاع اندازه‌گیری‌شده)، [top]/[bottom] padding کسری بالا و پایین.
 */
@Composable
private fun FracStack(
    gap: Dp,
    modifier: Modifier = Modifier,
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
    heights: List<Dp?> = emptyList(),
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)) }
        val g = gap.toPx()
        var y = top.toPx()
        val tops = placeables.mapIndexed { i, pl ->
            val t = y.roundToInt()
            y += (heights.getOrNull(i)?.toPx() ?: pl.height.toFloat()) + g
            t
        }
        val height = (if (placeables.isEmpty()) y else y - g) + bottom.toPx()
        layout(constraints.maxWidth, height.roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)) {
            placeables.forEachIndexed { i, pl -> pl.placeRelative(0, tops[i]) }
        }
    }
}

@Composable
private fun EmptyBox(p: PayambankPalette, actions: PayambankActions) {
    Column(
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.HeaderBg).padding(31.dp), // A-1: CSS ۳۰ + حاشیه
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        Box(Modifier.size(45.dp).box(p.EmptyIconBg, null, 15.dp), contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.MessageSquareText, 24.dp, p.EmptyIcon)
        }
        WebText("هیچ پیامکی در این دسته‌بندی یافت نشد", 13.125f, p.EmptyTitle, FontWeight.Bold, lineHeight = 18.75f)
        Text(
            text = "می‌توانید پیامک بانکی خود را در تب «پردازش و تست پیامک» وارد کنید یا از دکمه زیر برای درج پیامک‌های تستی استفاده نمایید.",
            style = TextStyle(
                fontFamily = Vazirmatn, fontSize = 11.25.sp, lineHeight = 18.28.sp, color = p.EmptyBody, textAlign = TextAlign.Center,
                textDirection = TextDirection.Rtl, textMotion = WebMetrics.Motion,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
        )
        Row(
            modifier = Modifier.height(30.dp).box(p.EmptyButtonBg, null, 11.25.dp)
                .tap(actions.onLoadSamples).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.RefreshCw, 14.dp, p.EmptyButtonText)
            Spacer(Modifier.width(5.625.dp))
            WebText("بارگذاری پیامک‌های تستی شتاب", 11.25f, p.EmptyButtonText, FontWeight.Bold, lineHeight = 15f)
        }
    }
}
