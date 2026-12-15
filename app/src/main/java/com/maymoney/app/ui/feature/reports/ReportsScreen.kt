package com.maymoney.app.ui.feature.reports

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.ReportBreakdownView
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.HomeAction
import com.maymoney.app.ui.feature.home.HomeBottomNav
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.home.LocalHomePalette
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ سادهٔ فقط-خواندنی «گزارش‌ها»، پورت `rq` (و پوستهٔ `aq` با کلید «ساده/پیشرفته») در ۳۹۳dp با ابعاد computed style
 * WebView: سربرگ، دورهٔ قبل/بعد و برچسب دوره، زبانه‌های «هزینه/درآمد» و نوار سهم، جمع و اختلاف/میانگین، نمودار
 * «مقایسه» یا «روزانه/ماهانه» (Canvas)، «پولم کجا خرج شده؟» (فهرست یا دایره‌ای) و نوار پایین (زبانهٔ «گزارش‌ها» فعال).
 * «پیشرفته»، لمس ردیف تفکیک (ریز سرفصل `sq`) و لمس ستون روزانه هنوز بومی نیستند و فقط رویداد می‌دهند.
 */
@Composable
fun ReportsScreen(
    state: ReportsUiState,
    modifier: Modifier = Modifier,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onOpenSheet: () -> Unit = {},
    onCloseSheet: () -> Unit = {},
    onPeriodType: (ReportPeriodType) -> Unit = {},
    onSide: (ReportSide) -> Unit = {},
    onChartMode: (ReportChartMode) -> Unit = {},
    onBreakdown: (ReportBreakdownView) -> Unit = {},
    onAdvanced: () -> Unit = {},
    onCategory: (String) -> Unit = {},
    onAction: (HomeAction) -> Unit = {},
    onHome: () -> Unit = {},
) {
    val density = LocalDensity.current
    val palette = ReportsPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalHomePalette provides HomePalette.forTheme(state.themeRaw),
        // گذر میانی: گزارش‌ها با مرجع موبایل سنجیده شده است؛ همهٔ متن‌های رقم‌دار WebView tabular-nums دارند (کاوش fvn).
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
    ) {
        Box(modifier = modifier.fillMaxSize().background(palette.Page)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
            ) {
                Header(palette, onAdvanced)
                if (state.loaded) {
                    Spacer(Modifier.height(15.dp))
                    PeriodRow(state, palette, onPrevious, onNext, onOpenSheet)
                    Spacer(Modifier.height(15.dp))
                    SideTabs(state, palette, onSide)
                    Spacer(Modifier.height(15.dp))
                    Summary(state, palette)
                    Spacer(Modifier.height(15.dp))
                    ChartCard(state, palette, onChartMode)
                    Spacer(Modifier.height(11.25.dp))
                    BreakdownCard(state, palette, onBreakdown, onCategory)
                }
            }
            HomeBottomNav(modifier = Modifier.align(Alignment.BottomCenter), onAction = onAction, activeIndex = 2, onHome = onHome)
            if (state.sheetOpen) PeriodSheet(state, palette, onCloseSheet, onPeriodType)
        }
    }
}

/** لمس بدون موج (مثل دکمه‌های WebView). */
@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun Modifier.box(color: Color, border: Color?, radius: Dp, width: Dp = 1.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape).background(color).then(if (border != null) Modifier.border(width, border, shape) else Modifier)
}

/**
 * حلقهٔ `ring-*` تیلویند: نوار توپر به پهنای [width] بیرون از لبه (همان شعاع + پهنا). فقط نوار رسم می‌شود تا زیر
 * زمینهٔ نیمه‌شفاف (مثل `bg-rose-500/15`) رنگ حلقه دیده نشود.
 */
private fun Modifier.ring(color: Color, width: Dp, radius: Dp): Modifier = this.drawBehind {
    val w = width.toPx()
    val r = radius.toPx() + w / 2
    drawRoundRect(
        color, topLeft = Offset(-w / 2, -w / 2), size = Size(size.width + w, size.height + w), cornerRadius = CornerRadius(r, r),
        style = Stroke(width = w),
    )
}

