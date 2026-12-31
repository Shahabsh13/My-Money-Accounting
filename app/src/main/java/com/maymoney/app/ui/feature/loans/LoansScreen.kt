package com.maymoney.app.ui.feature.loans

import com.maymoney.app.ui.components.KeypadImeGuard
import com.maymoney.app.ui.components.closeKeypadOnTextFocus
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.InstallmentRow
import com.maymoney.app.domain.model.InstallmentStatusFilter
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LoanIconKind
import com.maymoney.app.domain.model.LoanListFilter
import com.maymoney.app.domain.model.LoanPageTab
import com.maymoney.app.domain.model.LoanScheduleView
import com.maymoney.app.domain.model.LoanTypeBadge
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.LoanLogo
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn
import kotlin.math.roundToInt

/**
 * صفحهٔ «وام‌ها و تسهیلات» / «خرید و اقساط» (۵j، `Sq` + 195/197/105/069) در تم تیره و روشن. فاز C (C-5): «پرداخت»، لغو پرداخت،
 * «ثبت دریافت وجه قرعه»، حذف و قفل ویرایش با [onAction] (ترتیب وام/قسط) و پنجره‌های [dialogs]. C-5b: «ثبت وام/قسط جدید» سربرگ و
 * «ثبت اولین …» حالت خالی هم از [onAction] می‌گذرند (ترتیب ۱-)؛ بی [onAction] همه [onUnwired] را صدا می‌زنند.
 */
@Composable
fun LoansScreen(
    state: LoansUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onTab: (LoanPageTab) -> Unit = {},
    onFilter: (LoanListFilter) -> Unit = {},
    onOpenSchedule: (LegacyId?) -> Unit = {},
    onCloseSchedule: () -> Unit = {},
    onScheduleStatus: (InstallmentStatusFilter) -> Unit = {},
    onScheduleLoan: (LegacyId?) -> Unit = {},
    onUnwired: (LoanUnwiredAction) -> Unit = {},
    /** فاز C (C-5): کنش دکمهٔ کارت/ردیف با ترتیب وام/قسط؛ null ⇒ [onUnwired]. */
    onAction: ((LoanUnwiredAction, Int) -> Unit)? = null,
    /** فاز C (C-5): پنجره‌های نوشتن روی صفحه؛ null ⇒ هیچ. */
    dialogs: LoanDialogActions? = null,
) {
    val act: (LoanUnwiredAction, Int) -> Unit = { a, pos -> if (onAction != null) onAction(a, pos) else onUnwired(a) }
    val density = LocalDensity.current
    val p = LoansPalette.forTheme(state.themeRaw)
    val purchase = state.tab == LoanPageTab.PURCHASES
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        // A-3: هم‌ترازی متن با مرجع موبایل (Motion + `webLineBox`)؛ مثل A-1/A-2.
        LocalWebTextMetrics provides true,
    ) {
        // B198: فقط یک صفحه‌کلید (مبلغ برنامه یا سیستم)، مثل 214.
        KeypadImeGuard(state.keypad != null)
        Box(modifier = modifier.fillMaxSize().background(p.Page).closeKeypadOnTextFocus(state.keypad != null) { dialogs?.keypadClose?.invoke() }) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
            ) {
              // A-3: پشتهٔ کسری (درس ۳ A-1): فاصله‌ها و جعبه‌های با ارتفاع CSS کسری فقط هنگام گذاشتن گرد می‌شوند.
              FracColumn {
                Header(purchase, p, onBack) { act(it, -1) }
                Gap(15f)
                Box(Modifier.css(39.5f)) { TopTabs(state.tab, p, onTab) }
                val view = state.view
                if (view != null) {
                    Gap(15f)
                    val schedule = view.schedule
                    if (schedule == null) {
                        Summary(state, purchase, p)
                        Gap(15f)
                        Box(Modifier.css(39.5f)) {
                            StatusTabs(view.activeCountText, view.completedCountText, state.filter, purchase, p, onFilter)
                        }
                        Gap(15f)
                        if (view.emptyTitle != null) {
                            if (view.emptyIsCompact) CompactEmpty(view.emptyTitle, p) else EmptyBox(view.emptyTitle, view.emptyBody.orEmpty(), view.emptyButton.orEmpty(), purchase, p) { act(it, -1) }
                        }
                        state.cards.forEachIndexed { index, card ->
                            if (index > 0 || view.emptyTitle != null) Gap(11.25f)
                            CardView(card, p, onOpenSchedule, act)
                        }
                    } else {
                        Box(Modifier.css(35.8f)) { ScheduleBack(purchase, p, onCloseSchedule) }
                        Gap(15f)
                        Schedule(state, schedule, p, onScheduleStatus, onScheduleLoan, act)
                    }
                }
              }
            }
            if (dialogs != null) LoanOverlays(state, dialogs)
        }
    }
}

