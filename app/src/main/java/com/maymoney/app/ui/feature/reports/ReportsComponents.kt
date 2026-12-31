package com.maymoney.app.ui.feature.reports

import com.maymoney.app.ui.feature.home.softCard
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.ReportTooltipAnchor
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/*
 * اجزای مشترک صفحهٔ سادهٔ «گزارش‌ها» (۵h-2) و «ریز سرفصل» (بند ۹-۲): دکمه‌های دوره، کارت نمودار «مقایسه/روزانه» با حباب ستون
 * (122/235)، جعبهٔ خالی و برگهٔ دوره. ابعاد از computed style WebView (Chromium ۳۹۳px).
 */

/** لمس بدون موج (مثل دکمه‌های WebView). */
@Composable
internal fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

internal fun Modifier.box(color: Color, border: Color?, radius: Dp, width: Dp = 1.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape).background(color).then(if (border != null) Modifier.border(width, border, shape) else Modifier)
}

/**
 * حلقهٔ `ring-*` تیلویند: نوار توپر به پهنای [width] بیرون از لبه (همان شعاع + پهنا). فقط نوار رسم می‌شود تا زیر
 * زمینهٔ نیمه‌شفاف (مثل `bg-rose-500/15`) رنگ حلقه دیده نشود.
 */
internal fun Modifier.ring(color: Color, width: Dp, radius: Dp): Modifier = this.drawBehind {
    val w = width.toPx()
    val r = radius.toPx() + w / 2
    drawRoundRect(
        color, topLeft = Offset(-w / 2, -w / 2), size = Size(size.width + w, size.height + w), cornerRadius = CornerRadius(r, r),
        style = Stroke(width = w),
    )
}

@Composable
internal fun PeriodRow(state: ReportsUiState, palette: ReportsPalette, onPrevious: () -> Unit, onNext: () -> Unit, onOpenSheet: () -> Unit) {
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
internal fun SquareButton(icon: Lucide, palette: ReportsPalette, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(37.5.dp).box(palette.NavButton, palette.NavButtonBorder, 15.dp).tap(onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, 20.dp, palette.NavIcon) }
}

internal fun roleColor(role: String, palette: ReportsPalette): Color = when (role) {
    "amber" -> palette.Amber
    "rose" -> palette.Rose
    "neutral" -> palette.DiffText
    else -> palette.Emerald
}


