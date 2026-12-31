package com.maymoney.app.ui.feature.reports

import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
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
 * صفحهٔ فقط-خواندنی «گزارش هزینه و درآمد» (`V9`، بند 9-4) در ۳۹۳dp با ابعاد computed style WebView
 * (`docs/references/item9/reports-pnl{,-full,-categories,-resources}-{dark,light}`): `main` ۱۵/۱۰۵ با قاب `pb-24`، سربرگ «گزارش هزینه
 * و درآمد» با «ماه جاری» (نشان «ماهانه» و زیرعنوان مثل مرجع پنهان‌اند)، سه زبانه، کارت ماه، و یکی از:
 * - «آمار و روند»: سه کارت (عدد با کوچک‌شدن لایهٔ 186 تا جا شود)، «نمودار مقایسه درآمد و هزینه ۳ ماهه» (حباب با لمس ستون)، و
 *   «تراکنش‌ها به تفکیک روز» (سربرگ روز باز/بسته، ردیف‌ها با متن لایه‌های 166/190)؛
 * - «دسته‌بندی‌ها»: هزینه/درآمد، راهنما یا نوار تفکیک تفصیلی، دونات «سهم …» با راهنمای ۵ ردیف، و فهرست کامل با نوار سهم؛
 * - «منابع مالی»: بانک/صندوق، خلاصهٔ لایهٔ 164 (یک کارت تمام‌عرض و دو نیمه) و کارت هر حساب با لوگوی رسمی بانک.
 * و برگهٔ «انتخاب ماه و سال گزارش». تاریخ سربرگ روزها با اندازهٔ کامل رسم می‌شود (لایهٔ 240 آن را در WebView بی‌دلیل کوچک
 * می‌کند؛ ارتفاع سربرگ همان ۳۳٫۴ مرجع است). مبلغ غیرعددی: ⚠ کهربایی پیش از مبلغ (تصمیم ۷). لمس ردیف سند فقط [onDocument].
 */
@Composable
fun ExpenseIncomeScreen(
    state: ExpenseIncomeUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onTab: (String) -> Unit = {},
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onCurrentMonth: () -> Unit = {},
    onOpenMonthSheet: () -> Unit = {},
    onCloseMonthSheet: () -> Unit = {},
    onSheetYear: (Int) -> Unit = {},
    onSelectMonth: (Int) -> Unit = {},
    onBar: (Int, Boolean) -> Unit = { _, _ -> },
    onDismissBubble: () -> Unit = {},
    onDay: (String) -> Unit = {},
    onDocument: (Int) -> Unit = {},
    onSide: (Boolean) -> Unit = {},
    onDrill: (String) -> Unit = {},
    onBackToAll: () -> Unit = {},
    onSources: (Boolean) -> Unit = {},
    onAction: (HomeAction) -> Unit = {},
    onHome: () -> Unit = {},
) {
    val density = LocalDensity.current
    val p = ExpenseIncomePalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalHomePalette provides HomePalette.forTheme(state.themeRaw),
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
    ) {
        Box(modifier = modifier.fillMaxSize().background(p.Page)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp + 90.dp),
            ) {
                if (state.loaded) {
                    EiStack(15.dp) {
                        Header(p, onBack, onCurrentMonth)
                        Tabs(state, p, onTab)
                        MonthCard(state, p, onPreviousMonth, onNextMonth, onOpenMonthSheet)
                        when (state.tab) {
                            "categories" -> CategoriesTab(state, p, onSide, onDrill, onBackToAll)
                            "sources" -> SourcesTab(state, p, onSources)
                            else -> StatsTab(state, p, onBar, onDismissBubble, onDay, onDocument)
                        }
                    }
                } else {
                    // N25 (B206): اسکلت تا رسیدن دادهٔ اول (به‌جای صفحهٔ خالی).
                    com.maymoney.app.ui.feature.home.ScreenSkeleton()
                }
            }
            HomeBottomNav(modifier = Modifier.align(Alignment.BottomCenter), onAction = onAction, activeIndex = 2, onHome = onHome)
            val sheet = state.monthSheet
            if (sheet != null) MonthSheet(sheet, p, onCloseMonthSheet, onSheetYear, onSelectMonth)
        }
    }
}

// ── کمکی‌ها ──

/**
 * ستون با فاصلهٔ [gap] و جای کسری هر فرزند (مثل چیدمان WebView؛ گرد کردن فقط هنگام گذاشتن، 9-3). [top]/[bottom] فاصلهٔ کسری
 * بالا و پایین (padding کارت با حاشیه) و [heights] ارتفاع CSS هر فرزند (null = ارتفاع اندازه‌گیری‌شده) تا گرد کردن px هر جزء
 * (مثلاً padding ۲۵٫۵px یا سطر ۴۹٫۵px) روی هم جمع نشود.
 */
@Composable
internal fun EiStack(
    gap: Dp,
    modifier: Modifier = Modifier,
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
    heights: List<Dp?> = emptyList(),
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        // مثل Column: کمینهٔ پهنا به فرزند داده نمی‌شود (ستون `w-max` ردیف‌های ورودی/خروجی پهنای خودش را دارد).
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val g = gap.toPx()
        var y = top.toPx()
        val tops = placeables.mapIndexed { i, pl ->
            val t = y.roundToInt()
            y += (heights.getOrNull(i)?.toPx() ?: pl.height.toFloat()) + g
            t
        }
        val height = (if (placeables.isEmpty()) y else y - g) + bottom.toPx()
        layout(constraints.maxWidth, height.roundToInt().coerceAtLeast(constraints.minHeight)) {
            placeables.forEachIndexed { i, pl -> pl.placeRelative(0, tops[i]) }
        }
    }
}

private fun Modifier.edge(color: Color, top: Boolean, width: Dp = 1.dp): Modifier = this.drawBehind {
    val w = width.toPx()
    drawRect(color, topLeft = Offset(0f, if (top) 0f else size.height - w), size = Size(size.width, w))
}

/** متن یک‌سطری با [webLineBox]، خط‌خوردگی و برش با «…». */
@Composable
private fun Txt(
    text: String,
    sizePx: Float,
    color: Color,
    weight: FontWeight,
    lineHeight: Float,
    modifier: Modifier = Modifier,
    struck: Boolean = false,
) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, sizePx, color)
    Text(
        amountText,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.webLineBox(sizePx, lineHeight),
        style = TextStyle(
            fontFamily = Vazirmatn, fontWeight = weight, fontSize = sizePx.sp, lineHeight = lineHeight.sp, color = amountColor,
            textDecoration = if (struck) TextDecoration.LineThrough else null, textDirection = TextDirection.Rtl,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = WebMetrics.Motion, fontFeatureSettings = PROPORTIONAL_DIGITS,
        ),
    )
}