/** ارتفاع CSS (dp، کسری) یک فرزند [FracColumn]؛ بی آن ارتفاع اندازه‌گیری‌شده (px صحیح) به کار می‌رود. */
private data class Css(val height: Float)

private fun Modifier.css(height: Float): Modifier = this.layoutId(Css(height))

/** فاصلهٔ کسری CSS میان فرزندان [FracColumn] (مثل `mb-3`/`space-y-*`). */
@Composable
private fun Gap(height: Float) = Box(Modifier.css(height))

/**
 * ستون با جای کسری فرزندان (درس ۳ A-1، مثل `CardStack`/`EiStack`): جای هر فرزند جمع ارتفاع‌های CSS قبلی است و فقط هنگام گذاشتن
 * گرد می‌شود؛ پس گرد کردن px هر فاصله/جعبه (۱۱٫۲۵ ⇒ ۳۴px، ۷٫۵ ⇒ ۲۳px در ۳x) روی هم جمع نمی‌شود.
 */
@Composable
private fun FracColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)) }
        var y = 0f
        val tops = measurables.mapIndexed { i, m ->
            val top = y.roundToInt()
            y += (m.layoutId as? Css)?.height?.dp?.toPx() ?: placeables[i].height.toFloat()
            top
        }
        val height = y.roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(constraints.maxWidth, height) { placeables.forEachIndexed { i, pl -> pl.placeRelative(0, tops[i]) } }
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

/** متن چندخطی با قلم و ارتفاع خط WebView. */
@Composable
private fun WrapText(
    text: String,
    sizePx: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = sizePx * 1.5f,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
    strike: Boolean = false,
    mono: Boolean = false,
) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, sizePx, color)
    val metrics = LocalWebTextMetrics.current
    Text(
        text = amountText,
        modifier = modifier.webLineBox(sizePx, lineHeight, metrics),
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = weight,
            fontSize = sizePx.sp,
            lineHeight = lineHeight.sp,
            color = amountColor,
            textAlign = align,
            textDirection = TextDirection.Rtl,
            textDecoration = if (strike) TextDecoration.LineThrough else null,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = if (metrics) WebMetrics.Motion else null,
            // `font-mono` WebView = وزیرمتن + tnum (درس ۲ A-1).
            fontFeatureSettings = PROPORTIONAL_DIGITS,
        ),
    )
}

@Composable
private fun Header(purchase: Boolean, p: LoansPalette, onBack: () -> Unit, onUnwired: (LoanUnwiredAction) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().height(37.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(37.dp).box(p.BackBg, p.BackBorder, 11.25.dp).tap(onBack),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.ArrowRight, 20.dp, p.BackIcon) }
        Spacer(Modifier.width(11.25.dp))
        WebText(if (purchase) "خرید و اقساط" else "وام‌ها و تسهیلات", 15f, p.Title, FontWeight.Black, lineHeight = 22.5f)
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .height(31.dp)
                .box(if (!purchase) Color(0xFF0084D1) else if (p.dark) Color(0xFF9810FA) else p.PurchaseTabBg, null, 15.dp)
                .tap { onUnwired(LoanUnwiredAction.ADD) }
                .padding(horizontal = 11.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Plus, 16.dp, Color.White)
            Spacer(Modifier.width(5.625.dp))
            WebText(if (purchase) "ثبت قسط جدید" else "ثبت وام جدید", 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun TopTabs(tab: LoanPageTab, p: LoansPalette, onTab: (LoanPageTab) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(39.5.dp).box(p.BarBg, p.BarBorder, 15.dp).padding(4.75.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        listOf(
            Triple(LoanPageTab.LOANS, "وام و تسهیلات", p.LoanTabBg to p.LoanTabBorder),
            Triple(LoanPageTab.PURCHASES, "خرید و اقساط", p.PurchaseTabBg to p.PurchaseTabBorder),
        ).forEach { (t, label, colors) ->
            val on = t == tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .box(if (on) colors.first else null, if (on) colors.second else null, 11.25.dp)
                    .tap { onTab(t) },
                contentAlignment = Alignment.Center,
            ) { WebText(label, 11.25f, if (on) Color.White else p.TabText, FontWeight.Bold, lineHeight = 15f) }
        }
    }
}