@Composable
internal fun ChartCard(
    state: ReportsUiState,
    palette: ReportsPalette,
    extras: ReportsExtrasPalette,
    onChartMode: (ReportChartMode) -> Unit,
    onDay: (String) -> Unit,
    /** B162: ستون/برچسب دورهٔ قبل و بعد نمودار «مقایسه» (`H`/`ke` در WebView: «مشاهده دوره قبل/بعد»). */
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().softCard(palette.isLight, RoundedCornerShape(22.5.dp), palette.Card).padding(15.dp + 1.dp)) {
        Box(Modifier.fillMaxWidth().height(195.dp).clip(RoundedCornerShape(0.dp))) {
            if (state.chartMode == ReportChartMode.COMPARE) CompareChart(state, palette, onPrevious, onNext) else DailyChart(state, palette, extras, onDay)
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
internal fun ToggleButton(label: String, icon: Lucide, active: Boolean, disabled: Boolean, palette: ReportsPalette, onClick: () -> Unit) {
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
internal fun CompareChart(state: ReportsUiState, palette: ReportsPalette, onPrevious: () -> Unit = {}, onNext: () -> Unit = {}) {
    val barArea = 161.25f
    val expense = state.side == ReportSide.EXPENSE
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(172.5.dp).padding(start = 7.5.dp, end = 7.5.dp, top = 7.5.dp, bottom = 3.75.dp),
            horizontalArrangement = Arrangement.spacedBy(11.25.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (!state.yearly) SideBar(state.previousHeight, barArea, palette, "مشاهده دوره قبل", onPrevious)
            Box(
                Modifier
                    .width(if (state.yearly) 120.dp else 92.dp)
                    .height((state.currentHeight / 100f * barArea).dp)
                    .ring(palette.CompareRing, 2.dp, 15.dp)
                    .box(if (expense) palette.CompareExpense else palette.CompareIncome, null, 15.dp),
            )
            if (!state.yearly) SideBar(state.nextHeight, barArea, palette, "مشاهده دوره بعد", onNext)
        }
        // ردیف برچسب‌ها در WebView بلوکی می‌شود (اثر CSS اپ) و فقط سطر اول در جعبهٔ overflow-hidden دیده می‌شود.
        // برچسب کناری `<button>` درون‌خطی است و در خط ۲۲٫۵px پایین‌تر می‌نشیند (۷٫۸)؛ برچسب میانی `<div>` بلوکی است و
        // درست زیر `padding-top` ردیف (۳٫۷۵) قرار می‌گیرد (مرجع `reports-custom-*`).
        Box(Modifier.fillMaxWidth().height(22.5.dp).padding(start = 7.5.dp, end = 7.5.dp)) {
            if (state.compareAxisIsCenter) {
                Box(Modifier.padding(top = 3.75.dp).width(if (state.yearly) 160.dp else 92.dp).align(Alignment.TopStart).padding(horizontal = 3.75.dp)) {
                    WebText(
                        state.compareAxisLabel, 11.25f, palette.AxisCenter, FontWeight.Black, lineHeight = 15f,
                        modifier = Modifier.align(Alignment.Center), overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                // برچسب کناری (دورهٔ قبل، `<button onClick={H}>`).
                WebText(state.compareAxisLabel, 11.25f, palette.AxisSide, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.padding(top = 7.8.dp).align(Alignment.TopStart).tap(onPrevious))
            }
        }
    }
}

@Composable
internal fun SideBar(height: Float?, barArea: Float, palette: ReportsPalette, label: String = "", onClick: () -> Unit = {}) {
    if (height == null) {
        Spacer(Modifier.width(76.dp))
        return
    }
    val shape = RoundedCornerShape(15.dp)
    // B162: مثل WebView کل ستون (`h-full` دکمه) لمس‌پذیر است و دورهٔ قبل/بعد را انتخاب می‌کند.
    Box(
        Modifier.width(76.dp).fillMaxHeight().tap(onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            Modifier
                .width(76.dp)
                .height((height / 100f * barArea).dp)
                .clip(shape)
                .background(palette.CompareSide)
                .border(1.dp, palette.CompareSideRing, shape),
        )
    }
}

/** تگ آزمون Canvas نمودار روزانه/ماهانه (لمس ستون با مختصات). */
internal const val DAILY_CHART_TAG = "reports-daily-chart"

/**
 * پهنا و گام ستون‌های نمودار روزانه (`flex-1` با حداقل/حداکثر پهنا و `justify-between` با فاصلهٔ ۳٫۷۵)، به px:
 * ستون i از x = i × گام شروع می‌شود (dir=ltr: روز اول در چپ).
 */
internal fun Density.dailyColumns(totalWidth: Float, count: Int, yearly: Boolean): Pair<Float, Float> {
    if (count <= 0) return 0f to 0f
    val gap = 3.75.dp.toPx()
    val minW = (if (yearly) 14 else 6).dp.toPx()
    val maxW = (if (yearly) 28 else 16).dp.toPx()
    val w = ((totalWidth - gap * (count - 1)) / count).coerceIn(minW, maxW)
    val step = if (count > 1) (totalWidth - w) / (count - 1) else 0f
    return w to step
}

/** ستون زیر نقطهٔ لمس [x] (نزدیک‌ترین ستون). */
internal fun Density.dailyColumnAt(x: Float, totalWidth: Float, count: Int, yearly: Boolean): Int {
    val (w, step) = dailyColumns(totalWidth, count, yearly)
    if (count <= 1 || step <= 0f) return 0
    return kotlin.math.round((x - w / 2) / step).toInt().coerceIn(0, count - 1)
}

@Composable
internal fun DailyChart(state: ReportsUiState, palette: ReportsPalette, extras: ReportsExtrasPalette, onDay: (String) -> Unit) {
    val expense = state.side == ReportSide.EXPENSE
    val barColor = if (expense) palette.DayExpense else palette.DayIncome
    val selectedColor = if (expense) extras.SelectedExpense else extras.SelectedIncome
    val ringColor = if (expense) extras.RingExpense else extras.RingIncome
    val dotColor = palette.DayDot
    val yearly = state.yearly
    val days = state.days
    val tip = state.tooltip
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(172.5.dp).padding(start = 3.75.dp, end = 3.75.dp, top = 7.5.dp, bottom = 3.75.dp)) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .testTag(DAILY_CHART_TAG)
                    .pointerInput(days, yearly, onDay) {
                        detectTapGestures { pos ->
                            if (days.isNotEmpty()) onDay(days[dailyColumnAt(pos.x, size.width.toFloat(), days.size, yearly)].key)
                        }
                    },
            ) {
                val n = days.size
                if (n == 0) return@Canvas
                val (w, step) = dailyColumns(size.width, n, yearly)
                val radius = 3.75.dp.toPx()
                val dot = 5.6.dp.toPx()
                val ring = 2.dp.toPx()
                days.forEachIndexed { i, d ->
                    val x = i * step
                    val selected = tip != null && tip.index == i
                    val color = if (selected) selectedColor else barColor
                    if (d.heightPercent > 0f) {
                        val h = size.height * d.heightPercent / 100f
                        if (selected) {
                            // `ring-2`: نوار ۲px بیرون از ستون (گوشه‌های بالا گرد، پایین صاف).
                            val path = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = x - ring, top = size.height - h - ring, right = x + w + ring, bottom = size.height + ring,
                                        topLeftCornerRadius = CornerRadius(radius + ring), topRightCornerRadius = CornerRadius(radius + ring),
                                        bottomLeftCornerRadius = CornerRadius.Zero, bottomRightCornerRadius = CornerRadius.Zero,
                                    ),
                                )
                            }
                            drawPath(path, ringColor)
                        }
                        drawRoundRect(color, topLeft = Offset(x, size.height - h), size = Size(w, h), cornerRadius = CornerRadius(radius, radius))
                        if (h > radius) drawRect(color, topLeft = Offset(x, size.height - radius), size = Size(w, radius))
                    } else {
                        val center = Offset(x + w / 2, size.height - 1.875.dp.toPx() - dot / 2)
                        if (selected) {
                            drawCircle(ringColor, radius = dot / 2 + ring, center = center)
                            drawCircle(selectedColor, radius = dot / 2, center = center)
                        } else {
                            drawCircle(dotColor, radius = dot / 2, center = center)
                        }
                    }
                }
                if (tip != null && tip.index in 0 until n) {
                    // خط نقطه‌چین `border-r border-dotted`: از سر ستون (یا ۴٪ برای نقطه) تا زیر حباب؛ جای افقی مثل مرجع (لبهٔ ستون در
                    // دو ثلث کناری، وسط ستون در ثلث میانی).
                    val left = tip.index * step
                    val lineX = when (tip.anchor) {
                        ReportTooltipAnchor.LEFT -> left
                        ReportTooltipAnchor.RIGHT -> left + w - 1.dp.toPx()
                        ReportTooltipAnchor.CENTER -> left + w / 2
                    }
                    val bottom = size.height * (1f - tip.lineBottomPercent / 100f)
                    val top = size.height * (1f - (tip.lineBottomPercent + tip.lineHeightPercent) / 100f)
                    val dash = 1.dp.toPx()
                    drawLine(
                        extras.BubbleLine, start = Offset(lineX, top), end = Offset(lineX, bottom), strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                    )
                }
            }
            if (tip != null) TooltipBubble(tip, days.size, yearly, expense, extras)
        }
        Row(Modifier.fillMaxWidth().height(22.5.dp).padding(start = 3.75.dp, end = 3.75.dp, top = 2.8.dp)) {
            state.dailyAxis.forEachIndexed { i, label ->
                val muted = yearly && i == 1
                WebText(label, 11f, if (muted) palette.AxisDailyMuted else palette.AxisDaily, FontWeight.Medium, lineHeight = 16.5f)
            }
        }
    }
}