/** متن چندسطری (شکستن طبیعی) با همان جعبهٔ سطر CSS. */
@Composable
private fun Para(
    text: androidx.compose.ui.text.AnnotatedString,
    sizePx: Float,
    color: Color,
    weight: FontWeight,
    lineHeight: Float,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
) {
    Text(
        text,
        modifier = modifier.webLineBox(sizePx, lineHeight),
        style = TextStyle(
            fontFamily = Vazirmatn, fontWeight = weight, fontSize = sizePx.sp, lineHeight = lineHeight.sp, color = color,
            textAlign = align, textDirection = TextDirection.Rtl,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = WebMetrics.Motion, fontFeatureSettings = PROPORTIONAL_DIGITS,
        ),
    )
}

private fun plain(text: String) = buildAnnotatedString { append(text) }

private fun tone(p: ExpenseIncomePalette, name: String): Color = when (name) {
    "rose" -> p.RoseText
    "sky" -> p.SkyText
    "plain" -> p.Plain
    else -> p.EmeraldText
}

private fun toneIcon(p: ExpenseIncomePalette, name: String): Color = when (name) {
    "rose" -> p.Rose
    "sky" -> p.Sky
    else -> p.Emerald
}

@Composable
private fun InvalidBadge(p: ExpenseIncomePalette, size: Float = 11.25f, line: Float = 15f) {
    WebText("⚠", size, p.Amber, FontWeight.Black, lineHeight = line, modifier = Modifier.semantics { contentDescription = INVALID_AMOUNT_LABEL })
}

// ── سربرگ، زبانه‌ها، ماه ──

@Composable
private fun Header(p: ExpenseIncomePalette, onBack: () -> Unit, onCurrent: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(37.9.dp).edge(p.Line, top = false)) {
        Row(Modifier.align(Alignment.TopStart).height(31.3.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(31.3.dp).box(p.ButtonBg, p.Line, 11.25.dp).tap(onBack).semantics { contentDescription = "بازگشت به منوی گزارش‌ها" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ChevronRight, 18.dp, p.ButtonText) }
            WebText("گزارش هزینه و درآمد", 13.125f, p.Title, p.w(FontWeight.Black), lineHeight = 18.75f)
        }
        Box(
            Modifier.align(Alignment.TopEnd).offset(y = 3.4.dp).height(24.5.dp).box(p.ButtonBg, p.Line, 11.25.dp).tap(onCurrent)
                .padding(horizontal = 9.375.dp + 1.dp),
            contentAlignment = Alignment.Center,
        ) { WebText("ماه جاری", 11.25f, p.ButtonText, FontWeight.Bold, lineHeight = 15f) }
    }
}

@Composable
private fun Tabs(state: ExpenseIncomeUiState, p: ExpenseIncomePalette, onTab: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(41.5.dp).softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Box850).padding(3.75.dp + 1.dp),
        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
    ) {
        listOf(
            Triple("stats", "آمار و روند", Lucide.ChartColumn to p.Emerald),
            Triple("categories", "دسته‌بندی‌ها", Lucide.ChartPie to p.Purple),
            Triple("sources", "منابع مالی", Lucide.Landmark to p.Cyan),
        ).forEach { (id, label, icon) ->
            val on = state.tab == id
            Row(
                Modifier.weight(1f).fillMaxHeight().then(if (on) Modifier.box(p.Active, p.Line, 7.5.dp) else Modifier).tap { onTab(id) },
                horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(icon.first, 15.dp, if (on) icon.second else p.TabIcon)
                WebText(label, 11.25f, if (on) p.Title else p.TabText, p.w(FontWeight.Black), lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun NavButton(icon: Lucide, label: String, p: ExpenseIncomePalette, onClick: () -> Unit) {
    Box(
        Modifier.size(29.3.dp).box(p.NavBg, p.Line, 7.5.dp).tap(onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, 16.dp, p.ButtonText) }
}

@Composable
private fun MonthCard(state: ExpenseIncomeUiState, p: ExpenseIncomePalette, onPrevious: () -> Unit, onNext: () -> Unit, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(67.8.dp).softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Box850).padding(horizontal = 9.375.dp + 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavButton(Lucide.ChevronRight, "ماه بعدی", p, onNext)
        Row(
            Modifier.height(47.dp).box(p.NavBg, p.Line, 7.5.dp).tap(onOpen).padding(horizontal = 11.25.dp + 1.dp)
                .semantics { contentDescription = "انتخاب ماه و سال گزارش" },
            horizontalArrangement = Arrangement.spacedBy(7.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Calendar, 15.dp, p.Emerald)
            Box(Modifier.height(37.5.dp)) {
                WebText(state.monthText, 11.25f, p.Title, FontWeight.Black, lineHeight = 15f, modifier = Modifier.align(Alignment.TopCenter))
                WebText(state.daysText, 9f, p.Muted, FontWeight.Normal, lineHeight = 13.5f, modifier = Modifier.align(Alignment.TopCenter).padding(top = 21.dp))
            }
        }
        NavButton(Lucide.ChevronLeft, "ماه قبلی", p, onPrevious)
    }
}

// ── آمار و روند ──

@Composable
private fun StatsTab(
    state: ExpenseIncomeUiState,
    p: ExpenseIncomePalette,
    onBar: (Int, Boolean) -> Unit,
    onDismissBubble: () -> Unit,
    onDay: (String) -> Unit,
    onDocument: (Int) -> Unit,
) {
    EiStack(11.25.dp) {
        KpiRow(state, p)
        ChartCard(state, p, onBar, onDismissBubble)
        DaysCard(state, p, onDay, onDocument)
    }
}

/** ارتفاع ردیف سند روز: p-2 با مرز (۸٫۵ × ۲) + سطر ۱۵ + سطر ۱۳٫۳۳ (۴۵٫۳۳). */
private const val ROW_HEIGHT = 45.3333f

private val KPI_ICONS = mapOf("تراز خالص" to Lucide.Wallet, "هزینه‌ها" to Lucide.ArrowUpRight, "درآمدها" to Lucide.ArrowDownLeft,
    "مانده دوره" to Lucide.Wallet, "برداشتی" to Lucide.ArrowUpRight, "واریزی" to Lucide.ArrowDownLeft)

/**
 * عدد کارت با اندازهٔ لایهٔ 186: از ۱۳٫۱۲۵px هر بار ۰٫۵px کوچک تا پهنای متن در [available] جا شود (کمینه ۷px)؛ ارتفاع سطر
 * به همان نسبت (`text-sm`: ۱۸٫۷۵/۱۳٫۱۲۵).
 */
@Composable
private fun fitSize(text: String, available: Dp): Float {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val max = with(density) { available.toPx() }
    return remember(text, max) {
        var s = 13.125f
        fun width(v: Float) = measurer.measure(
            text,
            TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Black, fontSize = v.sp, fontFeatureSettings = PROPORTIONAL_DIGITS, textDirection = TextDirection.Rtl),
            softWrap = false,
        ).size.width
        while (s > 7f && width(s) > max + 0.5f) s = maxOf(7f, s - 0.5f)
        s
    }
}

@Composable
private fun FitValue(text: String, size: Float, color: Color, invalid: Boolean, p: ExpenseIncomePalette) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
        if (invalid) InvalidBadge(p, size, size * 18.75f / 13.125f)
        WebText(text, size, color, FontWeight.Black, lineHeight = size * 18.75f / 13.125f)
    }
}

