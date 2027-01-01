package com.maymoney.app.ui.feature.recurring

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.border
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.maymoney.app.ui.feature.homewidgets.HomeWidgetsPalette
import com.maymoney.app.ui.components.KeypadImeGuard
import com.maymoney.app.ui.components.closeKeypadOnTextFocus
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.RecurringFilter
import com.maymoney.app.domain.model.RecurringKind
import com.maymoney.app.domain.model.ShortcutRow
import com.maymoney.app.domain.model.ShortcutRowKind
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ دوتایی فقط-خواندنی «دوره‌ای و میانبرهای سریع» (بند ۳) در تم تیره و روشن: زبانهٔ «دوره‌ای» همان `Aq` («تراکنش‌های
 * دوره‌ای») و زبانهٔ «میانبرهای سریع» همان `P9` («مدیریت میانبرها»)، با نوار زبانهٔ مشترک `__HesabnoRecurringShortcutTabs`.
 * زبانه و فیلتر فقط نمایش را عوض می‌کنند. فاز C (C-7): «تعریف جدید»، «ثبت نوبت جاری»، توقف/فعال‌سازی، ویرایش، حذف، «میانبر جدید»،
 * ویرایش و حذف میانبر [onAction] را با جای قلم صدا می‌زنند (B237: جابه‌جایی با لمس طولانی و کشیدن ⇒ [onMoveShortcut]؛ کلید فعال‌سازی
 * و پیکان‌ها حذف شدند) (بی آن [onUnwired]) و لایه‌های نوشتن با [dialogs]. زیرعنوان سربرگ «تراکنش‌های دوره‌ای» و «مدیریت
 * میانبرها» مثل WebView در ۳۹۳px پنهان است. قلم ارقام (`font-mono` در WebView) وزیرمتن با `tnum` است.
 */
@Composable
fun RecurringScreen(
    state: RecurringUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onTab: (RecurringTab) -> Unit = {},
    onFilter: (RecurringFilter) -> Unit = {},
    onUnwired: (RecurringAction) -> Unit = {},
    /** فاز C (C-7): کنش دکمهٔ سربرگ/کارت/ردیف با جای قلم (سربرگ -۱)؛ null ⇒ [onUnwired]. */
    onAction: ((RecurringAction, Int) -> Unit)? = null,
    /** فاز C (C-7): لایه‌های نوشتن (فرم‌ها، انتخابگرها، پنجرهٔ حذف، پیام‌ها)؛ null ⇒ بی لایه. */
    dialogs: RecurringDialogActions? = null,
    /** B237: رها کردن میانبر کشیده‌شده (جای قلم مبدأ، جای قلم مقصد). */
    onMoveShortcut: ((Int, Int) -> Unit)? = null,
    /** B237 (فقط آزمون تصویری): حالت کشیدن آغازین (ردیف در حال کشیدن، ردیف مقصد). */
    initialShortcutDrag: Pair<Int, Int?>? = null,
) {
    val act: (RecurringAction, Int) -> Unit = { a, pos -> if (onAction != null) onAction(a, pos) else onUnwired(a) }
    val density = LocalDensity.current
    val p = RecurringPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        // هم‌ترازی A-1 (تصمیم مالک ۲۰۲۶-۱۲-۱۳، تقسیم تأییدشدهٔ ۲۰۲۶-۱۲-۱۹): advanceهای خطی Blink و جعبهٔ سطر CSS.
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
                if (state.tab == RecurringTab.RECURRING) {
                    RecurringHeader(p, onBack) { act(RecurringAction.ADD_RULE, -1) }
                    Spacer(Modifier.height(15.dp))
                    Tabs(state.tab, p, onTab)
                    if (state.view != null) RecurringBody(state, p, onFilter, act)
                } else {
                    ShortcutsHeader(p, onBack) { act(RecurringAction.ADD_SHORTCUT, -1) }
                    Spacer(Modifier.height(15.dp))
                    Tabs(state.tab, p, onTab)
                    Spacer(Modifier.height(15.dp))
                    InfoBox(p)
                    val rows = state.shortcuts?.rows
                    if (rows != null) {
                        Spacer(Modifier.height(15.dp))
                        if (rows.isEmpty()) ShortcutsEmpty(p)
                        // B237: کشیدن با لمس طولانی دستگیره؛ رها کردن روی ردیف دیگر ⇒ [onMoveShortcut] (از جای قلم به جای ردیف مقصد).
                        val drag = remember {
                            ShortcutDragState().apply { initialShortcutDrag?.let { (from, to) -> dragging = from; target = to } }
                        }
                        drag.onMove = onMoveShortcut ?: { _, _ -> }
                        rows.forEachIndexed { i, row ->
                            if (i > 0) Spacer(Modifier.height(9.375.dp))
                            ShortcutRowView(row, p, act, drag, state.themeRaw)
                        }
                    }
                }
            }
            if (dialogs != null) RecurringOverlays(state, dialogs)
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