@Composable
private fun Header(palette: ReportsPalette, onAdvanced: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 3.75.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WebText("گزارش‌ها", 18.75f, palette.Title, FontWeight.Black, lineHeight = 26.25f)
        Row(
            // p-[4px] + حاشیهٔ ۱px (حاشیهٔ Compose داخل جعبه رسم می‌شود؛ جعبه ۳۸٫۳dp مثل WebView).
            Modifier.box(palette.ModeBox, palette.ModeBoxBorder, 15.dp).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModeButton("ساده", Lucide.Sparkles, palette.SimpleBg, palette.SimpleBorder, palette.SimpleText, palette.ModeWeight) {}
            ModeButton("پیشرفته", Lucide.Layers, palette.AdvancedBg, palette.AdvancedBorder, palette.AdvancedText, palette.ModeWeight, onAdvanced)
        }
    }
}

@Composable
private fun ModeButton(label: String, icon: Lucide, bg: Color, border: Color, text: Color, weight: FontWeight, onClick: () -> Unit) {
    Row(
        Modifier.box(bg, border, 11.25.dp).tap(onClick).padding(horizontal = 11.25.dp + 1.dp, vertical = 5.625.dp + 1.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 13.dp, text)
        WebText(label, 11.25f, text, weight, lineHeight = 15f)
    }
}

@Composable
private fun PeriodRow(state: ReportsUiState, palette: ReportsPalette, onPrevious: () -> Unit, onNext: () -> Unit, onOpenSheet: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 7.5.dp, end = 7.5.dp, top = 3.75.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SquareButton(Lucide.ChevronRight, palette, "دوره قبل", onPrevious)
        Row(
            Modifier.box(palette.PeriodButton, palette.PeriodBorder, 15.dp).tap(onOpenSheet).padding(horizontal = 18.75.dp + 1.dp, vertical = 9.375.dp + 1.dp),
            horizontalArrangement = Arrangement.spacedBy(7.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WebText(state.periodLabel, 13.125f, palette.PeriodText, FontWeight.Black, lineHeight = 18.75f, letterSpacingPx = TRACKING_TIGHT * 13.125f)
            LucideIcon(Lucide.ChevronDown, 16.dp, palette.PeriodChevron)
        }
        SquareButton(Lucide.ChevronLeft, palette, "دوره بعد", onNext)
    }
}

@Composable
private fun SquareButton(icon: Lucide, palette: ReportsPalette, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(37.5.dp).box(palette.NavButton, palette.NavButtonBorder, 15.dp).tap(onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, 20.dp, palette.NavIcon) }
}

@Composable
private fun SideTabs(state: ReportsUiState, palette: ReportsPalette, onSide: (ReportSide) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
            val expense = state.side == ReportSide.EXPENSE
            SideTab("هزینه", Lucide.CircleMinus, expense, true, palette, Modifier.weight(1f)) { onSide(ReportSide.EXPENSE) }
            SideTab("درآمد", Lucide.CirclePlus, !expense, false, palette, Modifier.weight(1f)) { onSide(ReportSide.INCOME) }
        }
        Spacer(Modifier.height(7.5.dp))
        ShareBar(state, palette)
    }
}

@Composable
private fun SideTab(label: String, icon: Lucide, active: Boolean, expense: Boolean, palette: ReportsPalette, modifier: Modifier, onClick: () -> Unit) {
    val bg = if (!active) palette.TabBg else if (expense) palette.ExpenseActiveBg else palette.IncomeActiveBg
    val border = if (!active) palette.TabBorder else if (expense) palette.ExpenseActiveBorder else palette.IncomeActiveBorder
    val text = if (!active) palette.TabText else if (expense) palette.ExpenseActiveText else palette.IncomeActiveText
    val tint = if (!active) palette.TabIcon else if (expense) palette.ExpenseActiveIcon else palette.IncomeActiveIcon
    val ring = if (!active) null else if (expense) palette.ExpenseActiveRing else palette.IncomeActiveRing
    Row(
        modifier = modifier
            .height(35.8.dp)
            .then(if (ring != null) Modifier.ring(ring, 1.dp, 15.dp) else Modifier)
            .box(bg, border, 15.dp)
            .tap(onClick)
            .padding(horizontal = 11.25.dp),
        horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WebText(label, 11.25f, text, palette.TabWeight, lineHeight = 15f)
        LucideIcon(icon, 15.dp, tint)
    }
}