@Composable
private fun KpiRow(state: ExpenseIncomeUiState, p: ExpenseIncomePalette) {
    val screen = LocalConfiguration.current.screenWidthDp.dp
    val card = (screen - 30.dp - 15.dp) / 3
    val sizes = state.kpis.map { fitSize(it.value, card - 24.5.dp) }
    // ارتفاع ردیف CSS: padding ۱۲٫۲۵×۲ + برچسب ۱۶٫۵ + my-1.5 + سطر عدد (۱۸٫۷۵ × اندازه/۱۳٫۱۲۵) + زیرنویس ۱۳٫۵ (کارت بلندتر).
    val line = { s: Float -> s * 18.75f / 13.125f }
    val rowHeight = 24.5f + 16.5f + 11.25f + 13.5f + (sizes.maxOrNull()?.let(line) ?: 18.75f)
    Row(Modifier.fillMaxWidth().height(rowHeight.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
        state.kpis.forEachIndexed { i, k ->
            EiStack(
                0.dp,
                Modifier.weight(1f).fillMaxHeight().softCard(p.isLight, RoundedCornerShape(15.dp), p.Box800).padding(horizontal = 11.25.dp + 1.dp),
                top = 12.25.dp, bottom = 12.25.dp, heights = listOf(16.5.dp, (11.25f + line(sizes[i])).dp, 13.5.dp),
            ) {
                Row(Modifier.height(16.5.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(KPI_ICONS[k.label] ?: Lucide.Wallet, 15.dp, toneIcon(p, k.tone))
                    WebText(k.label, 11f, tone(p, k.tone), FontWeight.Bold, lineHeight = 16.5f)
                }
                Box(Modifier.padding(vertical = 5.625.dp)) { FitValue(k.value, sizes[i], tone(p, k.valueTone), k.invalidAmount && k.label == "هزینه‌ها", p) }
                WebText(k.caption, 9f, p.Muted, p.w(FontWeight.Normal), lineHeight = 13.5f)
            }
        }
    }
}

@Composable
private fun ChartCard(state: ExpenseIncomeUiState, p: ExpenseIncomePalette, onBar: (Int, Boolean) -> Unit, onDismiss: () -> Unit) {
    // سربرگ ۱۶٫۵ + pb-2 با مرز (۲۵)، space-y-3 + pt-1 (۱۵)، نمودار ۱۹۵؛ padding ۱۴٫۱۲۵ (چیدمان کسری).
    EiStack(
        0.dp,
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.Box800).padding(horizontal = 13.125.dp + 1.dp),
        top = 14.125.dp, bottom = 14.125.dp, heights = listOf(25.dp, 15.dp, 195.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().edge(p.CardLine, top = false).padding(bottom = 7.5.dp + 1.dp).height(16.5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.ChartColumn, 15.dp, p.Emerald)
                WebText("نمودار مقایسه درآمد و هزینه ۳ ماهه", 11.25f, p.HeadSpan, p.w(FontWeight.Bold), lineHeight = 15f)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(11.25.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(Triple("درآمد", p.LegendIncome, p.EmeraldText), Triple("هزینه", p.LegendExpense, p.RoseText)).forEach { (label, square, text) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.375.dp).clip(RoundedCornerShape(3.75.dp)).background(square))
                        WebText(label, 11f, text, p.w(FontWeight.Bold), lineHeight = 16.5f)
                    }
                }
            }
        }
        Spacer(Modifier.height(15.dp))
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(195.dp).clip(RoundedCornerShape(11.25.dp)).background(p.ChartBox).edge(p.ChartBottom, top = false)
                .tap(onDismiss).testTag("expense-income-chart"),
        ) {
            val inner = maxWidth - 15.dp
            val side = minOf(105.dp, inner / 3)
            val center = minOf(130.dp, inner - side * 2)
            // خط‌های راهنما (`absolute inset-x-2 top-3 bottom-14`).
            Column(
                Modifier.fillMaxSize().padding(start = 7.5.dp, end = 7.5.dp, top = 11.25.dp, bottom = 52.5.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                repeat(3) {
                    Canvas(Modifier.fillMaxWidth().height(1.dp)) {
                        drawLine(p.GridLine, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), size.height,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
                    }
                }
            }
            Row(
                Modifier.fillMaxSize().padding(start = 7.5.dp, end = 7.5.dp, bottom = 11.25.dp + 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                state.columns.forEachIndexed { i, col ->
                    if (col.center) CenterColumn(col, center, p) { income -> onBar(i, income) } else SideColumn(col, side, p) { income -> onBar(i, income) }
                }
            }
            val bubble = state.bubble
            if (bubble != null) Bubble(bubble, p, Modifier.align(if (bubble.income) Alignment.TopStart else Alignment.TopEnd))
        }
    }
}