/** حاشیهٔ خط‌چین (`border-dashed`) با گوشهٔ گرد. */
private fun Modifier.dashed(color: Color, radius: Dp): Modifier = this.drawBehind {
    val w = 1.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(w / 2, w / 2),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
    )
}

/** متن با اندازه/ارتفاع خط px وب؛ [mono] = `font-mono` WebView (وزیرمتن + `tnum`). */
@Composable
private fun T(
    text: String,
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = size * 1.5f,
    mono: Boolean = false,
    maxLines: Int = 1,
    align: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    Text(
        text = amountText,
        modifier = modifier.webLineBox(size, lineHeight, LocalWebTextMetrics.current),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = overflow,
        style = style(size, amountColor, weight, lineHeight, mono).copy(textAlign = align),
    )
}

private fun style(size: Float, color: Color, weight: FontWeight, lineHeight: Float, mono: Boolean) = TextStyle(
    fontFamily = Vazirmatn,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    color = color,
    fontFeatureSettings = PROPORTIONAL_DIGITS,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    // این صفحه همیشه LocalWebTextMetrics را روشن می‌دهد (A-1)؛ advanceهای خطی مثل Blink.
    textMotion = WebText.Motion,
)

@Composable
private fun BackButton(p: RecurringPalette, onBack: () -> Unit) {
    Box(Modifier.size(37.dp).box(p.BackBg, p.Border, 11.25.dp).tap(onBack), contentAlignment = Alignment.Center) {
        LucideIcon(Lucide.ArrowRight, 20.dp, p.BackIcon)
    }
}

@Composable
private fun RecurringHeader(p: RecurringPalette, onBack: () -> Unit, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(37.dp), verticalAlignment = Alignment.CenterVertically) {
        BackButton(p, onBack)
        Spacer(Modifier.width(7.5.dp))
        T("تراکنش‌های دوره‌ای", 16.875f, p.Title, FontWeight.Black, lineHeight = 26.25f)
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.height(31.dp).clip(RoundedCornerShape(11.25.dp))
                // `bg-gradient-to-r`: از چپ (amber-500) به راست (amber-600)، مستقل از جهت متن.
                .background(Brush.horizontalGradient(listOf(p.AddRecurringFrom, p.AddRecurringTo)))
                .tap(onAdd).padding(horizontal = 13.125.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Plus, 16.dp, p.AddRecurringText)
            Spacer(Modifier.width(5.625.dp))
            T("تعریف جدید", 11.25f, p.AddRecurringText, FontWeight.Black, lineHeight = 15f)
        }
    }
}