@Composable
private fun ShareBar(state: ReportsUiState, palette: ReportsPalette) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(5.6.dp).box(palette.ShareTrack, null, 50.dp).padding(1.875.dp)) {
        // عرض‌های درصدی با فاصلهٔ ۳٫۷۵ فلکس به نسبت کوچک می‌شوند.
        val gap = 3.75.dp
        val usable = maxWidth - gap
        val total = (state.expenseShare + state.incomeShare).coerceAtLeast(0.0001f)
        val scale = if (total > 100f) 100f / total else 1f
        Row(Modifier.fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Box(Modifier.width(usable * (state.expenseShare / 100f * scale).coerceIn(0f, 1f)).fillMaxHeight().box(palette.ShareExpense, null, 50.dp))
            Box(Modifier.width(usable * (state.incomeShare / 100f * scale).coerceIn(0f, 1f)).fillMaxHeight().box(palette.ShareIncome, null, 50.dp))
        }
    }
}

private fun roleColor(role: String, palette: ReportsPalette): Color = when (role) {
    "amber" -> palette.Amber
    "rose" -> palette.Rose
    "neutral" -> palette.DiffText
    else -> palette.Emerald
}

@Composable
private fun Summary(state: ReportsUiState, palette: ReportsPalette) {
    Column(Modifier.fillMaxWidth().padding(top = 3.75.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            WebText(state.caption, 11.25f, palette.Caption, FontWeight.Medium, lineHeight = 15f, modifier = Modifier.padding(bottom = 4.dp))
            WebText(state.valueText, 22.5f, palette.Value, FontWeight.Black, lineHeight = 30f, letterSpacingPx = TRACKING_TIGHT * 22.5f)
        }
        Spacer(Modifier.height(1.875.dp))
        Row(
            Modifier.padding(top = 3.75.dp).height(15.dp),
            horizontalArrangement = Arrangement.spacedBy(5.625.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (state.summaryKind) {
                "fiscal" -> WebText(state.summaryText, 11.25f, palette.Amber.copy(alpha = 0.9f), FontWeight.Medium, lineHeight = 15f)
                "average" -> {
                    WebText(state.summaryText, 11.25f, palette.DiffText, palette.DiffWeight, lineHeight = 15f)
                    WebText(state.summaryAmount, 11.25f, palette.AverageAmount, FontWeight.Bold, lineHeight = 15f)
                }
                else -> {
                    val iconColor = when (state.diffIconRole) {
                        "amber" -> palette.AmberIcon
                        "emerald" -> palette.EmeraldIcon
                        else -> palette.NeutralIcon
                    }
                    LucideIcon(state.diffIcon, if (state.diffIconRole == "neutral") 13.dp else 15.dp, iconColor)
                    WebText(state.summaryText, 11.25f, palette.DiffText, palette.DiffWeight, lineHeight = 15f)
                    WebText(state.summaryAmount, 11.25f, roleColor(state.diffAmountRole, palette), FontWeight.Black, lineHeight = 15f)
                }
            }
        }
    }
}

@Composable
private fun ChartCard(state: ReportsUiState, palette: ReportsPalette, onChartMode: (ReportChartMode) -> Unit) {
    Column(Modifier.fillMaxWidth().box(palette.Card, palette.CardBorder, 22.5.dp).padding(15.dp + 1.dp)) {
        Box(Modifier.fillMaxWidth().height(195.dp).clip(RoundedCornerShape(0.dp))) {
            if (state.chartMode == ReportChartMode.COMPARE) CompareChart(state, palette) else DailyChart(state, palette)
        }
        Spacer(Modifier.height(11.25.dp))
        Row(Modifier.fillMaxWidth().padding(top = 7.5.dp), horizontalArrangement = Arrangement.Center) {
            Row(
                Modifier.box(palette.ToggleBox, palette.ToggleBorder, 15.dp).padding(3.75.dp + 1.dp),
                horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            ) {
                ToggleButton("مقایسه", Lucide.ChartPie, state.chartMode == ReportChartMode.COMPARE, false, palette) { onChartMode(ReportChartMode.COMPARE) }
                ToggleButton(state.dailyToggleLabel, Lucide.ChartNoAxesColumn, state.chartMode == ReportChartMode.DAILY, state.dailyDisabled, palette) {
                    if (!state.dailyDisabled) onChartMode(ReportChartMode.DAILY)
                }
            }
        }
    }
}

@Composable
private fun ToggleButton(label: String, icon: Lucide, active: Boolean, disabled: Boolean, palette: ReportsPalette, onClick: () -> Unit) {
    val color = when {
        disabled -> Color(0xFF64748B)
        active -> palette.ToggleActiveText
        else -> palette.ToggleText
    }
    Row(
        Modifier
            .then(if (disabled) Modifier.alpha(0.3f) else Modifier)
            .box(if (active) palette.ToggleActive else Color.Transparent, null, 11.25.dp)
            .tap(onClick)
            .padding(horizontal = 15.dp, vertical = 5.625.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 14.dp, color)
        WebText(label, 11.25f, color, palette.ToggleWeight, lineHeight = 15f)
    }
}

@Composable
private fun CompareChart(state: ReportsUiState, palette: ReportsPalette) {
    val barArea = 161.25f
    val expense = state.side == ReportSide.EXPENSE
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(172.5.dp).padding(start = 7.5.dp, end = 7.5.dp, top = 7.5.dp, bottom = 3.75.dp),
            horizontalArrangement = Arrangement.spacedBy(11.25.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (!state.yearly) SideBar(state.previousHeight, barArea, palette)
            Box(
                Modifier
                    .width(if (state.yearly) 120.dp else 92.dp)
                    .height((state.currentHeight / 100f * barArea).dp)
                    .ring(palette.CompareRing, 2.dp, 15.dp)
                    .box(if (expense) palette.CompareExpense else palette.CompareIncome, null, 15.dp),
            )
            if (!state.yearly) SideBar(state.nextHeight, barArea, palette)
        }
        // ردیف برچسب‌ها در WebView بلوکی می‌شود (اثر CSS اپ) و فقط سطر اول در جعبهٔ overflow-hidden دیده می‌شود.
        Box(Modifier.fillMaxWidth().height(22.5.dp).padding(start = 7.5.dp, end = 7.5.dp)) {
            if (state.compareAxisIsCenter) {
                Box(Modifier.padding(top = 7.8.dp).width(if (state.yearly) 160.dp else 92.dp).align(Alignment.TopStart).padding(horizontal = 3.75.dp)) {
                    WebText(
                        state.compareAxisLabel, 11.25f, palette.AxisCenter, FontWeight.Black, lineHeight = 15f,
                        modifier = Modifier.align(Alignment.Center), overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                WebText(state.compareAxisLabel, 11.25f, palette.AxisSide, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.padding(top = 7.8.dp).align(Alignment.TopStart))
            }
        }
    }
}

@Composable
private fun SideBar(height: Float?, barArea: Float, palette: ReportsPalette) {
    if (height == null) {
        Spacer(Modifier.width(76.dp))
        return
    }
    val shape = RoundedCornerShape(15.dp)
    Box(
        Modifier
            .width(76.dp)
            .height((height / 100f * barArea).dp)
            .clip(shape)
            .background(palette.CompareSide)
            .border(1.dp, palette.CompareSideRing, shape),
    )
}

@Composable
private fun DailyChart(state: ReportsUiState, palette: ReportsPalette) {
    val expense = state.side == ReportSide.EXPENSE
    val barColor = if (expense) palette.DayExpense else palette.DayIncome
    val dotColor = palette.DayDot
    val yearly = state.yearly
    Column(Modifier.fillMaxSize()) {
        // dir=ltr: روز اول در چپ؛ ستون‌ها flex-1 با حداقل/حداکثر پهنا و justify-between با فاصلهٔ ۳٫۷۵.
        Canvas(Modifier.fillMaxWidth().height(172.5.dp).padding(start = 3.75.dp, end = 3.75.dp, top = 7.5.dp, bottom = 3.75.dp)) {
            val n = state.days.size
            if (n == 0) return@Canvas
            val gap = 3.75.dp.toPx()
            val minW = (if (yearly) 14 else 6).dp.toPx()
            val maxW = (if (yearly) 28 else 16).dp.toPx()
            val w = ((size.width - gap * (n - 1)) / n).coerceIn(minW, maxW)
            val step = if (n > 1) (size.width - w) / (n - 1) else 0f
            val radius = 3.75.dp.toPx()
            val dot = 5.6.dp.toPx()
            state.days.forEachIndexed { i, d ->
                val x = i * step
                if (d.heightPercent > 0f) {
                    val h = size.height * d.heightPercent / 100f
                    drawRoundRect(barColor, topLeft = Offset(x, size.height - h), size = Size(w, h), cornerRadius = CornerRadius(radius, radius))
                    if (h > radius) drawRect(barColor, topLeft = Offset(x, size.height - radius), size = Size(w, radius))
                } else {
                    drawCircle(dotColor, radius = dot / 2, center = Offset(x + w / 2, size.height - 1.875.dp.toPx() - dot / 2))
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(22.5.dp).padding(start = 3.75.dp, end = 3.75.dp, top = 2.8.dp)) {
            state.dailyAxis.forEachIndexed { i, label ->
                val muted = yearly && i == 1
                WebText(label, 11f, if (muted) palette.AxisDailyMuted else palette.AxisDaily, FontWeight.Medium, lineHeight = 16.5f)
            }
        }
    }
}

@Composable
private fun BreakdownCard(state: ReportsUiState, palette: ReportsPalette, onBreakdown: (ReportBreakdownView) -> Unit, onCategory: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().box(palette.Card, palette.CardBorder, 22.5.dp).padding(15.dp + 1.dp)) {
        Row(Modifier.fillMaxWidth().height(33.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            WebText(state.breakdownTitle, 15f, palette.BreakdownTitle, FontWeight.Black, lineHeight = 22.5f)
            Row(Modifier.box(palette.ViewBox, palette.ViewBoxBorder, 50.dp).padding(1.875.dp)) {
                ViewButton(Lucide.ChartPie, "نمودار تفکیکی", state.breakdownView == ReportBreakdownView.CHART, palette) { onBreakdown(ReportBreakdownView.CHART) }
                ViewButton(Lucide.ListIcon, "نمایش فهرستی", state.breakdownView == ReportBreakdownView.LIST, palette) { onBreakdown(ReportBreakdownView.LIST) }
            }
        }
        Spacer(Modifier.height(11.25.dp))
        if (state.rows.isEmpty()) {
            EmptyBox(state.emptyText, palette)
        } else {
            if (state.breakdownView == ReportBreakdownView.CHART && state.slices.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().offset(y = (-3.75).dp).padding(bottom = 1.875.dp), contentAlignment = Alignment.Center) {
                    Donut(state.slices, Modifier.size(150.dp))
                }
                Spacer(Modifier.height(11.25.dp - 3.75.dp))
            }
            Column {
                state.rows.forEachIndexed { i, row -> CategoryRow(row, i, state.rows.size, palette) { onCategory(row.name) } }
            }
        }
    }
}

@Composable
private fun ViewButton(icon: Lucide, label: String, active: Boolean, palette: ReportsPalette, onClick: () -> Unit) {
    Box(
        Modifier.size(27.3.dp).clip(CircleShape).background(if (active) palette.ViewActive else Color.Transparent).tap(onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, 16.dp, if (active) palette.ViewActiveIcon else palette.ViewIcon) }
}

@Composable
private fun EmptyBox(text: String, palette: ReportsPalette) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(palette.Empty)
            .drawBehind {
                val r = 15.dp.toPx()
                drawRoundRect(
                    palette.EmptyBorder, topLeft = Offset(0.5f, 0.5f), size = Size(size.width - 1f, size.height - 1f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                )
            }
            .padding(31.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = Vazirmatn, fontSize = 11.25.sp, lineHeight = 15.sp, color = palette.EmptyText, textAlign = TextAlign.Center,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
        )
    }
}

@Composable
private fun Donut(slices: List<ReportSliceUi>, modifier: Modifier) {
    Canvas(modifier) {
        val k = size.minDimension / 160f
        val r = 70f * k
        val center = Offset(80f * k, 80f * k)
        val topLeft = Offset(center.x - r, center.y - r)
        val arcSize = Size(2 * r, 2 * r)
        for (s in slices) {
            if (s.fullCircle) {
                drawCircle(s.color, radius = r, center = center)
                continue
            }
            // SVG با `-rotate-90`: زاویهٔ صفر بالای دایره است.
            drawArc(s.color, startAngle = s.start - 90f, sweepAngle = s.sweep, useCenter = true, topLeft = topLeft, size = arcSize)
            drawArc(
                Color(0xFF1C1917), startAngle = s.start - 90f, sweepAngle = s.sweep, useCenter = true, topLeft = topLeft, size = arcSize,
                style = Stroke(width = 1.5f * k),
            )
        }
    }
}

@Composable
private fun CategoryRow(row: ReportRowUi, index: Int, count: Int, palette: ReportsPalette, onClick: () -> Unit) {
    val divider = palette.RowDivider
    val drawDivider = if (palette.RowDividerOnTop) index > 0 else index < count - 1
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.25.dp))
            .background(palette.Row)
            .drawBehind {
                if (drawDivider) {
                    val t = 1.dp.toPx()
                    val y = if (palette.RowDividerOnTop) 0f else size.height - t
                    drawRect(divider, topLeft = Offset(0f, y), size = Size(size.width, t))
                }
            }
            .tap(onClick)
            // `divide-y`: خط ۱px جزو جعبهٔ ردیف است (ردیف ۴۶٫۵dp، نه ۴۵٫۵).
            .padding(
                start = 3.75.dp, end = 3.75.dp,
                top = 9.375.dp + if (drawDivider && palette.RowDividerOnTop) 1.dp else 0.dp,
                bottom = 7.5.dp + if (drawDivider && !palette.RowDividerOnTop) 1.dp else 0.dp,
            ),
    ) {
        Row(Modifier.fillMaxWidth().height(19.3.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(18.75.dp), contentAlignment = Alignment.Center) {
                    when {
                        row.emoji != null -> WebText(row.emoji, 15f, palette.RowName, FontWeight.Normal, lineHeight = 15f)
                        row.icon != null -> LucideIcon(row.icon, 16.dp, row.color, strokeWidth = 2.2f)
                    }
                }
                Text(
                    text = row.name,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).webLineBox(11f, 13.75f),
                    style = TextStyle(
                        fontFamily = Vazirmatn, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 13.75.sp, color = palette.RowName,
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                        textMotion = WebMetrics.Motion,
                    ),
                )
                if (row.percentText != null) {
                    Box(Modifier.box(palette.Badge, palette.BadgeBorder, 50.dp).padding(horizontal = 5.625.dp, vertical = 1.875.dp)) {
                        WebText(row.percentText, 9f, palette.BadgeText, FontWeight.Bold, lineHeight = 13.5f, letterSpacingPx = TRACKING_TIGHT * 9f)
                    }
                }
            }
            Spacer(Modifier.width(7.5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText(row.totalText, 11f, palette.RowAmount, FontWeight.Black, lineHeight = 16.5f, letterSpacingPx = TRACKING_TIGHT * 11f)
                LucideIcon(Lucide.ChevronLeft, 14.dp, palette.RowChevron)
            }
        }
        val width = row.widthPercent
        if (width != null) {
            Spacer(Modifier.height(5.625.dp))
            BoxWithConstraints(Modifier.fillMaxWidth().height(3.75.dp)) {
                val w = (maxWidth * (width / 100f).coerceIn(0f, 1f)).coerceAtLeast(8.dp)
                Box(Modifier.width(w).fillMaxHeight().box(row.color, null, 50.dp).align(Alignment.CenterStart))
            }
        }
    }
}