@Composable
private fun Bar(heightPercent: Int, width: Dp, radius: Dp, color: Color, ring: Color?, label: String, onClick: () -> Unit) {
    Box(
        Modifier.width(width).height(90.dp * heightPercent / 100f)
            .then(if (ring != null) Modifier.ring(ring, 2.dp, radius) else Modifier)
            .clip(RoundedCornerShape(topStart = radius, topEnd = radius)).background(color)
            .tap(onClick).semantics { contentDescription = label },
    )
}

@Composable
private fun SideColumn(col: ExpenseIncomeColumnUi, width: Dp, p: ExpenseIncomePalette, onBar: (Boolean) -> Unit) {
    Column(Modifier.width(width).alpha(if (col.selectedIncome || col.selectedExpense) 1f else 0.7f).padding(3.75.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.spacedBy(1.875.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
            Bar(col.incomeHeight, 15.dp, 3.75.dp, if (col.selectedIncome) p.CenterIncome else p.SideIncome, if (col.selectedIncome) p.EmeraldSoft else null, "درآمد ${col.label}") { onBar(true) }
            Bar(col.expenseHeight, 15.dp, 3.75.dp, if (col.selectedExpense) p.CenterExpense else p.SideExpense, if (col.selectedExpense) p.RoseSoft else null, "هزینه ${col.label}") { onBar(false) }
        }
        Spacer(Modifier.height(7.5.dp))
        Txt(col.label, 10f, p.SideLabel, FontWeight.Bold, 15f)
        Txt(col.caption ?: "", 8f, p.Muted500, p.w(FontWeight.Normal), 12f)
    }
}

@Composable
private fun CenterColumn(col: ExpenseIncomeColumnUi, width: Dp, p: ExpenseIncomePalette, onBar: (Boolean) -> Unit) {
    Column(Modifier.width(width).box(p.CenterBox, p.Line, 11.25.dp).padding(3.75.dp + 1.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.spacedBy(1.875.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
            Bar(col.incomeHeight, 22.5.dp, 5.625.dp, p.CenterIncome, if (col.selectedIncome) p.EmeraldSoft else null, "درآمد ${col.label}") { onBar(true) }
            Bar(col.expenseHeight, 22.5.dp, 5.625.dp, p.CenterExpense, if (col.selectedExpense) p.RoseSoft else null, "هزینه ${col.label}") { onBar(false) }
        }
        Spacer(Modifier.height(7.5.dp))
        Txt(col.label, 11f, p.EmeraldText, FontWeight.Black, 16.5f)
    }
}

/** حباب ستون (بی‌مرجع، از کلاس‌های `V9`): `top-2`، راست برای درآمد و چپ برای هزینه. */
@Composable
private fun Bubble(b: ExpenseIncomeBubbleUi, p: ExpenseIncomePalette, modifier: Modifier) {
    Column(
        modifier.padding(start = 7.5.dp, end = 7.5.dp, top = 7.5.dp).widthIn(min = 130.dp)
            .box(p.BubbleBg, if (b.income) p.BubbleIncomeBorder else p.BubbleExpenseBorder, 7.5.dp).tap {}.padding(7.5.dp + 1.dp)
            .testTag("expense-income-bubble"),
        verticalArrangement = Arrangement.spacedBy(1.875.dp),
    ) {
        Row(Modifier.edge(p.Line, top = false).padding(bottom = 3.75.dp + 1.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            WebText(b.title, 10f, p.Head, FontWeight.Bold, lineHeight = 15f)
            Box(Modifier.box(if (b.income) p.BubbleIncomeBadge else p.BubbleExpenseBadge, if (b.income) p.BubbleIncomeBorder else p.BubbleExpenseBorder, 3.75.dp).padding(horizontal = 5.625.dp + 1.dp, vertical = 1.75.dp)) {
                WebText(if (b.income) "درآمد" else "هزینه", 8f, if (b.income) p.EmeraldSoft else p.RoseSoft, FontWeight.Bold, lineHeight = 12f)
            }
        }
        BubbleLine("درآمد:", b.incomeText, p.EmeraldText, b.income, if (b.income) p.BubbleIncomeHot else null, p)
        BubbleLine("هزینه:", b.expenseText, p.RoseText, !b.income, if (!b.income) p.BubbleExpenseHot else null, p)
        Row(Modifier.edge(p.Line, top = true).padding(top = 1.875.dp + 1.dp), horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
            WebText("تراز:", 9f, p.Muted, FontWeight.Normal, lineHeight = 13.5f)
            WebText(b.netText, 10f, if (b.netPositive) p.EmeraldText else p.RoseText, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun BubbleLine(label: String, value: String, color: Color, hot: Boolean, hotBg: Color?, p: ExpenseIncomePalette) {
    Row(
        Modifier.then(if (hotBg != null) Modifier.box(hotBg, null, 3.75.dp).padding(horizontal = 3.75.dp, vertical = 1.875.dp) else Modifier.alpha(0.75f)),
        horizontalArrangement = Arrangement.spacedBy(9.375.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WebText(label, 9f, p.Muted, FontWeight.Normal, lineHeight = 13.5f)
        WebText(value, if (hot) 10.5f else 10f, color, FontWeight.Bold, lineHeight = 15f)
    }
}

@Composable
private fun EmptyMessage(text: String, icon: Lucide, iconSize: Dp, vertical: Dp, gap: Dp, p: ExpenseIncomePalette) {
    Column(Modifier.fillMaxWidth().padding(vertical = vertical), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap)) {
        LucideIcon(icon, iconSize, p.EmptyIcon)
        WebText(text, 11.25f, p.Muted, p.w(FontWeight.Normal), lineHeight = 15f)
    }
}

@Composable
private fun DaysCard(state: ExpenseIncomeUiState, p: ExpenseIncomePalette, onDay: (String) -> Unit, onDocument: (Int) -> Unit) {
    EiStack(
        9.375.dp,
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Box850).padding(horizontal = 11.25.dp + 1.dp),
        top = 12.25.dp, bottom = 12.25.dp, heights = listOf(23.5.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().edge(p.Line, top = false).padding(bottom = 7.5.dp + 1.dp).height(15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.CalendarDays, 15.dp, p.Muted)
                WebText("تراکنش‌ها به تفکیک روز", 11.25f, p.HeadSpan, p.w(FontWeight.Bold), lineHeight = 15f)
            }
            WebText(state.dayCountText, 10f, p.Muted, FontWeight.Normal, lineHeight = 15f)
        }
        val empty = state.daysEmptyText
        if (empty != null) {
            EmptyMessage(empty, Lucide.Calendar, 24.dp, 22.5.dp, 5.625.dp, p)
        } else {
            EiStack(7.5.dp) { state.days.forEach { d -> DayBlock(d, p, onDay, onDocument) } }
        }
    }
}

@Composable
private fun DayBlock(d: ExpenseIncomeDayUi, p: ExpenseIncomePalette, onDay: (String) -> Unit, onDocument: (Int) -> Unit) {
    val open = d.expanded && d.rows.isNotEmpty()
    // مرز ۱ + سربرگ ۳۳٫۴۲ + (مرز ۱ + p-1.5 × ۲ + ردیف‌ها ۴۵٫۳۳ با space-y-1) + مرز ۱ (چیدمان کسری).
    val body = 1f + 11.25f + d.rows.size * ROW_HEIGHT + (d.rows.size - 1).coerceAtLeast(0) * 3.75f
    EiStack(
        0.dp,
        Modifier.fillMaxWidth().box(p.Box900, p.Line, 7.5.dp).padding(horizontal = 1.dp),
        top = 1.dp, bottom = 1.dp, heights = if (open) listOf(33.42.dp, body.dp) else listOf(33.42.dp),
    ) {
        Row(
            // ارتفاع سربرگ مرجع (۹٫۳۷۵ × ۲ + سطر ۱۴٫۶۷ «جمع روز»)؛ تاریخ ۱۵px کامل در آن وسط‌چین است.
            Modifier.fillMaxWidth().height(33.42.dp).background(p.ButtonBg).tap { onDay(d.date) }.padding(horizontal = 9.375.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.625.dp).clip(CircleShape).background(p.DayDot))
                WebText(d.dateText, 11.25f, p.DayDate, FontWeight.Bold, lineHeight = 15f)
                WebText(d.countText, 10f, p.Muted, FontWeight.Normal, lineHeight = 13.3333f)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // «جمع روز:» در مرجع ۰٫۸۵px بالاتر از مبلغ می‌نشیند (سطر ۱۵ در برابر ۱۴٫۶۷، هم‌ترازی خط پایه).
                WebText("جمع روز:", 10f, p.Muted, FontWeight.Normal, lineHeight = 15f, modifier = Modifier.offset(y = (-0.6).dp))
                WebText(d.sumText, 11f, tone(p, d.sumTone), FontWeight.Bold, lineHeight = 14.6667f)
            }
        }
        if (open) {
            Box(Modifier.fillMaxWidth().edge(p.Line, top = true).padding(start = 5.625.dp, end = 5.625.dp, top = 5.625.dp + 1.dp, bottom = 5.625.dp)) {
                EiStack(3.75.dp) { d.rows.forEach { r -> DayRow(r, p) { onDocument(r.position) } } }
            }
        }
    }
}

@Composable
private fun DayRow(r: ExpenseIncomeRowUi, p: ExpenseIncomePalette, onClick: () -> Unit) {
    val (bg, border) = when (r.kind) {
        "reversal" -> p.ReversalBg to p.ReversalBorder
        "reversed" -> p.ReversedBg to p.ReversedBorder
        else -> p.RowBg to p.Box800Border
    }
    val titleColor = when (r.kind) {
        "reversal" -> p.ReversalTitle
        "reversed" -> p.Struck
        else -> p.RowTitle
    }
    val amountColor = when (r.tone) {
        "amber" -> p.ReversalAmount
        "rose" -> p.RowRose
        "neutral" -> p.Muted
        else -> p.RowEmerald
    }
    Row(
        Modifier.fillMaxWidth().height(ROW_HEIGHT.dp).then(if (r.kind == "reversed") Modifier.alpha(0.8f) else Modifier)
            .box(bg, border, 5.625.dp).tap(onClick).padding(horizontal = 7.5.dp + 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(22.5.dp).box(p.RowIconBg, p.Line, 3.75.dp).semantics { contentDescription = r.iconLabel }, contentAlignment = Alignment.Center) {
                if (r.transfer) LucideIcon(Lucide.ArrowLeftRight, 12.dp, p.Muted)
                else WebText(r.icon, 11.25f, p.RowIconText, p.w(FontWeight.Normal), lineHeight = 15f)
            }
            Column {
                Row(Modifier.height(15.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                    Txt(r.title, 11.25f, titleColor, FontWeight.Bold, 15f, Modifier.widthIn(max = 200.dp), struck = r.kind == "reversed")
                    if (r.kind == "reversed") {
                        Box(Modifier.height(14.dp).box(p.BadgeBg, p.BadgeBorder, 3.75.dp).padding(horizontal = 5.625.dp + 1.dp), contentAlignment = Alignment.Center) {
                            WebText("برگشت‌خورده", 9f, p.BadgeText, FontWeight.Bold, lineHeight = 12f)
                        }
                    }
                }
                Txt(r.line, 10f, p.Muted, p.w(FontWeight.Normal), 13.3333f, Modifier.widthIn(max = 200.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
            if (r.invalidAmount) InvalidBadge(p)
            WebText(r.amountText, 11.25f, amountColor, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

// ── دسته‌بندی‌ها ──

@Composable
private fun CategoriesTab(state: ExpenseIncomeUiState, p: ExpenseIncomePalette, onSide: (Boolean) -> Unit, onDrill: (String) -> Unit, onBackToAll: () -> Unit) {
    EiStack(11.25.dp) {
        SideChips(state, p, onSide)
        if (state.drillName != null) DrillBar(state.drillName, p, onBackToAll) else Hint(p)
        DonutCard(state, p, onDrill)
        ListCard(state, p, onDrill)
    }
}

@Composable
private fun SideChips(state: ExpenseIncomeUiState, p: ExpenseIncomePalette, onSide: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Box850).padding(3.75.dp + 1.dp).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        listOf(true, false).forEach { expense ->
            val on = state.expenseSide == expense
            val edge = if (on) 1.dp else 0.dp
            Row(
                Modifier.weight(1f).fillMaxHeight()
                    .then(if (on) Modifier.box(if (expense) p.ChipExpenseBg else p.ChipIncomeBg, if (expense) p.ChipExpenseBorder else p.ChipIncomeBorder, 7.5.dp) else Modifier)
                    .tap { onSide(expense) }.padding(horizontal = 9.375.dp + edge, vertical = 5.625.dp + edge),
                horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = if (!on) p.ChipText else if (expense) p.ChipExpenseText else p.ChipIncomeText
                LucideIcon(if (expense) Lucide.TrendingDown else Lucide.TrendingUp, 14.dp, if (!on) p.ChipIcon else if (expense) p.ChipExpenseIcon else p.ChipIncomeText)
                Para(plain(if (expense) state.expenseChip else state.incomeChip), 11.25f, color, p.w(FontWeight.Bold), 15f, Modifier.weight(1f, fill = false))
            }
        }
    }
}

/**
 * دو متن یک ردیف `justify-between` که با کمبود جا مثل `flex-shrink: 1` به نسبت پهنای طبیعی‌شان کوچک می‌شوند و می‌شکنند.
 */
@Composable
private fun ShrinkRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val w = constraints.maxWidth
        val natural = measurables.map { it.maxIntrinsicWidth(constraints.maxHeight) }
        val sum = natural.sum().coerceAtLeast(1)
        val widths = if (sum <= w) natural else natural.map { (it.toLong() * w / sum).toInt() }
        val placeables = measurables.mapIndexed { i, m -> m.measure(constraints.copy(minWidth = 0, maxWidth = widths[i])) }
        val h = placeables.maxOf { it.height }
        layout(w, h) {
            placeables.forEachIndexed { i, pl ->
                val x = if (i == 0) 0 else w - pl.width
                pl.placeRelative(x, (h - pl.height) / 2)
            }
        }
    }
}

@Composable
private fun Hint(p: ExpenseIncomePalette) {
    Box(Modifier.fillMaxWidth().box(p.Box900, p.Line, 11.25.dp).padding(horizontal = 11.25.dp + 1.dp, vertical = 5.625.dp + 1.dp)) {
        ShrinkRow(Modifier.fillMaxWidth()) {
            Para(
                buildAnnotatedString {
                    append("تفکیک بر اساس ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("سرفصل‌های کل") }
                },
                10f, p.HintText, p.w(FontWeight.Normal), 15f,
            )
            Para(plain("(با لمس هر سرفصل، ریز تفصیلی نمایش داده می‌شود)"), 10f, p.Purple, FontWeight.Bold, 15f)
        }
    }
}

/** نوار «تفکیک تفصیلی سرفصل: X» با «بازگشت به همه سرفصل‌ها» (بی‌مرجع؛ از کلاس‌های `V9`). */
@Composable
private fun DrillBar(name: String, p: ExpenseIncomePalette, onBackToAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().box(p.DrillBg, p.DrillBorder, 11.25.dp).padding(9.375.dp + 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.5.dp).clip(CircleShape).background(p.Purple))
            Para(
                buildAnnotatedString {
                    append("تفکیک تفصیلی سرفصل: ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = p.PurpleStrong)) { append(name) }
                },
                11.25f, p.ButtonText, p.w(FontWeight.Normal), 15f,
            )
        }
        Row(
            Modifier.box(p.DrillButton, p.DrillBorder, 7.5.dp).tap(onBackToAll).padding(horizontal = 9.375.dp + 1.dp, vertical = 3.75.dp + 1.dp),
            horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.ChevronRight, 14.dp, p.PurpleStrong)
            WebText("بازگشت به همه سرفصل‌ها", 11f, p.PurpleStrong, FontWeight.Bold, lineHeight = 16.5f)
        }
    }
}

@Composable
private fun CardTitle(title: String, count: String?, p: ExpenseIncomePalette) {
    Row(
        Modifier.fillMaxWidth().edge(p.Line, top = false).padding(bottom = 7.5.dp + 1.dp).height(15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Txt(title, 11.25f, p.Head, FontWeight.Bold, 15f, Modifier.weight(1f, fill = false))
        if (count != null) WebText(count, 10f, p.Muted, FontWeight.Normal, lineHeight = 15f)
    }
}

@Composable
private fun Picture(picture: String?, p: ExpenseIncomePalette) {
    if (picture == null) return
    Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) { WebText(picture, 14f, p.RowIconText, p.w(FontWeight.Normal), lineHeight = 14f) }
}

@Composable
private fun DonutCard(state: ExpenseIncomeUiState, p: ExpenseIncomePalette, onDrill: (String) -> Unit) {
    val drillable = state.drillName == null
    EiStack(
        9.375.dp,
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Box850).padding(horizontal = 11.25.dp + 1.dp),
        top = 12.25.dp, bottom = 12.25.dp, heights = listOf(23.5.dp),
    ) {
        CardTitle(state.donutTitle, state.donutCount, p)
        val empty = state.categoriesEmptyText
        if (empty != null) {
            EmptyMessage(empty, Lucide.ChartPie, 28.dp, 30.dp, 7.5.dp, p)
            return@EiStack
        }
        EiStack(15.dp, top = 7.5.dp, heights = listOf(150.dp)) {
          Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(150.dp).testTag("expense-income-donut"), contentAlignment = Alignment.Center) {
                val labelPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
                Canvas(Modifier.fillMaxSize()) {
                    val u = size.minDimension / 100f
                    val r = 42f * u
                    val c = Offset(size.width / 2, size.height / 2)
                    state.slices.forEach { s ->
                        if (s.sweep >= 0.999f) drawCircle(s.color, r, c)
                        else drawArc(s.color, s.start * 360f - 90f, s.sweep * 360f, true, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r))
                    }
                    drawCircle(p.Hole, 22f * u, c)
                    labelPaint.color = android.graphics.Color.WHITE
                    labelPaint.textSize = 4f * u
                    labelPaint.textAlign = android.graphics.Paint.Align.CENTER
                    labelPaint.isFakeBoldText = true
                    state.slices.forEach { s ->
                        val label = s.label ?: return@forEach
                        val mid = (s.start + s.sweep / 2) * 2 * Math.PI - Math.PI / 2
                        val d = if (s.sweep > 0.15f) 28f else 34f
                        val x = c.x + d * u * kotlin.math.cos(mid).toFloat()
                        val y = c.y + d * u * kotlin.math.sin(mid).toFloat()
                        drawContext.canvas.nativeCanvas.drawText(label, x, y - (labelPaint.descent() + labelPaint.ascent()) / 2, labelPaint)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WebText(state.donutCenter, 10f, p.Muted, FontWeight.Bold, lineHeight = 15f)
                    WebText("۱۰۰٪", 11.25f, p.CenterValue, FontWeight.Black, lineHeight = 15f)
                }
            }
          }
          Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            // ردیف راهنما: p-2 با مرز (۸٫۵ × ۲) + سطر ۱۵ (با شکلک ۱۸) = ۳۲ / ۳۵، space-y-1.5 (چیدمان کسری).
            EiStack(5.625.dp, Modifier.widthIn(max = 300.dp).fillMaxWidth(), heights = state.legend.map { if (it.picture != null) 35.dp else 32.dp }) {
                state.legend.forEach { s ->
                    Row(
                        Modifier.fillMaxWidth().height(if (s.picture != null) 35.dp else 32.dp).box(p.LegendBg, p.Line, 11.25.dp)
                            .then(if (drillable) Modifier.tap { onDrill(s.name) } else Modifier)
                            .padding(horizontal = 7.5.dp + 1.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.375.dp).clip(CircleShape).background(s.color))
                            Picture(s.picture, p)
                            Txt(s.name, 11.25f, p.LegendName, FontWeight.Bold, 15f)
                        }
                        // درصد بی‌فاصله کنار مبلغ (مرجع: لبهٔ راست مبلغ = لبهٔ چپ درصد).
                        Row(Modifier.padding(end = 3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                            WebText(s.percentText ?: "", 10f, p.Muted, FontWeight.Normal, lineHeight = 13.3333f)
                            WebText(s.amountText, 11.25f, p.LegendAmount, FontWeight.Bold, lineHeight = 15f)
                        }
                    }
                }
            }
          }
        }
    }
}