@Composable
private fun ShortcutsHeader(p: RecurringPalette, onBack: () -> Unit, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(37.dp), verticalAlignment = Alignment.CenterVertically) {
        BackButton(p, onBack)
        Spacer(Modifier.width(11.25.dp))
        T("مدیریت میانبرها", 18.75f, p.Title, FontWeight.Black, lineHeight = 26.25f, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(11.25.dp))
        Row(
            modifier = Modifier.height(31.dp).box(p.AddShortcutBg, null, 11.25.dp).tap(onAdd).padding(horizontal = 11.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Plus, 16.dp, p.AddShortcutText)
            Spacer(Modifier.width(5.625.dp))
            T("میانبر جدید", 11.25f, p.AddShortcutText, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun Tabs(tab: RecurringTab, p: RecurringPalette, onTab: (RecurringTab) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.Box).padding(4.75.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        TabButton("دوره‌ای", tab == RecurringTab.RECURRING, p.TabActiveRecurring, Color.White, p) { onTab(RecurringTab.RECURRING) }
        TabButton("میانبرهای سریع", tab == RecurringTab.SHORTCUTS, p.TabActiveShortcuts, p.TabActiveShortcutsText, p) {
            onTab(RecurringTab.SHORTCUTS)
        }
    }
}

@Composable
private fun RowScope.TabButton(label: String, active: Boolean, bg: Color, fg: Color, p: RecurringPalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier.weight(1f).height(30.dp).box(if (active) bg else null, null, 11.25.dp).tap(onClick),
        contentAlignment = Alignment.Center,
    ) {
        T(label, 11.25f, if (active) fg else p.TabIdleText, FontWeight.Bold, lineHeight = 15f)
    }
}

@Composable
private fun RecurringBody(
    state: RecurringUiState,
    p: RecurringPalette,
    onFilter: (RecurringFilter) -> Unit,
    act: (RecurringAction, Int) -> Unit,
) {
    Spacer(Modifier.height(15.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
        SummaryCard("هزینه‌های ماهانه دوره‌ای", Lucide.TrendingDown, p.SummaryExpenseLabel, p.SummaryExpenseIcon, state.expenseText, "مجموع تعهدات دوره‌ای در ماه", p)
        SummaryCard("درآمدهای ماهانه دوره‌ای", Lucide.TrendingUp, p.SummaryIncomeLabel, p.SummaryIncomeIcon, state.incomeText, "حقوق و درآمدهای مستمر", p)
    }
    if (state.dueText.isNotEmpty()) {
        Spacer(Modifier.height(15.dp))
        Row(
            modifier = Modifier.fillMaxWidth().box(p.BannerBg, p.BannerBorder, 15.dp).padding(12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.CircleAlert, 18.dp, p.BannerIcon)
            Spacer(Modifier.width(9.375.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        withStyle(SpanStyle(fontFeatureSettings = PROPORTIONAL_DIGITS)) { append(state.dueText) }
                        append(" تراکنش دوره‌ای")
                    }
                    append(" آماده ثبت یا سررسید شده‌اند.")
                },
                maxLines = 2,
                modifier = Modifier.webLineBox(11.25f, 15f),
                style = style(11.25f, p.BannerText, FontWeight.Normal, 15f, false),
            )
        }
    }
    Spacer(Modifier.height(15.dp))
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 3.75.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val labels = listOf("همه", "هزینه‌ها", "درآمدها", "انتقال‌ها", "متوقف‌شده")
        val active = listOf(p.FilterAll, p.FilterExpense, p.FilterIncome, p.FilterTransfer, p.FilterPaused)
        RecurringFilter.values().forEachIndexed { i, f ->
            val on = state.filter == f
            val count = state.filterCounts.getOrElse(i) { "" }
            Box(
                modifier = Modifier.height(if (on) 26.25.dp else 28.25.dp)
                    .box(if (on) active[i].bg else p.FilterIdleBg, if (on) null else p.FilterIdleBorder, 11.25.dp)
                    .tap { onFilter(f) }.padding(horizontal = if (on) 11.25.dp else 12.25.dp),
                contentAlignment = Alignment.Center,
            ) {
                T("${labels[i]} ($count)", 11.25f, if (on) active[i].text else p.FilterIdleText, FontWeight.Bold, lineHeight = 15f, mono = true)
            }
        }
    }
    Spacer(Modifier.height(15.dp))
    if (state.cards.isEmpty()) RecurringEmpty(p) { act(RecurringAction.ADD_RULE, -1) }
    state.cards.forEachIndexed { i, c ->
        if (i > 0) Spacer(Modifier.height(11.25.dp))
        RuleCard(c, p) { a -> act(a, c.card.position) }
    }
}