/**
 * حباب ستون: `px-2 py-0.5 rounded-lg` با حاشیهٔ ۱px، برچسب ۹/۵۰۰ (`leading-none`) و مبلغ ۱۰/۹۰۰ (`font-mono`)، ارتفاع ۳۷٫۳ مثل
 * مرجع؛ پایین آن ۷۳٪ ارتفاع ناحیهٔ ستون‌ها. ثلث اول از لبهٔ چپ ستون، ثلث آخر تا لبهٔ راست ستون و میانه وسط‌چین (122/235).
 */
@Composable
private fun TooltipBubble(tip: ReportTooltipUi, count: Int, yearly: Boolean, expense: Boolean, extras: ReportsExtrasPalette) {
    Layout(
        content = {
            val shape = RoundedCornerShape(7.5.dp)
            Column(
                Modifier
                    .clip(shape)
                    .background(extras.BubbleBg)
                    .border(1.dp, if (expense) extras.BubbleBorderExpense else extras.BubbleBorderIncome, shape)
                    .height(37.3.dp)
                    .padding(start = 8.5.dp, end = 8.5.dp, top = 2.9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WebText(tip.label, 9f, extras.BubbleLabel, FontWeight.Medium, lineHeight = 9f)
                Spacer(Modifier.height(6.dp))
                WebText(tip.amountText, 10f, if (expense) extras.BubbleExpense else extras.BubbleIncome, FontWeight.Black, lineHeight = 12.5f, mono = true)
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val bubble = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(constraints.maxWidth, constraints.maxHeight) {
            val (w, step) = dailyColumns(constraints.maxWidth.toFloat(), count, yearly)
            val left = tip.index * step
            val x = when (tip.anchor) {
                ReportTooltipAnchor.LEFT -> left
                ReportTooltipAnchor.RIGHT -> left + w - bubble.width
                ReportTooltipAnchor.CENTER -> left + w / 2 - bubble.width / 2f
            }
            val bottom = constraints.maxHeight * (1f - tip.bubbleBottomPercent / 100f)
            // `place` (نه placeRelative): نمودار dir=ltr است و مختصات از چپ.
            bubble.place(kotlin.math.round(x).toInt(), kotlin.math.round(bottom - bubble.height).toInt())
        }
    }
}

@Composable
internal fun EmptyBox(text: String, palette: ReportsPalette) {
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
internal fun PeriodSheet(
    state: ReportsUiState,
    title: String,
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
            Box(Modifier.align(Alignment.CenterHorizontally).width(45.dp).height(5.6.dp).box(if (palette.isLight) Color(0xFFC8D5DE) else Color(0xFF46515F), null, 50.dp))  // UI-M5: دستگیره رنگ پررنگ قبلی را نگه می‌دارد (خط برگه نرم شد).
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                WebText(title, 15f, palette.SheetText, FontWeight.Black, lineHeight = 22.5f)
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
internal const val TRACKING_TIGHT = -0.025f