@Composable
private fun ListCard(state: ExpenseIncomeUiState, p: ExpenseIncomePalette, onDrill: (String) -> Unit) {
    val drillable = state.drillName == null
    EiStack(
        9.375.dp,
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Box850).padding(horizontal = 11.25.dp + 1.dp),
        top = 12.25.dp, bottom = 12.25.dp, heights = listOf(23.5.dp),
    ) {
        CardTitle(state.listTitle, null, p)
        // ردیف: p-2.5 با مرز (۱۰٫۳۷۵ × ۲) + سطر ۱۵ (با شکلک ۱۸) + ۵٫۶۲۵ + نوار ۳٫۷۵ = ۴۵٫۱۲۵ / ۴۸٫۱۲۵ (چیدمان کسری).
        val heights = state.categories.map { if (it.picture != null) 48.125.dp else 45.125.dp }
        EiStack(5.625.dp, heights = heights) {
            state.categories.forEachIndexed { i, row ->
                Column(
                    Modifier.fillMaxWidth().height(heights[i]).box(p.ListBg, p.Line, 7.5.dp).then(if (drillable) Modifier.tap { onDrill(row.name) } else Modifier)
                        .padding(horizontal = 9.375.dp + 1.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(Modifier.fillMaxWidth().height(if (row.picture != null) 18.dp else 15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(15.dp).box(p.RankBg, null, 3.75.dp), contentAlignment = Alignment.Center) {
                                WebText(row.rank, 9f, p.Muted, FontWeight.Bold, lineHeight = 12f)
                            }
                            Picture(row.picture, p)
                            Txt(row.name, 11.25f, p.ListName, p.w(FontWeight.Bold), 15f, Modifier.weight(1f, fill = false))
                            WebText(row.countText, 9f, p.Muted, FontWeight.Normal, lineHeight = 12f)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WebText(row.amountText, 11.25f, p.ListAmount, FontWeight.Bold, lineHeight = 15f)
                            if (row.percentText != null) WebText(row.percentText, 10f, p.Muted, FontWeight.Bold, lineHeight = 13.3333f)
                        }
                    }
                    Spacer(Modifier.height(5.625.dp))
                    Box(Modifier.fillMaxWidth().height(3.75.dp).clip(RoundedCornerShape(50)).background(p.Track)) {
                        if (row.width > 0f) Box(Modifier.fillMaxWidth(row.width / 100f).fillMaxHeight().clip(RoundedCornerShape(50)).background(row.color))
                    }
                }
            }
        }
    }
}