@Composable
private fun RowScope.SummaryCard(label: String, icon: Lucide, labelColor: Color, iconColor: Color, value: String, sub: String, p: RecurringPalette) {
    Column(Modifier.weight(1f).softCard(p.isLight, RoundedCornerShape(15.dp), p.Box).padding(14.125.dp)) {
        Row(Modifier.fillMaxWidth().height(16.5.dp), verticalAlignment = Alignment.CenterVertically) {
            T(label, 11f, labelColor, FontWeight.Bold, lineHeight = 16.5f, modifier = Modifier.weight(1f))
            LucideIcon(icon, 15.dp, iconColor)
        }
        Spacer(Modifier.height(3.75.dp))
        T(value, 13.125f, p.SummaryValue, FontWeight.Black, lineHeight = 18.75f, mono = true)
        Spacer(Modifier.height(3.75.dp))
        T(sub, 10f, p.Muted, lineHeight = 15f)
    }
}

private fun kindColors(kind: RecurringKind, p: RecurringPalette) = when (kind) {
    RecurringKind.EXPENSE -> p.Expense
    RecurringKind.INCOME -> p.Income
    RecurringKind.TRANSFER -> p.Transfer
    RecurringKind.UNKNOWN -> p.Unknown
}

@Composable
private fun Chip(text: String, bg: Color, border: Color, fg: Color) {
    Box(
        modifier = Modifier.height(19.25.dp).box(bg, border, 50.dp).padding(horizontal = 8.5.dp),
        contentAlignment = Alignment.Center,
    ) {
        T(text, 9f, fg, FontWeight.Bold, lineHeight = 13.5f)
    }
}