@Composable
private fun PeriodSheet(
    state: ReportsUiState,
    palette: ReportsPalette,
    onClose: () -> Unit,
    onPeriodType: (ReportPeriodType) -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).tap(onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.5.dp, topEnd = 22.5.dp))
                .background(palette.Sheet)
                .tap {}
                .padding(18.75.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(45.dp).height(5.6.dp).box(palette.SheetBorder, null, 50.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                WebText("چطور هزینه و درآمد رو نمایش بدیم؟", 15f, palette.SheetText, FontWeight.Black, lineHeight = 22.5f)
                Box(Modifier.size(30.dp).clip(CircleShape).background(palette.SheetOption).tap(onClose), contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.X, 16.dp, palette.SheetOptionText)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                listOf(
                    ReportPeriodType.YEARLY to "سالانه",
                    ReportPeriodType.MONTHLY to "ماهانه",
                    ReportPeriodType.WEEKLY to "هفتگی",
                    ReportPeriodType.DAILY to "روزانه",
                    ReportPeriodType.CUSTOM to "بازه زمانی دلخواه",
                ).forEach { (type, label) ->
                    val selected = state.periodType == type
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .box(if (selected) palette.SheetSelected else palette.SheetOption, if (selected) palette.SheetSelectedBorder else palette.SheetOptionBorder, 15.dp)
                            .tap { onPeriodType(type) }
                            .padding(15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (type == ReportPeriodType.CUSTOM) LucideIcon(Lucide.ChevronLeft, 16.dp, palette.SheetOptionText)
                            WebText(label, 13.125f, if (selected) palette.SheetSelectedText else palette.SheetOptionText, FontWeight.Bold, lineHeight = 18.75f)
                        }
                        if (selected) LucideIcon(Lucide.Check, 18.dp, palette.Amber)
                    }
                }
            }
        }
    }
}

/** `tracking-tight` تیلویند: −۰٫۰۲۵em. */
private const val TRACKING_TIGHT = -0.025f