// ── منابع مالی ──

@Composable
private fun SourcesTab(state: ExpenseIncomeUiState, p: ExpenseIncomePalette, onSources: (Boolean) -> Unit) {
    EiStack(11.25.dp) {
        Row(
            Modifier.fillMaxWidth().height(41.5.dp).softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Box850).padding(3.75.dp + 1.dp),
            horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        ) {
            listOf(true, false).forEach { bank ->
                val on = state.banksActive == bank
                Row(
                    Modifier.weight(1f).fillMaxHeight().then(if (on) Modifier.box(p.Active, p.Line, 7.5.dp) else Modifier).tap { onSources(bank) },
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(if (bank) Lucide.CreditCard else Lucide.Wallet, 15.dp, if (!on) p.TabIcon else if (bank) p.Cyan else p.Amber)
                    WebText(if (bank) state.banksChip else state.cashChip, 11.25f, if (on) p.Title else p.TabText, p.w(FontWeight.Black), lineHeight = 15f)
                }
            }
        }
        EiStack(7.5.dp) {
            SummaryCard(state.summary[0], p, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                SummaryCard(state.summary[1], p, Modifier.weight(1f))
                SummaryCard(state.summary[2], p, Modifier.weight(1f))
            }
        }
        val empty = state.sourcesEmptyText
        if (empty != null) {
            Box(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.Box800).padding(vertical = 22.5.dp), contentAlignment = Alignment.Center) {
                WebText(empty, 11.25f, p.Muted, p.w(FontWeight.Normal), lineHeight = 15f)
            }
        } else {
            EiStack(9.375.dp) { state.sources.forEach { s -> SourceCard(s, p) } }
        }
    }
}