@Composable
private fun Summary(state: LoansUiState, purchase: Boolean, p: LoansPalette) {
    val view = state.view ?: return
    val shape = RoundedCornerShape(22.5.dp)
    val bg = p.SectionBg
    var m = Modifier.fillMaxWidth().clip(shape)
    m = if (bg != null) m.background(bg) else m.background(Brush.linearGradient(0f to Color.Transparent, 0.5f to Color(0xFF1C1917), 1f to Color(0xFF1C1917)))
    Column(m.border(1.dp, p.SectionBorder, shape).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(if (purchase) Lucide.ShoppingBag else Lucide.Landmark, 18.dp, if (purchase) p.PurchaseAccent else p.LoanAccent)
            Spacer(Modifier.width(7.5.dp))
            WebText(
                if (purchase) "خلاصه وضعیت خریدها و تعهدات اقساطی" else "خلاصه وضعیت کل تسهیلات و وام‌ها",
                11.25f, if (purchase) p.PurchaseAccentText else p.LoanAccentText, FontWeight.Bold, lineHeight = 15f,
            )
        }
        Spacer(Modifier.height(15.dp + 3.75.dp))
        val labels = if (purchase) listOf("ارزش کل فاکتورها", "پیش‌پرداخت نقدی", "اقساط پرداخت‌شده", "مانده اقساط کل")
        else listOf("اصل مبالغ وام", "کل مبالغ بازپرداخت", "اقساط پرداخت‌شده", "مانده بدهی کل وام‌ها")
        val labelColors = listOf(p.Muted, if (purchase) p.Purple else p.Muted, p.Emerald, p.Rose)
        val valueColors = listOf(p.Value1, if (purchase) p.Purple else p.Value2, p.Emerald, p.Rose)
        for (rowIndex in 0..1) {
            if (rowIndex == 1) Spacer(Modifier.height(9.375.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                for (col in 0..1) {
                    val i = rowIndex * 2 + col
                    Column(Modifier.weight(1f).height(65.8.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.StatBg).padding(12.25.dp)) {
                        WebText(labels[i], 10f, labelColors[i], lineHeight = 15f)
                        Spacer(Modifier.height(3.75.dp))
                        WebText(state.summaryTexts.getOrElse(i) { "" }, 11.25f, valueColors[i], FontWeight.Black, lineHeight = 22.5f, mono = true)
                    }
                }
            }
        }
        Spacer(Modifier.height(15.dp + 3.75.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            WebText(if (purchase) "پیشرفت بازپرداخت اقساط خریدها:" else "پیشرفت بازپرداخت کل وام‌ها:", 11f, p.Muted, FontWeight.Medium, lineHeight = 16.5f)
            Spacer(Modifier.weight(1f))
            WebText("%" + te(view.summary.progressPercent), 11f, if (purchase) p.PurchasePercent else p.LoanPercent, FontWeight.Bold, lineHeight = 16.5f, mono = true)
        }
        Spacer(Modifier.height(5.625.dp))
        ProgressBar(view.summary.progressPercent, purchase, p)
    }
}

@Composable
private fun ProgressBar(percent: Int, purchase: Boolean, p: LoansPalette) {
    Box(Modifier.fillMaxWidth().height(7.5.dp).clip(RoundedCornerShape(50)).background(p.Track)) {
        if (percent > 0) {
            Box(
                Modifier
                    .fillMaxWidth(percent / 100f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    // `bg-gradient-to-r` در صفحهٔ RTL هم از چپ به راست است: چپ = sky/purple، راست = emerald.
                    .background(Brush.horizontalGradient(listOf(if (purchase) Color(0xFFAD46FF) else Color(0xFF00A6F4), Color(0xFF00BC7D)))),
            )
        }
    }
}

@Composable
private fun StatusTabs(
    activeText: String,
    completedText: String,
    filter: LoanListFilter,
    purchase: Boolean,
    p: LoansPalette,
    onFilter: (LoanListFilter) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(39.5.dp).box(p.BarBg, p.BarBorder, 15.dp).padding(4.75.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        listOf(LoanListFilter.ACTIVE to activeText, LoanListFilter.COMPLETED to completedText).forEach { (f, label) ->
            val on = f == filter
            val bg = when {
                !on -> p.StatusOffBg
                purchase -> p.PurchaseStatusBg
                f == LoanListFilter.COMPLETED -> p.DoneBg
                else -> p.LoanStatusBg
            }
            val border = when {
                !on -> p.StatusOffBorder
                purchase -> p.PurchaseStatusBorder
                f == LoanListFilter.COMPLETED -> p.DoneBorder
                else -> p.LoanStatusBorder
            }
            val text = when {
                !on -> p.StatusOffText
                purchase -> p.PurchaseStatusText
                f == LoanListFilter.COMPLETED -> p.DoneText
                else -> p.LoanStatusText
            }
            Box(Modifier.weight(1f).fillMaxHeight().box(bg, border, 11.25.dp).tap { onFilter(f) }, contentAlignment = Alignment.Center) {
                WebText(label, 11.25f, text, FontWeight.Bold, lineHeight = 15f, mono = true)
            }
        }
    }
}

@Composable
private fun EmptyBox(title: String, body: String, button: String, purchase: Boolean, p: LoansPalette, onUnwired: (LoanUnwiredAction) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.EmptyBg).padding(31.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(52.5.dp).box(p.EmptyIconBg, p.EmptyIconBorder, 15.dp), contentAlignment = Alignment.Center) {
            LucideIcon(if (purchase) Lucide.ShoppingBag else Lucide.Landmark, 28.dp, p.EmptyIcon)
        }
        Spacer(Modifier.height(11.25.dp))
        WebText(title, 13.125f, p.EmptyTitle, FontWeight.Bold, lineHeight = 18.75f)
        Spacer(Modifier.height(11.25.dp))
        WrapText(body, 11.25f, p.Muted, lineHeight = 18.28f, align = TextAlign.Center, modifier = Modifier.widthIn(max = 296.dp))
        Spacer(Modifier.height(11.25.dp))
        Row(
            modifier = Modifier
                .height(34.8.dp)
                .box(if (purchase) Color(0xFF9810FA) else Color(0xFF0084D1), null, 11.25.dp)
                .tap { onUnwired(LoanUnwiredAction.ADD_FIRST) }
                .padding(horizontal = 18.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Plus, 16.dp, Color.White)
            Spacer(Modifier.width(7.5.dp))
            WebText(button, 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun CompactEmpty(text: String, p: LoansPalette) {
    Box(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.EmptyBg).padding(31.dp), contentAlignment = Alignment.Center) {
        WebText(text, 11.25f, p.Muted, lineHeight = 15f)
    }
}

@Composable
private fun Chip(text: String, bg: Color, fg: Color, border: Color, icon: Lucide? = null, iconColor: Color = fg, bold: Boolean = true) {
    Row(
        modifier = Modifier.height(20.8.dp).box(bg, border, 5.625.dp).padding(horizontal = 8.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            LucideIcon(icon, 11.dp, iconColor)
            Spacer(Modifier.width(3.75.dp))
        }
        WebText(text, 10f, fg, if (bold) FontWeight.Bold else FontWeight.Normal, lineHeight = 15f)
    }
}

private fun badgeIcon(type: LoanTypeBadge): Lucide = when (type) {
    LoanTypeBadge.BANK_LOAN -> Lucide.Landmark
    LoanTypeBadge.ORG_LOAN -> Lucide.Building2
    LoanTypeBadge.PERSONAL -> Lucide.Handshake
    LoanTypeBadge.PURCHASE -> Lucide.ShoppingBag
    LoanTypeBadge.LOTTERY -> Lucide.Ticket
    LoanTypeBadge.OTHER_INSTALLMENT -> Lucide.CircleQuestionMark
}

@Composable
private fun IconBox(kind: LoanIconKind, glyph: String?, size: Dp, radius: Dp, logo: Dp, p: LoansPalette, numberText: String? = null) {
    if (kind == LoanIconKind.LOAN_LOGO) {
        Box(Modifier.size(size).box(Color.White, Color(0x7394A3B8), radius), contentAlignment = Alignment.Center) {
            LoanLogo(Modifier.size(logo))
        }
    } else {
        Box(Modifier.size(size).box(p.IconBoxBg, p.IconBoxBorder, radius), contentAlignment = Alignment.Center) {
            if (kind == LoanIconKind.GLYPH) WebText(glyph.orEmpty(), logo.value, p.Name, lineHeight = logo.value)
            else WebText(numberText.orEmpty(), 11.25f, p.RowLabel, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardView(ui: LoanCardUi, p: LoansPalette, onOpenSchedule: (LegacyId?) -> Unit, onAction: (LoanUnwiredAction, Int) -> Unit) {
    val card = ui.card
    val onUnwired: (LoanUnwiredAction) -> Unit = { onAction(it, card.position) }
    val purchase = card.badge.isPurchase
    FracColumn(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.CardBg).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                IconBox(card.iconKind, card.glyph, 45.dp, 15.dp, 32.dp, p)
                Spacer(Modifier.width(11.25.dp))
                Column(Modifier.weight(1f)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                        Box(Modifier.height(20.8.dp), contentAlignment = Alignment.CenterStart) {
                            WebText(card.name, 13.125f, p.Name, FontWeight.Bold, lineHeight = 18.75f)
                        }
                        val b = p.badge(card.badge)
                        Chip(card.badge.label, b[0], b[1], b[2], badgeIcon(card.badge), b[3])
                        card.seller?.let { Chip(it, p.SellerBg, p.SellerText, p.SellerBorder, bold = false) }
                        if (card.completed) Chip("تسویه شده", p.DoneBg, p.DoneText, p.DoneBorder)
                        if (card.hasOverdue) Chip("قسط معوقه دارد", p.OverdueBg, p.OverdueText, p.OverdueBorder)
                    }
                    Spacer(Modifier.height(3.75.dp))
                    val detail = buildAnnotatedString {
                        append(card.detailPrefix + " ")
                        withStyle(SpanStyle(color = p.DetailDate)) { append(card.dateLabel) }
                        append(" • ")
                        withStyle(SpanStyle(color = p.DetailCount)) { append(card.countText) }
                        append(" " + card.countUnit)
                        ui.fallbackAmountText?.let { append(" $it") }
                    }
                    val metrics = LocalWebTextMetrics.current
                    Text(
                        text = detail,
                        modifier = Modifier.webLineBox(11f, 16.5f, metrics),
                        style = TextStyle(
                            fontFamily = Vazirmatn, fontSize = 11.sp, lineHeight = 16.5.sp, color = p.Detail,
                            textDirection = TextDirection.Rtl,
                            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                            textMotion = if (metrics) WebMetrics.Motion else null,
                            // تاریخ و شمار اقساط `font-mono` هستند؛ tnum فقط روی ارقام اثر دارد.
                            fontFeatureSettings = PROPORTIONAL_DIGITS,
                        ),
                    )
                }
            }
            Spacer(Modifier.width(11.25.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                Box(Modifier.size(30.dp).box(p.ActionBg, null, 11.25.dp).tap { onUnwired(LoanUnwiredAction.EDIT) }, contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.Pencil, 15.dp, p.ActionIcon)
                }
                Box(Modifier.size(30.dp).box(p.ActionBg2, null, 11.25.dp).tap { onUnwired(LoanUnwiredAction.DELETE) }, contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.Trash2, 15.dp, p.ActionIcon)
                }
            }
        }
        Gap(15f)
        // جدول ۲×۲ با ارتفاع CSS ۹۲٫۴ و سطرهای کسری (۱۲٫۲۵ و ۴۹٫۹۵)؛ پیش‌تر ۹۳٫۰ (گرد کردن ۷٫۵، ۳۰٫۲ و ۱۲٫۲۵).
        Box(Modifier.css(92.4f).fillMaxWidth().height(92.4.dp).box(p.GridBg, p.GridBorder, 15.dp)) {
            val cells = listOf(
                Triple(card.amountLabel, ui.amountText, p.Muted to p.GridValue),
                Triple(card.secondLabel, ui.secondText, if (card.secondIsDownPayment) p.Purple to p.Purple else p.Muted to p.GridValue),
                Triple(card.paidLabel, ui.paidText, p.Emerald to p.Emerald),
                Triple(card.remainingLabel, ui.remainingText, p.Rose to p.Rose),
            )
            for (r in 0..1) {
                Row(
                    Modifier.fillMaxWidth().offset(y = (12.25f + r * (30.2f + 7.5f)).dp).padding(horizontal = 12.25.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.5.dp),
                ) {
                    for (c in 0..1) {
                        val (label, value, colors) = cells[r * 2 + c]
                        // ارتفاع ثابت خانه مثل WebView (۱۳٫۳۳ + ۱٫۸۷۵ + ۱۵)؛ A-3: هر سطر جعبهٔ CSS خودش (`webLineBox`) با متن
                        // وسط آن (پیش‌تر متن از بالای جعبه با ارتفاع طبیعی رسم می‌شد و ~۳٫۵dp پایین‌تر بود). مبلغ `font-mono`.
                        Column(Modifier.weight(1f).height(30.2.dp)) {
                            WebText(label, 10f, colors.first, lineHeight = 40f / 3f)
                            Spacer(Modifier.height(1.875.dp))
                            WebText(value, 11.25f, colors.second, FontWeight.Bold, lineHeight = 15f, mono = true)
                        }
                    }
                }
            }
        }
        ui.feeText?.let { fee ->
            Gap(15f)
            Row(
                Modifier.css(35.8f).fillMaxWidth().height(35.8.dp).box(p.AmberBg, p.AmberBorder, 11.25.dp).padding(horizontal = 10.375.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Info, 14.dp, p.AmberIcon)
                Spacer(Modifier.width(5.625.dp))
                WebText("کارمزد اولیه کسر شده توسط بانک:", 11.25f, p.AmberText, lineHeight = 15f)
                Spacer(Modifier.weight(1f))
                WebText(fee, 11.25f, p.AmberText, FontWeight.Bold, lineHeight = 15f, mono = true)
            }
        }
        card.lotteryReceived?.let { received ->
            Gap(15f)
            Row(
                Modifier.fillMaxWidth().box(p.AmberBg, p.AmberBorder, 15.dp).padding(12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Ticket, 16.dp, p.AmberIcon)
                Spacer(Modifier.width(7.5.dp))
                Column(Modifier.weight(1f)) {
                    WrapText(
                        if (received) "وجه قرعه‌کشی دریافت شده است" else "وجه قرعه‌کشی هنوز دریافت نشده است",
                        11.25f, p.AmberText, FontWeight.Bold, lineHeight = 15f,
                    )
                    card.lotteryNote?.takeIf { !received }?.let { WebText("نوبت: $it", 11f, p.AmberNote, lineHeight = 44f / 3f) }
                }
                if (!received) {
                    Spacer(Modifier.width(7.5.dp))
                    Row(
                        Modifier.height(26.3.dp).box(p.LotteryButtonBg, null, 11.25.dp).tap { onUnwired(LoanUnwiredAction.LOTTERY_RECEIVED) }.padding(horizontal = 11.25.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LucideIcon(Lucide.Gift, 14.dp, p.LotteryButtonText)
                        Spacer(Modifier.width(3.75.dp))
                        WebText("ثبت دریافت وجه قرعه", 11.25f, p.LotteryButtonText, FontWeight.Bold, lineHeight = 15f)
                    }
                }
            }
        }
        Gap(15f)
        Row(Modifier.css(16.5f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // ارقام «N از M» و درصد `font-mono` هستند (tnum).
            WebText(card.progressText, 11f, p.ProgressText, lineHeight = 16.5f, mono = true)
            Spacer(Modifier.weight(1f))
            WebText("%" + te(card.progressPercent), 11f, if (purchase) p.PurchaseBarPercent else p.LoanBarPercent, FontWeight.Bold, lineHeight = 16.5f, mono = true)
        }
        Gap(5.625f)
        Box(Modifier.css(7.5f)) { ProgressBar(card.progressPercent, purchase, p) }
        Gap(15f)
        Box(Modifier.css(1f).fillMaxWidth().height(1.dp).background(p.CardBorder))
        // `border-t` + `pt-1`: خط جدا رسم می‌شود، پس فقط ۳٫۷۵ (پیش‌تر ۴٫۷۵).
        Gap(3.75f)
        Row(Modifier.css(15f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.tap { onOpenSchedule(card.id) }, verticalAlignment = Alignment.CenterVertically) {
                WebText(card.linkText, 11.25f, if (purchase) p.PurchaseLink else p.LoanLink, FontWeight.Bold, lineHeight = 15f)
                Spacer(Modifier.width(3.75.dp))
                LucideIcon(Lucide.ChevronLeft, 14.dp, if (purchase) p.PurchaseLink else p.LoanLink)
            }
            Spacer(Modifier.weight(1f))
            WebText(card.note, 11f, p.Note, lineHeight = 44f / 3f)
        }
    }
}

@Composable
private fun ScheduleBack(purchase: Boolean, p: LoansPalette, onClose: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(35.8.dp).box(p.ScheduleBackBg, p.ScheduleBackBorder, 11.25.dp).tap(onClose),
        contentAlignment = Alignment.Center,
    ) {
        WebText(if (purchase) "بازگشت به فهرست خریدها" else "بازگشت به فهرست وام‌ها", 11.25f, p.ScheduleBackText, FontWeight.Bold, lineHeight = 15f)
    }
}

@Composable
private fun Schedule(
    state: LoansUiState,
    schedule: LoanScheduleView,
    p: LoansPalette,
    onStatus: (InstallmentStatusFilter) -> Unit,
    onLoan: (LegacyId?) -> Unit,
    onAction: (LoanUnwiredAction, Int) -> Unit,
) {
    schedule.bannerText?.let { banner ->
        Row(
            Modifier.css(50.4f).fillMaxWidth().height(50.4.dp).box(p.BannerBg, p.BannerBorder, 15.dp).padding(horizontal = 14.125.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.CircleAlert, 17.dp, p.BannerIcon)
            Spacer(Modifier.width(7.5.dp))
            WebText(banner, 11.25f, p.BannerText, FontWeight.Bold, lineHeight = 15f, mono = true)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.height(22.2.dp).box(Color(0xFFEC003F), null, 11.25.dp).tap { onStatus(InstallmentStatusFilter.OVERDUE) }.padding(horizontal = 9.375.dp),
                contentAlignment = Alignment.Center,
            ) { WebText("نمایش معوقه‌ها", 11f, Color.White, FontWeight.Bold, lineHeight = 44f / 3f) }
        }
        Gap(15f)
    }
    Row(Modifier.css(28.3f).fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
        listOf(
            Triple(InstallmentStatusFilter.ALL, "همه اقساط (" + te(schedule.totalCount) + ")", Color(0xFF0084D1)),
            Triple(InstallmentStatusFilter.PENDING, "در انتظار", Color(0xFF0084D1)),
            Triple(InstallmentStatusFilter.OVERDUE, "سررسید گذشته (" + te(schedule.overdueCount) + ")", Color(0xFFEC003F)),
            Triple(InstallmentStatusFilter.PAID, "پرداخت‌شده", Color(0xFF009966)),
        ).forEach { (status, label, onBg) ->
            val on = status == schedule.selection.status
            Box(
                Modifier.height(28.3.dp).box(if (on) onBg else p.ChipOffBg, if (on) null else p.ChipOffBorder, 11.25.dp).tap { onStatus(status) }.padding(horizontal = 12.25.dp),
                contentAlignment = Alignment.Center,
            ) { WebText(label, 11.25f, if (on) Color.White else p.ChipOffText, FontWeight.Bold, lineHeight = 15f, mono = true) }
        }
    }
    Gap(9.375f)
    LoanSelect(schedule, p, onLoan)
    Gap(15f)
    if (state.rows.isEmpty()) {
        Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.EmptyBg).padding(31.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LucideIcon(Lucide.CalendarDays, 28.dp, p.EmptyIcon)
            Spacer(Modifier.height(7.5.dp))
            WebText(schedule.emptyText, 11.25f, p.Muted, lineHeight = 15f)
        }
    }
    state.rows.forEachIndexed { index, ui ->
        if (index > 0) Gap(9.375f)
        RowView(ui, state.currencyLabel, p, onAction)
    }
}

@Composable
private fun LoanSelect(schedule: LoanScheduleView, p: LoansPalette, onLoan: (LegacyId?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(33.3.dp).box(p.SelectBg, p.SelectBorder, 11.25.dp).tap { open = !open }.padding(horizontal = 12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WebText(schedule.selectedText, 12f, p.SelectText, lineHeight = 18f)
            Spacer(Modifier.weight(1f))
            LucideIcon(Lucide.ChevronDown, 14.dp, p.SelectText)
        }
        if (open) {
            // N12/B189: Back فهرست باز را می‌بندد و روی همین صفحه می‌ماند.
            androidx.activity.compose.BackHandler { open = false }
            Column(Modifier.fillMaxWidth().box(p.SelectBg, p.SelectBorder, 11.25.dp)) {
                schedule.options.forEach { (id, label) ->
                    Box(Modifier.fillMaxWidth().tap { open = false; onLoan(id) }.padding(horizontal = 12.25.dp, vertical = 7.5.dp)) {
                        WebText(label, 12f, p.SelectText, lineHeight = 18f)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowView(ui: InstallmentRowUi, currency: String, p: LoansPalette, onAction: (LoanUnwiredAction, Int) -> Unit) {
    val row = ui.row
    val onUnwired: (LoanUnwiredAction) -> Unit = { onAction(it, row.position) }
    val bg = if (row.overdue) p.RowOverdueBg else p.RowBg
    val border = if (row.overdue) p.RowOverdueBorder else p.RowBorder
    Row(
        Modifier.fillMaxWidth().box(bg, border, 15.dp).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.paid && row.iconKind == LoanIconKind.LOAN_LOGO && !p.dark) {
            Box(Modifier.size(33.8.dp).box(p.PaidBoxBg, p.PaidBoxBorder, 11.25.dp), contentAlignment = Alignment.Center) { LoanLogo(Modifier.size(22.dp)) }
        } else {
            IconBox(row.iconKind, row.glyph, 33.8.dp, 11.25.dp, 22.dp, p, row.numberText)
        }
        Spacer(Modifier.width(11.25.dp))
        // ستون ۱۵ + ۱٫۸۷۵ + ۳۳٫۵ = ۵۰٫۳۷۵ (CSS).
        if (row.overdue) {
            OverdueText(row, p, Modifier.weight(1f))
        } else Column(Modifier.weight(1f).height(50.375.dp)) {
            Row(Modifier.height(15.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText(row.loanName, 11.25f, p.Name, FontWeight.Bold, lineHeight = 15f)
                Spacer(Modifier.width(7.5.dp))
                WrapText(row.label, 10f, p.RowLabel, lineHeight = 15f, mono = true)
            }
            Spacer(Modifier.height(1.875.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.CalendarDays, 12.dp, p.RowDue)
                Spacer(Modifier.width(7.5.dp))
                // A-3: هر برچسب در WebView دو سطر ۱۶٫۵ است و تاریخ `inline-block` اسکریپت auto-fit (۷px/۱۰٫۵) بالای سطر دوم
                // می‌نشیند و سطر را ۱۷ می‌کند ⇒ جعبهٔ ۳۳٫۵ (کاوش `getBoundingClientRect` مرجع)؛ پیش‌تر ستون ۲۸٫۳ و وسط‌چین بود.
                // B38: ستون «پرداخت در» پهنای خودش را می‌گیرد (برچسب کامل) و ستون سررسید باقی را؛ تاریخ ۷px بلند در هر ستون با «…»
                // کوتاه می‌شود. WebView این دو را روی هم می‌اندازد (تاریخ‌ها از جعبهٔ ۵۴/۵۷dp بیرون می‌زنند، آیکون تقویم ۶٫۴dp می‌شود).
                Column(Modifier.weight(1f, fill = false).height(33.5.dp)) { DueLabel(row.dueText, p) }
                row.paidText?.let { paid ->
                    Spacer(Modifier.width(7.5.dp))
                    LabelColumn(Modifier.height(33.5.dp)) {
                        WebText("● پرداخت در", 11f, p.RowPaidMarker, lineHeight = 16.5f)
                        WebText(paid.removePrefix("● پرداخت در "), 7f, p.DetailDate, lineHeight = 10.5f, mono = true, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Spacer(Modifier.width(11.25.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            WrapText(ui.amountText, 11.25f, if (row.paid) p.RowPaidAmount else p.RowAmount, FontWeight.Black, lineHeight = 15f, strike = row.paid, mono = true)
            WebText(currency, 10f, p.RowCurrency, lineHeight = 15f)
        }
        Spacer(Modifier.width(11.25.dp))
        if (row.paid) {
            Box(Modifier.size(29.dp).box(p.ActionBg, null, 11.25.dp).tap { onUnwired(LoanUnwiredAction.CANCEL_PAYMENT) }, contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.RotateCcw, 14.dp, p.ActionIcon)
            }
        } else {
            Row(
                Modifier.height(26.3.dp).box(p.PayBg, null, 11.25.dp).tap { onUnwired(LoanUnwiredAction.PAY) }.padding(horizontal = 11.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Check, 14.dp, Color.White)
                Spacer(Modifier.width(3.75.dp))
                WebText("پرداخت", 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

/** ستونی به پهنای فرزند اول (برچسب)؛ فرزندان بعدی (تاریخ ۷px) حداکثر همان پهنا را می‌گیرند و با «…» کوتاه می‌شوند (B38). */
@Composable
private fun LabelColumn(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val first = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val rest = measurables.drop(1).map { it.measure(Constraints(maxWidth = first.width)) }
        val all = listOf(first) + rest
        val height = all.sumOf { it.height }.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(first.width, height) {
            var y = 0
            all.forEach { pl -> pl.placeRelative(0, y); y += pl.height }
        }
    }
}

/** «سررسید:» و تاریخ ۷px/۱۰٫۵ اسکریپت auto-fit (`font-mono`) زیر آن؛ تاریخ بلند با «…» کوتاه می‌شود (B38). */
@Composable
private fun DueLabel(dueText: String, p: LoansPalette) {
    WebText("سررسید:", 11f, p.RowDue, lineHeight = 16.5f)
    // اسکریپت numeric-text-auto-fit برچسب تاریخ را تا ۷px کوچک می‌کند تا در ستون جا شود.
    WebText(dueText.removePrefix("سررسید: "), 7f, p.DetailDate, lineHeight = 10.5f, mono = true, overflow = TextOverflow.Ellipsis)
}

/**
 * متن ردیف قسط سررسیدگذشته (B38). WebView گروه مبلغ + «پرداخت» را `shrink-0` می‌گذارد و چون جا نمی‌شود دکمه تا x=۸٫۷ از کارت
 * بیرون می‌زند؛ ستون متن ۱۰۶٫۸ می‌ماند و نام، «قسط N از M» و «● سررسید گذشته» چندسطری می‌شوند. Native دکمه را داخل کارت نگه
 * می‌دارد، پس ستون متن باریک‌تر است؛ به‌جای شکستن واژه‌ها، «قسط N از M» و «● سررسید گذشته» اگر جا نشوند به سطر بعد می‌روند.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverdueText(row: InstallmentRow, p: LoansPalette, modifier: Modifier) {
    Column(modifier) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            WebText(row.loanName, 11.25f, p.Name, FontWeight.Bold, lineHeight = 15f)
            WebText(row.label, 10f, p.RowLabel, lineHeight = 15f, mono = true)
        }
        Spacer(Modifier.height(1.875.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.CalendarDays, 12.dp, p.RowDue)
                Spacer(Modifier.width(7.5.dp))
                Column(Modifier.height(33.5.dp)) { DueLabel(row.dueText, p) }
            }
            WebText("● سررسید گذشته", 11f, p.RowOverdueMarker, FontWeight.Bold, lineHeight = 16.5f)
        }
    }
}

private fun te(value: Int): String = value.toString().map { if (it in '0'..'9') "۰۱۲۳۴۵۶۷۸۹"[it - '0'] else it }.joinToString("")