@Composable
private fun RuleCard(ui: RecurringCardUi, p: RecurringPalette, onUnwired: (RecurringAction) -> Unit) {
    val c = ui.card
    val k = kindColors(c.kind, p)
    val border = when {
        c.paused -> p.CardPausedBorder
        c.due -> p.CardDueBorder
        else -> p.Border
    }
    Column(
        modifier = Modifier.fillMaxWidth().alpha(if (c.paused) 0.75f else 1f).softCard(p.isLight, RoundedCornerShape(15.dp), p.Box).padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier.padding(top = 1.875.dp).size(36.75.dp).box(k.boxBg, k.boxBorder, 11.25.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = when (c.kind) {
                        RecurringKind.EXPENSE -> Lucide.ArrowUpLeft
                        RecurringKind.INCOME -> Lucide.ArrowDownRight
                        RecurringKind.TRANSFER -> Lucide.ArrowLeftRight
                        RecurringKind.UNKNOWN -> Lucide.Repeat2
                    }
                    LucideIcon(icon, 16.dp, k.icon)
                }
                Spacer(Modifier.width(9.375.dp))
                Column(Modifier.weight(1f)) {
                    Row(Modifier.height(19.25.dp), verticalAlignment = Alignment.CenterVertically) {
                        T(c.title, 11.25f, p.Title, FontWeight.Black, lineHeight = 15f, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(7.5.dp))
                        Chip(c.badge, k.badgeBg, k.boxBorder, k.badgeText)
                        if (c.paused) {
                            Spacer(Modifier.width(7.5.dp))
                            Chip("متوقف شده", p.PausedChipBg, p.PausedChipBorder, p.PausedChipText)
                        }
                    }
                    Spacer(Modifier.height(3.75.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        T(c.categoryText, 11f, p.Meta, lineHeight = 16.5f, maxLines = 3, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(3.75.dp))
                        T("·", 11f, p.Meta, lineHeight = 16.5f)
                        Spacer(Modifier.width(3.75.dp))
                        if (ui.bankLogo != null) {
                            BankMark(ui.bankLogo, c.accountText, p)
                            Spacer(Modifier.width(5.dp))
                        }
                        T(c.accountText, 11f, p.Meta, lineHeight = 16.5f)
                    }
                }
            }
            Spacer(Modifier.width(7.5.dp))
            Column(horizontalAlignment = Alignment.End) {
                // A-1 (مرجع موبایل): سطر مبلغ با علامت «−»/«+» در WebView جعبهٔ سطر ۲۲٫۵ دارد (مبلغ وسط آن، +۴؛ «ماهانه» +۲۴٫۴ از بالا)،
                // ولی با «⇄» انتقال فقط ۱۵ (مبلغ +۰، دوره +۱۶٫۹). همان دو هندسه؛ پیش‌تر هر دو با +۴ و +۲۰٫۹ رسم می‌شد.
                val signed = ui.amountText.firstOrNull()?.let { it == '−' || it == '+' || it == '-' } == true
                if (signed) Spacer(Modifier.height(4.dp))
                T(ui.amountText, 11.25f, k.amount, FontWeight.Black, lineHeight = 15f, mono = true)
                Spacer(Modifier.height(if (signed) 5.375.dp else 1.875.dp))
                T(c.frequencyText, 10f, p.Muted, lineHeight = 15f, mono = true)
            }
        }
        Spacer(Modifier.height(11.25.dp))
        Row(
            modifier = Modifier.fillMaxWidth().box(p.DueBoxBg, p.DueBoxBorder, 11.25.dp).padding(10.375.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Calendar, 13.dp, p.DueIcon)
            Spacer(Modifier.width(5.625.dp))
            T("سررسید بعدی:", 11f, p.DueLabel, lineHeight = 16.5f)
            Spacer(Modifier.width(5.625.dp))
            T(c.nextDueText, 11f, if (c.due) p.DueDateOverdue else p.DueDate, FontWeight.Bold, lineHeight = 16.5f, mono = true)
            if (c.due && !c.paused) {
                Spacer(Modifier.width(5.625.dp))
                Box(Modifier.height(17.25.dp).box(p.DueChipBg, null, 3.75.dp).padding(horizontal = 5.625.dp), contentAlignment = Alignment.Center) {
                    T("سررسید شده", 9f, p.DueChipText, FontWeight.Bold, lineHeight = 13.5f)
                }
            }
            Spacer(Modifier.weight(1f))
            T(c.executionsText, 10f, p.Muted, lineHeight = 15f, mono = true)
        }
        Spacer(Modifier.height(11.25.dp))
        Row(
            modifier = Modifier.fillMaxWidth().topLine(p.FooterLine).padding(top = 4.75.dp).height(29.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (c.canRegister) {
                Row(
                    modifier = Modifier.height(29.75.dp).box(p.RegisterBg, p.RegisterBorder, 11.25.dp)
                        .tap { onUnwired(RecurringAction.REGISTER) }.padding(horizontal = 12.25.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(Lucide.Zap, 13.dp, p.RegisterIcon)
                    Spacer(Modifier.width(5.625.dp))
                    T("ثبت نوبت جاری", 11f, p.RegisterText, FontWeight.Bold, lineHeight = 16.5f)
                }
            }
            Spacer(Modifier.weight(1f))
            if (c.canToggle) {
                IconButton(if (c.paused) Lucide.Play else Lucide.Pause, if (c.paused) p.PlayIcon else p.IconButton, null) {
                    onUnwired(RecurringAction.TOGGLE_RULE)
                }
                Spacer(Modifier.width(3.75.dp))
            }
            IconButton(Lucide.Pencil, p.IconButton, null) { onUnwired(RecurringAction.EDIT_RULE) }
            Spacer(Modifier.width(3.75.dp))
            IconButton(Lucide.Trash2, p.TrashIcon, p.TrashBg) { onUnwired(RecurringAction.DELETE_RULE) }
        }
    }
}

@Composable
private fun IconButton(icon: Lucide, color: Color, bg: Color?, onClick: () -> Unit) {
    Box(Modifier.size(29.dp).box(bg, null, 7.5.dp).tap(onClick), contentAlignment = Alignment.Center) {
        LucideIcon(icon, 14.dp, color)
    }
}

@Composable
private fun BankMark(logo: ByteArray, label: String, p: RecurringPalette) {
    val bitmap = remember(logo) { BitmapFactory.decodeByteArray(logo, 0, logo.size)?.asImageBitmap() }
    Box(Modifier.size(18.dp).box(p.BankMarkBg, p.BankMarkBorder, 6.dp).padding(3.dp)) {
        if (bitmap != null) Image(bitmap, label, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

@Composable
private fun RecurringEmpty(p: RecurringPalette, onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.Box).padding(31.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(45.dp).box(p.EmptyIconBg, null, 15.dp), contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.Repeat2, 24.dp, p.EmptyIcon)
        }
        Spacer(Modifier.height(11.25.dp))
        T("هیچ تراکنش دوره‌ای در این فیلتر یافت نشد", 11.25f, p.EmptyTitle, FontWeight.Bold, lineHeight = 15f, align = TextAlign.Center, modifier = Modifier.height(15.dp))
        Spacer(Modifier.height(11.25.dp))
        T(
            "می‌توانید برای اجاره، حقوق، شارژ و اشتراک‌ها تراکنش زمان‌بندی‌شده بسازید.", 11f, p.EmptyBody, lineHeight = 16.5f,
            maxLines = 2, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().height(33.dp),
        )
        Spacer(Modifier.height(11.25.dp))
        Row(
            modifier = Modifier.height(30.dp).box(p.EmptyButtonBg, null, 11.25.dp).tap(onAdd).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Plus, 14.dp, p.EmptyButtonText)
            Spacer(Modifier.width(5.625.dp))
            T("تعریف اولین تراکنش دوره‌ای", 11.25f, p.EmptyButtonText, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun InfoBox(p: RecurringPalette) {
    Row(
        modifier = Modifier.fillMaxWidth().box(p.InfoBg, p.InfoBorder, 15.dp).padding(14.125.dp),
        verticalAlignment = Alignment.Top,
    ) {
        LucideIcon(Lucide.Zap, 18.dp, p.InfoIcon, modifier = Modifier.padding(top = 1.875.dp))
        Spacer(Modifier.width(9.375.dp))
        T(
            "با کلیک روی هر میانبر در صفحه اصلی، فرم ثبت تراکنش با اطلاعات از پیش تعیین‌شده باز می‌شود و ثبت نهایی فقط پس از بازبینی شما صورت می‌گیرد.",
            11.25f, p.InfoText, lineHeight = 18.28f, maxLines = 4, modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ShortcutsEmpty(p: RecurringPalette) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.5.dp)).background(p.Box).dashed(p.EmptyDashedBorder, 22.5.dp)
            .padding(46.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LucideIcon(Lucide.Zap, 32.dp, p.Grip)
        Spacer(Modifier.height(11.25.dp))
        T("میانبری تعریف نشده است", 11.25f, p.EmptyTitle, FontWeight.Bold, lineHeight = 15f, align = TextAlign.Center, modifier = Modifier.height(15.dp))
        Spacer(Modifier.height(11.25.dp))
        T(
            "برای ایجاد دسترسی سریع به تراکنش‌های تکراری، میانبر جدید بسازید.", 11f, p.EmptyBody, lineHeight = 16.5f,
            maxLines = 2, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().height(33.dp),
        )
    }
}

/**
 * B237 (۲۰۲۷-۰۱-۰۲): ردیف «مدیریت میانبرها» بی پیکان‌های ↑↓ و بی کلید فعال/غیرفعال (همهٔ میانبرها در داشبورد دیده می‌شوند)؛ جابه‌جایی
 * با **لمس طولانی و کشیدن** دستگیرهٔ ⠿، با همان سبک کشیدن «تنظیمات صفحه اول» (ردیف در حال کشیدن شفافیت ۰٫۴ و `scale 0.98` با حاشیهٔ
 * بنفش، ردیف مقصد حاشیهٔ بنفش روشن؛ رنگ‌ها از [HomeWidgetsPalette]).
 */
@Composable
private fun ShortcutRowView(
    row: ShortcutRow,
    p: RecurringPalette,
    act: (RecurringAction, Int) -> Unit,
    drag: ShortcutDragState,
    themeRaw: String?,
) {
    val onUnwired: (RecurringAction) -> Unit = { act(it, row.position) }
    val k = when (row.kind) {
        ShortcutRowKind.INCOME -> p.ShortcutIncome
        ShortcutRowKind.TRANSFER -> p.ShortcutTransfer
        ShortcutRowKind.EXPENSE -> p.ShortcutExpense
        ShortcutRowKind.OTHER -> p.ShortcutOther
    }
    val dragColors = HomeWidgetsPalette.forTheme(themeRaw)
    val dragging = drag.dragging == row.position
    val target = drag.target == row.position
    val shape = RoundedCornerShape(15.dp)
    val handle = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val current by rememberUpdatedState(drag)
    Layout(
        modifier = Modifier.fillMaxWidth()
            .onGloballyPositioned { drag.rows[row.position] = it.boundsInRoot() }
            .then(if (dragging) Modifier.alpha(0.4f).scale(0.98f) else Modifier)
            .softCard(p.isLight, shape, if (dragging) dragColors.DragBg else p.Box)
            .then(
                when {
                    dragging -> Modifier.border(1.dp, dragColors.DragBorder, shape)
                    target -> Modifier.border(1.dp, dragColors.TargetBorder, shape)
                    else -> Modifier
                },
            )
            .testTag(SHORTCUT_ROW_TAG + row.position)
            // A-1: CSS ۱۱٫۲۵ + حاشیه = ۱۲٫۲۵؛ پایین ۱۲ تا ارتفاع ردیف به px (۳x) ۲۰۲ = ۶۷٫۳۳ شود (WebView ۶۷٫۳۷۵)، نه ۲۰۳.
            .padding(start = 12.25.dp, end = 12.25.dp, top = 12.25.dp, bottom = 12.dp),
        content = {
            Box(
                Modifier.size(26.25.dp)
                    .onGloballyPositioned { handle[0] = it }
                    .pointerInput(row.position) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { current.start(row.position) },
                            onDragEnd = { current.end() },
                            onDragCancel = { current.cancel() },
                            onDrag = { change, _ ->
                                change.consume()
                                val y = handle[0]?.takeIf { it.isAttached }?.localToRoot(change.position)?.y
                                current.over(y?.let { yy -> current.rows.entries.firstOrNull { yy >= it.value.top && yy <= it.value.bottom }?.key })
                            },
                        )
                    }
                    .testTag(SHORTCUT_HANDLE_TAG + row.position)
                    .semantics { contentDescription = "جابه‌جایی با لمس طولانی و کشیدن" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.GripVertical, 18.dp, p.Grip) }
            Box(Modifier.size(33.75.dp).box(k.boxBg, k.boxBorder, 11.25.dp), contentAlignment = Alignment.Center) {
                val icon = when (row.kind) {
                    ShortcutRowKind.INCOME -> Lucide.TrendingUp
                    ShortcutRowKind.TRANSFER -> Lucide.ArrowLeftRight
                    ShortcutRowKind.EXPENSE -> Lucide.TrendingDown
                    ShortcutRowKind.OTHER -> Lucide.Zap
                }
                LucideIcon(icon, 16.dp, k.icon)
            }
            Column {
                Row(Modifier.height(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(row.name, 11.25f, p.Title, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(7.5.dp))
                    Box(Modifier.height(14.25.dp).box(k.badgeBg, null, 3.75.dp).padding(horizontal = 5.625.dp), contentAlignment = Alignment.Center) {
                        T(row.badge, 9.5f, k.badgeText, FontWeight.Medium, lineHeight = 14.25f)
                    }
                }
                Spacer(Modifier.height(1.875.dp))
                T(row.subtitle, 11f, p.Muted, lineHeight = 16.5f, mono = true, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(26.25.dp).tap { onUnwired(RecurringAction.EDIT_SHORTCUT) }, contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.Pencil, 15.dp, p.IconButton)
            }
            Box(
                Modifier.size(26.25.dp).box(p.ShortcutTrashBg, null, 7.5.dp).tap { onUnwired(RecurringAction.DELETE_SHORTCUT) },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.Trash2, 15.dp, p.ShortcutTrash)
            }
        },
    ) { measurables, constraints ->
        val gap = 9.375.dp.roundToPx()
        val fixed = listOf(0, 1, 3, 4).map { measurables[it].measure(Constraints()) }
        val fixedWidth = fixed.sumOf { it.width } + gap * 4
        val textWidth = (constraints.maxWidth - fixedWidth).coerceAtLeast(0)
        val text = measurables[2].measure(Constraints(minWidth = textWidth, maxWidth = textWidth))
        val placeables = listOf(fixed[0], fixed[1], text, fixed[2], fixed[3])
        val height = placeables.maxOf { it.height }
        layout(constraints.maxWidth, height) {
            var x = 0
            placeables.forEach { pl ->
                pl.placeRelative(x, (height - pl.height) / 2)
                x += pl.width + gap
            }
        }
    }
}

/** B237: برچسب آزمون ردیف و دستگیرهٔ میانبر (+ جای قلم). */
const val SHORTCUT_ROW_TAG = "shortcut-row-"
const val SHORTCUT_HANDLE_TAG = "shortcut-handle-"