@Composable
private fun SummaryCard(k: ExpenseIncomeKpiUi, p: ExpenseIncomePalette, modifier: Modifier) {
    // padding ۱۲٫۲۵، برچسب ۱۶٫۵، ۵٫۶۲۵، عدد ۲۷٫۳ (سطر ۱۸٫۷۵ + فاصلهٔ justify-between)، ۵٫۵، زیرنویس ۱۳٫۵ = ۹۳ (چیدمان کسری).
    EiStack(
        0.dp,
        modifier.softCard(p.isLight, RoundedCornerShape(15.dp), p.Box800).padding(horizontal = 11.25.dp + 1.dp),
        top = 12.25.dp, bottom = 12.25.dp, heights = listOf(16.5.dp + 5.625.dp, 27.3.dp + 5.5.dp, 13.5.dp),
    ) {
        Row(Modifier.height(16.5.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(KPI_ICONS[k.label] ?: Lucide.Wallet, 15.dp, toneIcon(p, k.tone))
            WebText(k.label, 11f, tone(p, k.tone), FontWeight.Bold, lineHeight = 16.5f)
        }
        Row(Modifier.height(27.3.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            if (k.invalidAmount) InvalidBadge(p, 13.125f, 18.75f)
            WebText(k.value, 13.125f, tone(p, k.valueTone), FontWeight.Black, lineHeight = 18.75f)
        }
        WebText(k.caption, 9f, p.Muted, p.w(FontWeight.Normal), lineHeight = 13.5f)
    }
}

@Composable
private fun SourceCard(s: ExpenseIncomeSourceUi, p: ExpenseIncomePalette) {
    // padding ۱۴٫۱۲۵، سربرگ ۳۷٫۵ + pb-2 با مرز (۴۶)، ۹٫۳۷۵، دو ردیف ۳۵٫۷۵ = ۱۵۵٫۱۲۵ (چیدمان کسری).
    EiStack(
        9.375.dp,
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.Box800).padding(horizontal = 13.125.dp + 1.dp),
        top = 14.125.dp, bottom = 14.125.dp, heights = listOf(46.dp, 71.5.dp),
    ) {
        Box(Modifier.fillMaxWidth().edge(p.CardLine, top = false).padding(bottom = 7.5.dp + 1.dp).height(37.5.dp)) {
            Row(Modifier.align(Alignment.CenterStart), horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                val bitmap = remember(s.logo) { s.logo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                if (bitmap != null) {
                    Box(Modifier.size(30.dp).box(p.LogoBg, p.LogoBorder, 11.25.dp).padding(4.dp).semantics { contentDescription = s.heading }) {
                        Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    }
                } else {
                    Box(Modifier.size(30.dp).box(p.CashIconBg, p.CashIconBorder, 11.25.dp), contentAlignment = Alignment.Center) {
                        WebText(if (s.cash) "💵" else "🏦", 13.125f, p.RowIconText, p.w(FontWeight.Normal), lineHeight = 18.75f)
                    }
                }
                Box(Modifier.height(37.5.dp)) {
                    WebText(s.heading, 11.25f, p.Title, FontWeight.Bold, lineHeight = 15f)
                    WebText(s.line, 10f, p.Muted, FontWeight.Normal, lineHeight = 15f, modifier = Modifier.padding(top = 19.dp))
                }
            }
            Box(Modifier.align(Alignment.TopEnd).height(37.5.dp)) {
                WebText("مانده دوره:", 10f, p.Muted, FontWeight.Normal, lineHeight = 15f, modifier = Modifier.align(Alignment.TopEnd))
                Row(Modifier.align(Alignment.TopEnd).padding(top = 17.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                    if (s.invalidAmount) InvalidBadge(p, 13.125f, 18.75f)
                    WebText(s.balanceText, 13.125f, if (s.balancePositive) p.EmeraldText else p.RoseText, FontWeight.Black, lineHeight = 18.75f)
                }
            }
        }
        Column(Modifier.width(IntrinsicSize.Max)) {
            listOf(Triple(true, "ورودی:", s.inflowText), Triple(false, "خروجی:", s.outflowText)).forEach { (inflow, label, value) ->
                Row(
                    Modifier.fillMaxWidth().height(35.75.dp).box(p.FlowBg, p.FlowBorder, 11.25.dp).padding(horizontal = 9.375.dp + 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                        LucideIcon(if (inflow) Lucide.ArrowDownLeft else Lucide.ArrowUpRight, 13.dp, if (inflow) p.Emerald else p.Rose)
                        WebText(label, 10f, p.Muted, FontWeight.Normal, lineHeight = 13.3333f)
                    }
                    WebText(value, 11.25f, if (inflow) p.RowEmerald else p.RowRose, FontWeight.Bold, lineHeight = 15f)
                }
            }
        }
    }
}

// ── برگهٔ ماه ──

/** «انتخاب ماه و سال گزارش» (`k`؛ بی‌مرجع، از کلاس‌های `V9`): دکمه‌های سال همان سال گزارش را عوض می‌کنند. */
@Composable
private fun MonthSheet(sheet: ExpenseIncomeMonthSheetUi, p: ExpenseIncomePalette, onClose: () -> Unit, onYear: (Int) -> Unit, onMonth: (Int) -> Unit) {
    Box(Modifier.fillMaxSize().background(p.SheetScrim).tap(onClose).padding(15.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().box(p.SheetBg, p.Line, 15.dp).tap {}.padding(15.dp + 1.dp).testTag("expense-income-month-sheet"),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().edge(p.Line, top = false).padding(bottom = 7.5.dp + 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WebText("انتخاب ماه و سال گزارش", 13.125f, p.Title, FontWeight.Bold, lineHeight = 18.75f)
                Box(Modifier.tap(onClose)) { WebText("بستن ✕", 11.25f, p.Muted, FontWeight.Bold, lineHeight = 15f) }
            }
            Row(
                Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Box850).padding(7.5.dp + 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.box(p.NavBg, null, 7.5.dp).tap { onYear(1) }.padding(5.625.dp).semantics { contentDescription = "سال بعد" }) {
                    LucideIcon(Lucide.ChevronRight, 16.dp, p.ButtonText)
                }
                WebText(sheet.yearText, 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
                Box(Modifier.box(p.NavBg, null, 7.5.dp).tap { onYear(-1) }.padding(5.625.dp).semantics { contentDescription = "سال قبل" }) {
                    LucideIcon(Lucide.ChevronLeft, 16.dp, p.ButtonText)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                sheet.months.chunked(3).forEachIndexed { row, three ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                        three.forEachIndexed { i, (name, on) ->
                            Box(
                                Modifier.weight(1f).box(if (on) p.MonthOn else p.Box850, if (on) null else p.Line, 11.25.dp)
                                    .tap { onMonth(row * 3 + i + 1) }.padding(vertical = 7.5.dp + if (on) 0.dp else 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                WebText(name, 11.25f, if (on) p.MonthOnText else p.ButtonText, if (on) FontWeight.Black else FontWeight.Bold, lineHeight = 15f)
                            }
                        }
                    }
                }
            }
        }
    }
}
