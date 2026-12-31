package com.maymoney.app.ui.feature.reports

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.maymoney.app.domain.model.FinancialSummaryChart
import com.maymoney.app.domain.model.FinancialSummaryPeriodKind
import com.maymoney.app.domain.model.ReportRangeStep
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
 * صفحهٔ فقط-خواندنی «خلاصه گزارش مالی» (`U9`، بند 9-3) در ۳۹۳dp با ابعاد computed style WebView
 * (`docs/references/item9/reports-summary{,-empty,-picker}-{dark,light}`): قاب `px-3 pt-3 pb-24` درون `main` (۱۵/۱۰۵)، سربرگ
 * «خلاصه گزارشات» با «تغییر حساب»، دکمهٔ «انتخاب حساب»، کارت بازه، و حالت خالی یا کارت‌های «مانده حساب»، «صورتحساب» (۵ ردیف +
 * «مشاهده بیشتر اسناد ↓»)، «مقایسه کلی» (دونات یا پیام)، «مقایسه جزیی» (ستونی/افقی)، «مقایسه با …» و «متوسط … روزانه»؛ برگهٔ
 * «انتخاب حساب از ساختار کدینگ»، برگهٔ بازه و انتخابگر «بازه دلخواه» (همان برگهٔ 9-2).
 *
 * - **اصلاح محور «مقایسه جزیی»:** WebView برچسب‌های محور را در ستون ۶۷٫۵px پشت سر هم در یک سطر می‌چیند و می‌بُرد
 *   («۵۰٬۰۰۰۱۵٬۰۰۰٬۰۰۰»)؛ Native آن‌ها را ستونی از بالا (بیشینه) تا پایین («۰») هم‌تراز خط‌های راهنما می‌کشد (B22).
 * - مبلغ غیرعددی: ⚠ کهربایی پیش از مبلغ با توضیح «مبلغ نامعتبر»؛ مبلغ ۰ (تصمیم ۷).
 * - ستون/دونات با جمع ≤ ۰ یا سهم منفی رسم نمی‌شود (تصمیم ۷؛ دامنه).
 * - لمس ردیف صورتحساب فقط [onDocument] (فاز C).
 */
@Composable
fun FinancialSummaryScreen(
    state: FinancialSummaryUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onReset: () -> Unit = {},
    onOpenPicker: () -> Unit = {},
    onOpenPeriod: () -> Unit = {},
    onClosePeriod: () -> Unit = {},
    onPeriod: (FinancialSummaryPeriodKind) -> Unit = {},
    onOpenRange: () -> Unit = {},
    onToggleStatement: () -> Unit = {},
    onDocument: (Int) -> Unit = {},
    onBackToTop: () -> Unit = {},
    onDrill: (String) -> Unit = {},
    onHorizontal: (Boolean) -> Unit = {},
    onPickerClose: () -> Unit = {},
    onPickerTab: (String) -> Unit = {},
    onPickerSearch: (String) -> Unit = {},
    onPickerTop: () -> Unit = {},
    onPickerToggle: (Int) -> Unit = {},
    onPickerSelect: (Int, Boolean) -> Unit = { _, _ -> },
    onPickerConfirm: () -> Unit = {},
    onRangeStep: (ReportRangeStep) -> Unit = {},
    onRangePreviousMonth: () -> Unit = {},
    onRangeNextMonth: () -> Unit = {},
    onRangeDay: (Int) -> Unit = {},
    onRangeToday: () -> Unit = {},
    onRangeMonthStart: () -> Unit = {},
    onRangeYearStart: () -> Unit = {},
    onRangeConfirm: () -> Unit = {},
    onRangeCancel: () -> Unit = {},
    onAction: (HomeAction) -> Unit = {},
    onHome: () -> Unit = {},
) {
    val density = LocalDensity.current
    val p = FinancialSummaryPalette.forTheme(state.themeRaw)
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
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 873.dp).background(p.Frame)
                        .padding(start = 11.25.dp, end = 11.25.dp, top = 11.25.dp, bottom = 90.dp),
                ) {
                    Stack(13.125.dp) {
                        Header(state, p, onBack, onReset)
                        SelectButton(state, p, onOpenPicker)
                        PeriodCard(state, p, onOpenPeriod, onOpenRange)
                        if (state.loaded && state.selected) {
                            Body(state, p, onToggleStatement, onDocument, onBackToTop, onDrill, onHorizontal)
                        } else if (state.loaded) {
                            EmptyCard(p, onOpenPicker)
                        }
                    }
                }
            }
            HomeBottomNav(modifier = Modifier.align(Alignment.BottomCenter), onAction = onAction, activeIndex = 2, onHome = onHome)
            val picker = state.picker
            if (picker != null) {
                PickerSheet(
                    picker, p, onPickerClose, onPickerTab, onPickerSearch, onPickerTop, onPickerToggle, onPickerSelect, onPickerConfirm,
                )
            }
            if (state.periodSheetOpen) PeriodChoiceSheet(state, p, onClosePeriod, onPeriod)
            val range = state.rangePicker
            if (range != null) {
                ReportRangePickerSheet(
                    range, ReportsExtrasPalette.forTheme(state.themeRaw), onStep = onRangeStep, onPreviousMonth = onRangePreviousMonth,
                    onNextMonth = onRangeNextMonth, onDay = onRangeDay, onToday = onRangeToday, onMonthStart = onRangeMonthStart,
                    onYearStart = onRangeYearStart, onConfirm = onRangeConfirm, onCancel = onRangeCancel,
                )
            }
        }
    }
}

// ── متن چندسطری ──

/** متن چندسطری با همان قلم و جعبهٔ سطر CSS ([webLineBox]) و advanceهای خطی WebView. */
@Composable
private fun Para(
    text: String,
    sizePx: Float,
    color: Color,
    weight: FontWeight,
    lineHeight: Float,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Center,
    maxLines: Int = Int.MAX_VALUE,
) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, sizePx, color)
    Text(
        text = amountText,
        modifier = modifier.webLineBox(sizePx, lineHeight),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            fontFamily = Vazirmatn, fontWeight = weight, fontSize = sizePx.sp, lineHeight = lineHeight.sp, color = amountColor,
            textAlign = align, textDirection = TextDirection.Rtl,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = WebMetrics.Motion, fontFeatureSettings = PROPORTIONAL_DIGITS,
        ),
    )
}

/**
 * ستون با فاصلهٔ [gap] که جای هر فرزند را از جمع اعشاری بالایی‌ها می‌گیرد و فقط هنگام گذاشتن گرد می‌کند (مثل چیدمان کسری
 * WebView)؛ `Spacer`های ۱۳٫۱۲۵dp هر کدام جدا به px گرد می‌شدند و تا پایین صفحه ≈۱dp جابه‌جایی جمع می‌کردند.
 */
@Composable
private fun Stack(gap: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val g = gap.toPx()
        var y = 0f
        val tops = placeables.map { p -> val top = y.roundToInt(); y += p.height + g; top }
        val height = if (placeables.isEmpty()) 0 else (y - g).roundToInt()
        layout(constraints.maxWidth, height.coerceAtLeast(constraints.minHeight)) {
            placeables.forEachIndexed { i, p -> p.placeRelative(0, tops[i]) }
        }
    }
}

private fun Modifier.line(color: Color, top: Boolean, width: Dp = 1.dp): Modifier = this.drawBehind {
    val w = width.toPx()
    drawRect(color, topLeft = Offset(0f, if (top) 0f else size.height - w), size = Size(size.width, w))
}

// ── سربرگ و کارت‌های بالا ──

@Composable
private fun Header(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onBack: () -> Unit, onReset: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(38.dp).line(p.HeaderLine, top = false)) {
        Row(
            Modifier.align(Alignment.TopStart).height(33.3.dp),
            horizontalArrangement = Arrangement.spacedBy(7.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(33.3.dp).box(p.BackBox, null, 11.25.dp).tap(onBack).semantics { contentDescription = "بازگشت" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ChevronRight, 22.dp, p.BackIcon) }
            WebText("خلاصه گزارشات", 13.125f, p.Title, p.w(FontWeight.Black), lineHeight = 18.75f)
        }
        if (state.selected) {
            Row(
                Modifier.align(Alignment.TopEnd).offset(y = 6.6.dp).height(20.dp).box(p.ResetBg, p.ResetBorder, 7.5.dp).tap(onReset)
                    .padding(horizontal = 6.dp + 1.dp),
                horizontalArrangement = Arrangement.spacedBy(3.75.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.RotateCcw, 12.dp, p.ResetText)
                WebText("تغییر حساب", 9f, p.ResetText, p.w(FontWeight.Bold), lineHeight = 10.8f)
            }
        }
    }
}

@Composable
private fun SelectButton(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(47.dp).box(p.SelectBg, p.SelectBorder, 15.dp).tap(onClick).padding(horizontal = 15.dp + 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WebText("انتخاب حساب", 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f)
        Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
            WebText(state.selectionName, 11.25f, p.Value, p.w(FontWeight.Bold), lineHeight = 15f)
            LucideIcon(Lucide.ChevronDown, 15.dp, p.Chevron)
        }
    }
}

@Composable
private fun PeriodCard(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onOpen: () -> Unit, onRange: () -> Unit) {
    Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.Card).padding(15.dp + 1.dp)) {
        Row(
            Modifier.fillMaxWidth().height(15.dp).tap(onOpen),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WebText("بازه زمانی", 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f)
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText(state.periodLabel, 11.25f, p.Value, p.w(FontWeight.Bold), lineHeight = 15f)
                LucideIcon(Lucide.ChevronDown, 15.dp, p.Chevron)
            }
        }
        Spacer(Modifier.height(11.25.dp))
        Row(
            Modifier.fillMaxWidth().line(p.Divider, top = true).padding(top = 9.375.dp + 1.dp).height(15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WebText(state.periodSub, 11.25f, p.Sub, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f, fill = false), overflow = TextOverflow.Ellipsis)
            WebText(state.daysText, 11.25f, p.Days, FontWeight.Bold, lineHeight = 15f)
        }
        val custom = state.customRangeText
        if (custom != null) {
            Spacer(Modifier.height(11.25.dp))
            Column(Modifier.fillMaxWidth().line(p.Divider, top = true).padding(top = 7.5.dp + 1.dp)) {
                Row(
                    Modifier.fillMaxWidth().box(p.Frame, p.CustomBorder, 11.25.dp).tap(onRange).padding(horizontal = 11.25.dp + 1.dp, vertical = 9.375.dp + 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                        LucideIcon(Lucide.CalendarRange, 14.dp, p.CustomIcon)
                        WebText(custom, 11.25f, p.Sub, p.w(FontWeight.Normal), lineHeight = 15f)
                    }
                    WebText("تغییر بازه", 10f, p.CustomIcon, FontWeight.Bold, lineHeight = 15f)
                }
            }
        }
    }
}

@Composable
private fun EmptyCard(p: FinancialSummaryPalette, onOpenPicker: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.Card).padding(22.5.dp + 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(60.dp).clip(RoundedCornerShape(22.5.dp))
                .background(Brush.linearGradient(listOf(Color(0x3300BC7D), Color(0x1A00A6F4))))
                .border(1.dp, p.EmptyIconBorder, RoundedCornerShape(22.5.dp)),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.Sparkles, 28.dp, p.EmptyIcon) }
        Spacer(Modifier.height(15.dp))
        Column(Modifier.widthIn(max = 293.5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            WebText("حسابی برای گزارش انتخاب نشده است", 13.125f, p.EmptyTitle, FontWeight.Black, lineHeight = 18.75f)
            Spacer(Modifier.height(5.625.dp))
            Para(
                "برای مشاهده مانده، صورتحساب، نمودار دایره‌ای، تفکیک سرفصل‌ها و مقایسه با دوره قبلی، یکی از سرفصل‌های کدینگ یا حساب‌های خود را انتخاب کنید.",
                11.25f, p.EmptyText, p.w(FontWeight.Normal), 18.28125f, Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(15.dp))
        Row(
            Modifier.height(38.5.dp).box(p.EmptyButton, null, 15.dp).tap(onOpenPicker).padding(horizontal = 22.5.dp),
            horizontalArrangement = Arrangement.spacedBy(7.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Layers, 16.dp, p.EmptyButtonText)
            WebText("انتخاب حساب از ساختار کدینگ", 11.25f, p.EmptyButtonText, p.w(FontWeight.Black), lineHeight = 15f)
        }
    }
}

// ── بدنهٔ گزارش ──

@Composable
private fun Card(p: FinancialSummaryPalette, padding: Dp, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.Card).padding(padding + 1.dp)) { content() }
}

@Composable
private fun CardHeader(p: FinancialSummaryPalette, height: Dp, bottom: Dp, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().line(p.HeaderLine, top = false).padding(bottom = bottom + 1.dp).height(height),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun Body(
    state: FinancialSummaryUiState,
    p: FinancialSummaryPalette,
    onToggleStatement: () -> Unit,
    onDocument: (Int) -> Unit,
    onBackToTop: () -> Unit,
    onDrill: (String) -> Unit,
    onHorizontal: (Boolean) -> Unit,
) {
    Stack(13.125.dp) {
    // «مانده حساب»
    Row(
        Modifier.fillMaxWidth().height(54.5.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.Card).padding(horizontal = 15.dp + 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WebText("مانده حساب", 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f)
        WebText(state.balanceText, 15f, p.Emerald, FontWeight.Black, lineHeight = 22.5f)
    }
    StatementCard(state, p, onToggleStatement, onDocument)
    OverallCard(state, p, onBackToTop, onDrill)
    DetailCard(state, p, onDrill, onHorizontal)
    CompareCard(state, p)
    Card(p, 15.dp) {
        WebText(state.averageTitle, 11.25f, p.AverageLabel, FontWeight.Bold, lineHeight = 15f)
        Spacer(Modifier.height(7.5.dp))
        Row(Modifier.fillMaxWidth().padding(top = 3.75.dp).height(26.25.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            WebText(state.averageText, 18.75f, p.AverageAmount, FontWeight.Black, lineHeight = 26.25f, modifier = Modifier.align(Alignment.Top))
            WebText(state.averageDaysText, 10f, p.AverageDays, p.w(FontWeight.Normal), lineHeight = 15f, modifier = Modifier.align(Alignment.Bottom).padding(bottom = 5.2.dp))
        }
    }
    }
}

@Composable
private fun StatementCard(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onToggle: () -> Unit, onDocument: (Int) -> Unit) {
    Card(p, 13.125.dp) {
        CardHeader(p, 15.dp, 7.5.dp) {
            WebText("صورتحساب", 11.25f, p.CardTitle, FontWeight.Black, lineHeight = 15f)
            WebText(state.countText, 9.5f, p.Count, FontWeight.Normal, lineHeight = 14.25f)
        }
        Spacer(Modifier.height(7.5.dp))
        if (state.rows.isEmpty()) {
            Para(state.statementEmptyText, 11.25f, p.Message, FontWeight.Medium, 15f, Modifier.fillMaxWidth().padding(vertical = 15.dp))
            return@Card
        }
        val light = p.ListBox != null
        // ارتفاع کل فهرست مثل WebView (ردیف ۴۳٫۷۵ و ردیف «مشاهده بیشتر» ۲۸٫۱/۲۹٫۱)، نه جمع ردیف‌های گردشده.
        val listHeight = 43.75.dp * state.rows.size - (if (light) 1.dp else 0.dp) + (if (state.moreText != null) (if (light) 29.1.dp else 28.1.dp) else 0.dp)
        Column(Modifier.fillMaxWidth().height(listHeight).then(if (light) Modifier.clip(RoundedCornerShape(14.dp)).background(p.ListBox!!) else Modifier)) {
            state.rows.forEachIndexed { i, row -> StatementRow(row, p, i == 0, light) { onDocument(row.position) } }
            val more = state.moreText
            if (more != null) {
                Box(Modifier.fillMaxWidth().height(if (light) 29.1.dp else 28.1.dp).then(if (light) Modifier.line(p.RowLine, top = true) else Modifier)) {
                    Box(
                        Modifier.align(Alignment.TopCenter).padding(top = if (light) 8.8.dp else 7.8.dp).height(20.25.dp)
                            .box(p.MoreBg, null, 7.5.dp).tap(onToggle).padding(horizontal = 9.375.dp),
                        contentAlignment = Alignment.Center,
                    ) { WebText(more, 11f, p.MoreText, FontWeight.Bold, lineHeight = 16.5f) }
                }
            }
        }
    }
}

@Composable
private fun StatementRow(row: FinancialSummaryRowUi, p: FinancialSummaryPalette, first: Boolean, light: Boolean, onClick: () -> Unit) {
    val lineTop = light && !first
    val height = if (light && first) 42.75.dp else 43.75.dp
    val titleColor = when {
        row.reversed -> p.Struck
        row.reversalBadge != null -> p.ReversalTitle
        else -> p.RowTitle
    }
    val amountColor = when (row.tone) {
        "amber" -> p.RowAmber
        "emerald" -> p.RowEmerald
        else -> p.RowAmount
    }
    Row(
        Modifier.fillMaxWidth().height(height)
            .then(if (lineTop) Modifier.line(p.RowLine, top = true) else if (!light) Modifier.line(p.RowLine, top = false) else Modifier)
            .then(if (row.reversalBadge != null) Modifier.background(p.ReversalBg) else Modifier)
            .tap(onClick)
            .padding(top = if (lineTop) 1.dp else 0.dp, bottom = if (light) 0.dp else 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f, fill = false).padding(start = 3.75.dp)) {
            Row(Modifier.height(14.7.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    val bitmap = remember(row.markImage) { row.markImage?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                    if (bitmap != null) {
                        Image(bitmap, null, Modifier.size(13.dp), contentScale = ContentScale.Fit)
                    } else {
                        WebText(row.mark, 13f, p.RowTitle, p.w(FontWeight.Bold), lineHeight = 13f)
                    }
                    Text(
                        row.title,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 215.dp).webLineBox(11f, 14.6667f),
                        style = TextStyle(
                            fontFamily = Vazirmatn, fontWeight = p.w(FontWeight.Bold), fontSize = 11.sp, lineHeight = 14.6667.sp, color = titleColor,
                            textDecoration = if (row.reversed) TextDecoration.LineThrough else null,
                            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                            textMotion = WebMetrics.Motion, fontFeatureSettings = PROPORTIONAL_DIGITS,
                        ),
                    )
                }
                val reversal = row.reversalBadge
                if (reversal != null) Badge(reversal, p.ReversalBadgeBg, p.ReversalBadgeBorder, p.ReversalTitle)
                if (row.reversed) Badge("برگشت‌خورده", p.ReversedBadgeBg, p.ReversedBadgeBorder, p.ReversedBadgeText)
            }
            Spacer(Modifier.height(3.9.dp))
            WebText(row.dateText, 9f, p.RowDate, p.w(FontWeight.Normal), lineHeight = 12f)
            Spacer(Modifier.height(0.9.dp))
        }
        Row(
            Modifier.padding(end = 3.75.dp),
            horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (row.invalidAmount) {
                WebText("⚠", 11.5f, p.InvalidBadge, FontWeight.Black, lineHeight = 15.3333f, modifier = Modifier.semantics { contentDescription = INVALID_AMOUNT_LABEL })
            }
            WebText(row.amountText, 11.5f, amountColor, p.w(FontWeight.Black), lineHeight = 15.3333f)
        }
    }
}

@Composable
private fun Badge(text: String, bg: Color, border: Color, color: Color) {
    Box(Modifier.box(bg, border, 3.75.dp).padding(horizontal = 3.75.dp + 1.dp, vertical = 1.dp)) {
        WebText(text, 8.5f, color, FontWeight.Bold, lineHeight = 12.75f)
    }
}

@Composable
private fun OverallCard(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onBackToTop: () -> Unit, onDrill: (String) -> Unit) {
    Card(p, 13.125.dp) {
        CardHeader(p, 15.dp, 7.5.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText("مقایسه کلی", 11.25f, p.CardTitle, FontWeight.Black, lineHeight = 15f)
                val back = state.backText
                if (back != null) {
                    Row(
                        Modifier.box(p.BackTopBg, p.BackTopBorder, 7.5.dp).tap(onBackToTop).padding(horizontal = 7.5.dp + 1.dp, vertical = 1.875.dp + 1.dp),
                        horizontalArrangement = Arrangement.spacedBy(1.875.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LucideIcon(Lucide.ChevronRight, 11.dp, p.BackTopText)
                        WebText(back, 9.5f, p.BackTopText, FontWeight.Bold, lineHeight = 14.25f)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText(state.overallName, 11f, p.OverallName, FontWeight.Bold, lineHeight = 14.6667f)
                WebText(state.overallAmount, 11.25f, p.OverallAmount, FontWeight.Black, lineHeight = 15f)
            }
        }
        Spacer(Modifier.height(9.375.dp))
        when (state.hintKind) {
            "top" -> {
                Row(
                    Modifier.fillMaxWidth().height(24.5.dp).box(p.HintBg, p.HintBorder, 7.5.dp).padding(horizontal = 9.375.dp + 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WebText("تفکیک ", 10f, p.HintText, p.w(FontWeight.Normal), lineHeight = 15f)
                        WebText("سرفصل‌ها", 10f, p.HintStrong, FontWeight.Bold, lineHeight = 15f)
                    }
                    WebText("برای دیدن ریز تفصیلی، سرفصل را انتخاب کنید", 9f, p.HintSmall, p.w(FontWeight.Normal), lineHeight = 13.5f)
                }
                Spacer(Modifier.height(9.375.dp))
            }
            "parent" -> {
                Row(
                    Modifier.fillMaxWidth().height(24.5.dp).box(p.ParentHintBg, p.ParentHintBorder, 7.5.dp).padding(horizontal = 9.375.dp + 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WebText("تفکیک سرفصل ", 10f, p.HintText, p.w(FontWeight.Normal), lineHeight = 15f)
                    WebText(state.hintName, 10f, p.HintStrong, FontWeight.Bold, lineHeight = 15f)
                    WebText(" به ", 10f, p.HintText, p.w(FontWeight.Normal), lineHeight = 15f)
                    WebText("حساب‌های تفصیلی", 10f, p.HintStrong, FontWeight.Bold, lineHeight = 15f)
                }
                Spacer(Modifier.height(9.375.dp))
            }
        }
        if (state.chart != FinancialSummaryChart.DRAWN) {
            Para(state.chartMessage, 11.25f, p.Message, FontWeight.Medium, 15f, Modifier.fillMaxWidth().padding(vertical = 30.dp))
        } else {
            Donut(state, p, onDrill)
        }
    }
}

/** دونات `viewBox 0 0 100 100` در جعبهٔ `w-44` (۱۶۵dp): برش‌ها از بالا ساعتگرد، سوراخ r=۲۰، برچسب درصد برش ≥ ۵٪، راهنمای ۶ ردیف. */
@Composable
private fun Donut(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onDrill: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 7.5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Box(Modifier.size(165.dp).testTag("financial-summary-donut"), contentAlignment = Alignment.Center) {
            val labelPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
            Canvas(Modifier.fillMaxSize()) {
                val u = size.minDimension / 100f
                val r = 42f * u
                val center = Offset(size.width / 2, size.height / 2)
                state.slices.forEach { s ->
                    if (s.sweep >= 0.999f) {
                        drawCircle(s.color, r, center)
                    } else {
                        drawArc(
                            s.color, startAngle = s.start * 360f - 90f, sweepAngle = s.sweep * 360f, useCenter = true,
                            topLeft = Offset(center.x - r, center.y - r), size = Size(2 * r, 2 * r),
                        )
                    }
                }
                drawCircle(p.Hole, 20f * u, center)
                labelPaint.color = android.graphics.Color.WHITE
                labelPaint.textSize = 3.8f * u
                labelPaint.textAlign = android.graphics.Paint.Align.CENTER
                labelPaint.isFakeBoldText = true
                state.slices.forEach { s ->
                    val label = s.label ?: return@forEach
                    val mid = ((s.start + s.sweep / 2) * 2 * Math.PI - Math.PI / 2)
                    val d = if (s.sweep > 0.15f) 28f else 34f
                    val x = center.x + d * u * kotlin.math.cos(mid).toFloat()
                    val y = center.y + d * u * kotlin.math.sin(mid).toFloat()
                    drawContext.canvas.nativeCanvas.drawText(label, x, y - (labelPaint.descent() + labelPaint.ascent()) / 2, labelPaint)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WebText("مجموع", 9f, p.TotalLabel, FontWeight.Bold, lineHeight = 13.5f)
                WebText("۱۰۰٪", 11.25f, p.Total, FontWeight.Black, lineHeight = 15f)
            }
        }
        Column(Modifier.widthIn(max = 300.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
            state.legend.forEach { s ->
                Row(
                    Modifier.fillMaxWidth().box(p.LegendBg, p.LegendBorder, 11.25.dp)
                        .then(if (state.drillable) Modifier.tap { onDrill(s.name) } else Modifier)
                        .padding(7.5.dp + 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.375.dp).clip(CircleShape).background(s.color))
                        WebText(s.name, 11f, p.LegendName, FontWeight.Bold, lineHeight = 16.5f, overflow = TextOverflow.Ellipsis)
                    }
                    Row(Modifier.padding(end = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                        WebText(s.percentText, 9.5f, p.LegendPercent, p.w(FontWeight.Normal), lineHeight = 14.25f)
                        WebText(s.amountText, 11f, p.LegendAmount, FontWeight.Bold, lineHeight = 16.5f)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailCard(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onDrill: (String) -> Unit, onHorizontal: (Boolean) -> Unit) {
    Card(p, 15.dp) {
        CardHeader(p, 26.5.dp, 9.375.dp) {
            WebText("مقایسه جزیی", 11.25f, p.CardTitle, FontWeight.Black, lineHeight = 15f)
            Row(
                Modifier.height(26.5.dp).box(p.ToggleBox, p.ToggleBorder, 7.5.dp).padding(1.875.dp + 1.dp),
                horizontalArrangement = Arrangement.spacedBy(3.75.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToggleChip("ستونی", !state.horizontal, p) { onHorizontal(false) }
                ToggleChip("افقی", state.horizontal, p) { onHorizontal(true) }
            }
        }
        Spacer(Modifier.height(11.25.dp))
        val empty = state.detailEmptyText
        when {
            empty != null -> Para(empty, 11.25f, p.Message, FontWeight.Medium, 15f, Modifier.fillMaxWidth().padding(vertical = 30.dp))
            state.horizontal -> HorizontalBars(state, p, onDrill)
            else -> VerticalBars(state, p, onDrill)
        }
    }
}

@Composable
private fun ToggleChip(label: String, active: Boolean, p: FinancialSummaryPalette, onClick: () -> Unit) {
    Box(
        Modifier.height(if (active) 20.8.dp else 18.8.dp)
            .then(if (active) Modifier.box(p.ToggleActiveBg, p.ToggleActiveBorder, 3.75.dp) else Modifier)
            .tap(onClick).padding(horizontal = 7.5.dp + if (active) 1.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) { WebText(label, 10f, if (active) p.ToggleActiveText else p.ToggleText, FontWeight.Bold, lineHeight = 15f) }
}

/** نمودار ستونی (`h-64 pt-4 pb-2`، محور `w-20` در راست): ستون‌ها ۲۴٫۴dp با `gap-2` و `justify-around`، شیار ۱۸۰، برچسب ۳ سطری. */
@Composable
private fun VerticalBars(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onDrill: (String) -> Unit) {
    var tip by remember(state.bars) { mutableStateOf<Int?>(null) }
    Row(
        Modifier.fillMaxWidth().padding(top = 3.75.dp).height(255.dp).padding(top = 15.dp, bottom = 7.5.dp),
        horizontalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        // محور (اصلاح B22: ستونی، نه یک سطر بریده)
        Column(
            Modifier.width(67.5.dp).fillMaxHeight().padding(end = 3.75.dp, bottom = 48.75.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            state.axis.forEachIndexed { i, label ->
                WebText(label, 7f, if (i == state.axis.lastIndex) p.AxisZero else p.Axis, p.w(FontWeight.Bold), lineHeight = 7f, modifier = Modifier.testTag("summary-axis-$i"))
            }
        }
        // `border-r` (راست = شروع در RTL) و `pr-1`
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().drawBehind {
            drawRect(p.AxisBorder, topLeft = Offset(size.width - 1.dp.toPx(), 0f), size = Size(1.dp.toPx(), size.height))
        }.padding(start = 4.75.dp)) {
            // خط‌های راهنما (`pb-24`): ۴ خط‌چین + خط پایه ۲px
            Column(Modifier.fillMaxWidth().height(maxHeight - 48.75.dp), verticalArrangement = Arrangement.SpaceBetween) {
                repeat(4) {
                    Box(Modifier.fillMaxWidth().height(1.dp).drawBehind {
                        drawLine(p.GridLine, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = size.height,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
                    })
                }
                Box(Modifier.fillMaxWidth().height(2.dp).background(p.GridLine))
            }
            val n = state.bars.size
            val item = 24.4.dp
            val free = (maxWidth - 7.5.dp - item * n - 3.75.dp * (n - 1)).coerceAtLeast(0.dp)
            val around = if (n > 0) free / n else 0.dp
            state.bars.forEachIndexed { i, bar ->
                val x = 3.75.dp + around / 2 + (item + 3.75.dp + around) * i
                Column(
                    Modifier.offset(x = x).width(item).fillMaxHeight()
                        .tap { if (state.drillable) onDrill(bar.name) else tip = if (tip == i) null else i },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(3.75.dp))
                    Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier.width(11.dp).height((180f * bar.heightPercent / 100f).dp)
                                .clip(RoundedCornerShape(topStart = 5.625.dp, topEnd = 5.625.dp)).background(bar.color),
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(48.75.dp).padding(top = 3.75.dp), contentAlignment = Alignment.TopCenter) {
                        Para(bar.name, 9f, p.BarLabel, FontWeight.Bold, 10.35f, Modifier.fillMaxWidth(), maxLines = 3)
                    }
                }
            }
            val shown = tip
            if (shown != null && shown < n) {
                val bar = state.bars[shown]
                val x = 3.75.dp + around / 2 + (item + 3.75.dp + around) * shown
                Box(
                    Modifier.offset(x = x - 30.dp, y = 180.dp * (1f - bar.heightPercent / 100f) - 20.dp).widthIn(min = 84.4.dp)
                        .box(p.TrackBg, p.TrackBorder, 7.5.dp).padding(horizontal = 7.5.dp + 1.dp, vertical = 1.875.dp + 1.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WebText(bar.amountText, 10f, p.LegendAmount, FontWeight.Bold, lineHeight = 15f)
                        WebText(" (${bar.percentText})", 10f, p.OverallAmount, p.w(FontWeight.Normal), lineHeight = 15f)
                    }
                }
            }
        }
    }
}

/** نمای «افقی»: نام، «← تفصیلی» در سرگروه، درصد و مبلغ، نوار `h-2.5` گرد. */
@Composable
private fun HorizontalBars(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onDrill: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 7.5.dp), verticalArrangement = Arrangement.spacedBy(11.25.dp)) {
        state.bars.forEach { bar ->
            Column(
                Modifier.fillMaxWidth().then(if (state.drillable) Modifier.tap { onDrill(bar.name) }.padding(3.75.dp) else Modifier),
                verticalArrangement = Arrangement.spacedBy(3.75.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                        WebText(bar.name, 11f, p.BarName, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                        if (state.drillable) WebText("← تفصیلی", 8.5f, p.OverallAmount, FontWeight.Bold, lineHeight = 12.75f)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                        WebText(bar.percentText, 10f, p.BarPercent, FontWeight.Bold, lineHeight = 15f)
                        WebText(bar.amountText, 11f, p.OverallAmount, FontWeight.Bold, lineHeight = 15f)
                    }
                }
                Box(Modifier.fillMaxWidth().height(9.375.dp).box(p.TrackBg, p.TrackBorder, 50.dp)) {
                    Box(Modifier.fillMaxWidth(bar.heightPercent / 100f).fillMaxHeight().clip(RoundedCornerShape(50.dp)).background(bar.color))
                }
            }
        }
    }
}

@Composable
private fun CompareCard(state: FinancialSummaryUiState, p: FinancialSummaryPalette) {
    Card(p, 15.dp) {
        Box(Modifier.fillMaxWidth().line(p.HeaderLine, top = false).padding(bottom = 7.5.dp + 1.dp).height(15.dp), contentAlignment = Alignment.CenterStart) {
            WebText(state.compareTitle, 11.25f, p.CardTitle, FontWeight.Black, lineHeight = 15f)
        }
        Spacer(Modifier.height(11.25.dp))
        CompareRow(state.previousText, p.CompareAmount, state.previousLabel, p)
        Spacer(Modifier.height(9.375.dp))
        CompareRow(state.currentText, p.Emerald, state.currentLabel, p)
        Spacer(Modifier.height(9.375.dp))
        val (color, badge) = when (state.changeRole) {
            "rose" -> p.Rose to p.RoseBadgeBg
            "emerald" -> p.Emerald to p.EmeraldBadgeBg
            else -> p.NeutralText to p.NeutralBadgeBg
        }
        Row(
            Modifier.fillMaxWidth().line(p.Divider, top = true).padding(top = 7.5.dp + 1.dp).height(18.75.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText(state.changeText, 13.125f, color, p.w(FontWeight.Black), lineHeight = 18.75f)
                Box(Modifier.box(badge, null, 3.75.dp).padding(horizontal = 5.625.dp, vertical = 1.875.dp)) {
                    WebText(state.changePercentText, 10f, if (state.changeRole == "rose") p.RoseBadgeText else color, p.w(FontWeight.Black), lineHeight = 14.2857f)
                }
            }
            WebText("تغییر نسبت به دوره قبل", 10f, p.ChangeNote, p.w(FontWeight.Normal), lineHeight = 13.3333f)
        }
    }
}

@Composable
private fun CompareRow(amount: String, color: Color, label: String, p: FinancialSummaryPalette) {
    Row(Modifier.fillMaxWidth().height(15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        WebText(amount, 11.25f, color, FontWeight.Bold, lineHeight = 15f)
        WebText(label, 11.25f, p.CompareLabel, p.w(FontWeight.Normal), lineHeight = 15f)
    }
}

// ── برگهٔ کدینگ ──

@Composable
private fun PickerSheet(
    picker: FinancialSummaryPickerUi,
    p: FinancialSummaryPalette,
    onClose: () -> Unit,
    onTab: (String) -> Unit,
    onSearch: (String) -> Unit,
    onTop: () -> Unit,
    onToggle: (Int) -> Unit,
    onSelect: (Int, Boolean) -> Unit,
    onConfirm: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(p.Scrim).tap {}) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).background(p.Sheet)) {
            // سربرگ ۶۴٫۸
            Row(
                Modifier.fillMaxWidth().height(64.8.dp).line(p.SheetLine, top = false).padding(start = 15.dp, end = 15.dp, bottom = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).box(p.SheetIconBg, null, 11.25.dp), contentAlignment = Alignment.Center) {
                        LucideIcon(Lucide.Layers, 18.dp, p.SheetIcon)
                    }
                    Column {
                        WebText(picker.title, 13.125f, p.SheetTitle, p.w(FontWeight.Black), lineHeight = 18.75f)
                        WebText(picker.subtitle, 10f, p.SheetSub, p.w(FontWeight.Normal), lineHeight = 15f)
                    }
                }
                Box(Modifier.size(27.3.dp).box(p.CloseBg, null, 7.5.dp).tap(onClose).semantics { contentDescription = "بستن" }, contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.X, 16.dp, p.CloseIcon)
                }
            }
            // جست‌وجو ۵۶٫۵
            Box(Modifier.fillMaxWidth().height(56.5.dp).line(p.SheetLine, top = false).padding(start = 11.25.dp, end = 11.25.dp, top = 11.25.dp, bottom = 12.25.dp)) {
                Box(Modifier.fillMaxSize().box(p.SearchBg, p.SearchBorder, 11.25.dp).padding(start = 33.75.dp, end = 11.25.dp), contentAlignment = Alignment.CenterStart) {
                    BasicTextField(
                        value = picker.query,
                        onValueChange = onSearch,
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp, lineHeight = 16.sp, color = p.SearchText, textDirection = TextDirection.Rtl),
                        cursorBrush = SolidColor(p.SearchText),
                        modifier = Modifier.fillMaxWidth().testTag("summary-picker-search"),
                    )
                    if (picker.query.isEmpty()) WebText("جستجو", 12f, p.SearchHint, FontWeight.Normal, lineHeight = 16f)
                }
                Box(Modifier.align(Alignment.CenterStart).padding(start = 11.25.dp)) { LucideIcon(Lucide.Search, 15.dp, p.SearchIcon) }
            }
            // زبانه‌ها ۵۱٫۸
            Row(
                Modifier.fillMaxWidth().height(51.8.dp).background(p.TabsBar).line(p.SheetLine, top = false)
                    .horizontalScroll(rememberScrollState()).padding(start = 9.375.dp, end = 9.375.dp, top = 9.375.dp, bottom = 10.375.dp),
                horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                picker.tabs.forEach { tab ->
                    val bg = if (tab.active) (p.TabActiveBg?.takeIf { tab.id == "expense" } ?: tab.activeColor) else p.TabBg
                    Row(
                        Modifier.height(32.dp).box(bg, if (tab.active) null else p.TabBorder, 11.25.dp).tap { onTab(tab.id) }
                            // `px-3` = ۳۳٫۷۵px در هر سو؛ ۱۱٫۳۳ + ۱۱ همان ۶۷٫۵px را بی دو بار گرد کردن به بالا می‌دهد.
                            .padding(start = 11.333.dp + if (tab.active) 0.dp else 1.dp, end = 11.dp + if (tab.active) 0.dp else 1.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LucideIcon(tab.icon, 14.dp, if (tab.active) p.TabActiveText else p.TabText)
                        WebText(tab.label, 11.25f, if (tab.active) p.TabActiveText else p.TabText, p.w(FontWeight.Bold), lineHeight = 15f)
                    }
                }
            }
            // فهرست
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(11.25.dp)) {
                Column(
                    Modifier.fillMaxWidth().then(if (p.TopRowArea != null) Modifier.background(p.TopRowArea) else Modifier.line(Color(0x66292524), top = false))
                        .padding(top = 3.75.dp, bottom = if (p.TopRowArea != null) 0.dp else 1.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(39.5.dp)
                            .box(if (picker.topSelected) p.TopSelectedBg else p.TopBg, if (picker.topSelected) p.TopSelectedBorder else p.TopBorder, 11.25.dp)
                            .tap(onTop).padding(horizontal = 11.25.dp + 1.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                            Radio(picker.topSelected, 18.75.dp, p)
                            Box(Modifier.size(22.5.dp).box(p.SigmaBg, null, 7.5.dp), contentAlignment = Alignment.Center) {
                                WebText("Σ", 11.25f, p.Sigma, FontWeight.Black, lineHeight = 15f)
                            }
                            WebText(picker.topTitle, 11.25f, p.TopText, FontWeight.Bold, lineHeight = 15f)
                        }
                        Box(Modifier.box(p.BadgeBg, p.BadgeBorder, 3.75.dp).padding(horizontal = 5.625.dp + 1.dp, vertical = 1.875.dp + 1.dp)) {
                            WebText("سرگروه", 9f, p.BadgeText, FontWeight.Bold, lineHeight = 13.5f)
                        }
                    }
                }
                Spacer(Modifier.height(9.375.dp))
                Column(
                    Modifier.fillMaxWidth().then(
                        if (p.Section != null) Modifier.softCard(p.isLight, RoundedCornerShape(0.dp), p.Section) else Modifier,
                    ).padding(top = 9.375.dp + if (p.Section != null) 1.dp else 0.dp),
                ) {
                    WebText(picker.heading, 11f, p.Heading, FontWeight.Bold, lineHeight = 16.5f, modifier = Modifier.padding(horizontal = 3.75.dp))
                    Spacer(Modifier.height(7.5.dp))
                    val empty = picker.emptyText
                    if (empty != null) {
                        Para(empty, 11.25f, p.Message, p.w(FontWeight.Normal), 15f, Modifier.fillMaxWidth().padding(vertical = 22.5.dp))
                    }
                    Stack(if (picker.side) 7.5.dp else 5.625.dp) {
                        picker.rows.forEach { row ->
                            if (picker.side) GroupRow(row, p, onToggle, onSelect) else LeafRow(row, p, onSelect)
                        }
                    }
                    Spacer(Modifier.height(if (picker.side) 7.5.dp else 5.625.dp))
                }
            }
            // پایین ۹۴
            Column(Modifier.fillMaxWidth().height(94.dp).background(p.Footer).line(p.FooterLine, top = true).padding(start = 15.dp, end = 15.dp, top = 16.dp)) {
                Row(Modifier.fillMaxWidth().height(15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    WebText("حساب در حال انتخاب:", 11.25f, p.FooterLabel, p.w(FontWeight.Normal), lineHeight = 15f)
                    WebText(picker.footerName, 11.25f, p.FooterName, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.widthIn(max = 236.dp), overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(11.25.dp))
                Row(Modifier.fillMaxWidth().height(36.8.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight().appButtonTonal(p.CancelText, RoundedCornerShape(11.25.dp)).tap(onClose), contentAlignment = Alignment.Center) {
                        WebText("انصراف", 11.25f, p.CancelText, FontWeight.Bold, lineHeight = 15f)
                    }
                    val on = picker.canConfirm
                    Row(
                        Modifier.weight(1f).fillMaxHeight().box(if (on) p.ConfirmOnBg else p.ConfirmBg, if (on) null else p.ConfirmBorder, 11.25.dp)
                            .tap { if (on) onConfirm() },
                        horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val c = if (on) p.ConfirmOnText else p.ConfirmText
                        LucideIcon(Lucide.Check, 16.dp, c, strokeWidth = 3f)
                        WebText("تأیید و اعمال در گزارش", 11.25f, c, p.w(FontWeight.Black), lineHeight = 15f)
                    }
                }
            }
        }
    }
}

@Composable
private fun Radio(on: Boolean, size: Dp, p: FinancialSummaryPalette, onClick: (() -> Unit)? = null) {
    Box(
        Modifier.size(size).clip(CircleShape).background(if (on) p.RadioOn else p.Radio).border(2.dp, if (on) p.RadioOnBorder else p.RadioBorder, CircleShape)
            .then(if (onClick != null) Modifier.tap(onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { if (on) LucideIcon(Lucide.Check, if (size > 18.dp) 12.dp else 10.dp, p.RadioCheck, strokeWidth = 3f) }
}

@Composable
private fun GroupRow(row: FinancialSummaryPickerRowUi, p: FinancialSummaryPalette, onToggle: (Int) -> Unit, onSelect: (Int, Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.GroupBg).padding(1.dp)) {
        Row(
            Modifier.fillMaxWidth().background(p.GroupHead).tap { onToggle(row.key) }.padding(9.375.dp),
            horizontalArrangement = Arrangement.spacedBy(7.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                Radio(row.selected, 18.75.dp, p) { onSelect(row.key, true) }
                WebText(row.picture, 15f, p.GroupName, p.w(FontWeight.Normal), lineHeight = 22.5f)
                // نام (۱۵ یا ۱۵٫۵ با نشان) + سطر inline زیرعنوان (`line-height` ۲۲٫۵)؛ ارتفاع کل یک‌جا تا گرد کردن جمع نشود.
                Column(Modifier.height(if (row.moeinBadge) 38.dp else 37.5.dp)) {
                    Row(Modifier.height(if (row.moeinBadge) 15.5.dp else 15.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                        WebText(row.name, 11.25f, p.GroupName, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                        if (row.moeinBadge) {
                            Box(Modifier.height(15.5.dp).box(p.MoeinBg, p.MoeinBorder, 3.75.dp).padding(horizontal = 5.625.dp + 1.dp), contentAlignment = Alignment.Center) {
                                WebText("معین", 9f, p.MoeinText, FontWeight.Normal, lineHeight = 13.5f)
                            }
                        }
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (row.subtitle.isNotEmpty()) WebText(row.subtitle, 10f, p.GroupSub, FontWeight.Normal, lineHeight = 15f)
                    }
                }
            }
            Box(Modifier.size(23.5.dp), contentAlignment = Alignment.Center) {
                LucideIcon(
                    Lucide.ChevronDown, 16.dp, if (row.expanded) p.ExpandIconOn else p.ExpandIcon,
                    modifier = if (row.expanded) Modifier.rotate(180f) else Modifier,
                )
            }
        }
        if (row.expanded && row.children.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().background(p.ChildrenBg).line(p.ChildBorder, top = true).padding(start = 7.5.dp, end = 7.5.dp, top = 8.5.dp, bottom = 7.5.dp),
                verticalArrangement = Arrangement.spacedBy(5.625.dp),
            ) {
                row.children.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().box(if (c.selected) p.ChildSelectedBg else Color.Transparent, if (c.selected) p.ChildSelectedBorder else p.ChildBorder, 11.25.dp)
                            .tap { onSelect(c.key, false) }.padding(start = 7.5.dp + 1.dp + 7.5.dp, end = 7.5.dp + 1.dp, top = 7.5.dp + 1.dp, bottom = 7.5.dp + 1.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.375.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Radio(c.selected, 16.875.dp, p)
                        WebText(c.picture, 13.125f, p.ChildText, p.w(FontWeight.Normal), lineHeight = 18.75f)
                        Column {
                            WebText(c.name, 11.25f, if (c.selected) p.ChildSelectedText else p.ChildText, FontWeight.Bold, lineHeight = 15f)
                            if (c.subtitle.isNotEmpty()) WebText(c.subtitle, 9f, p.GroupSub, FontWeight.Normal, lineHeight = 13.5f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeafRow(row: FinancialSummaryPickerRowUi, p: FinancialSummaryPalette, onSelect: (Int, Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().box(if (row.selected) p.ChildSelectedBg else p.LeafBg, if (row.selected) p.TopSelectedBorder else p.LeafBorder, 11.25.dp)
            .tap { onSelect(row.key, false) }.padding(9.375.dp + 1.dp),
        horizontalArrangement = Arrangement.spacedBy(9.375.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Radio(row.selected, 18.75.dp, p)
        WebText(row.picture, 15f, p.LeafText, p.w(FontWeight.Normal), lineHeight = 22.5f)
        Column {
            WebText(row.name, 11.25f, if (row.selected) p.ChildSelectedText else p.LeafText, FontWeight.Bold, lineHeight = 15f)
            if (row.subtitle.isNotEmpty()) WebText(row.subtitle, 10f, p.GroupSub, FontWeight.Normal, lineHeight = 15f)
        }
    }
}

// ── برگهٔ بازه ──

/** «انتخاب بازه زمانی گزارش» (`$9`): ۹ گزینه در دو ستون؛ «بازه دلخواه» انتخابگر را باز می‌کند. مرجع تصویری ندارد. */
@Composable
private fun PeriodChoiceSheet(state: FinancialSummaryUiState, p: FinancialSummaryPalette, onClose: () -> Unit, onPeriod: (FinancialSummaryPeriodKind) -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xCC000000)).tap(onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 22.5.dp, topEnd = 22.5.dp)).background(p.Sheet)
                .border(1.dp, p.SheetLine, RoundedCornerShape(topStart = 22.5.dp, topEnd = 22.5.dp)).tap {}.padding(18.75.dp + 1.dp),
            verticalArrangement = Arrangement.spacedBy(13.125.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().line(p.SheetLine, top = false).padding(bottom = 11.25.dp + 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).box(p.PeriodIconBg, null, 11.25.dp), contentAlignment = Alignment.Center) {
                        LucideIcon(Lucide.CalendarRange, 18.dp, p.PeriodIcon)
                    }
                    WebText("انتخاب بازه زمانی گزارش", 13.125f, p.SheetTitle, FontWeight.Black, lineHeight = 18.75f)
                }
                Box(Modifier.size(27.3.dp).box(p.CloseBg, null, 7.5.dp).tap(onClose).semantics { contentDescription = "بستن" }, contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.X, 16.dp, p.CloseIcon)
                }
            }
            Column(Modifier.padding(top = 3.75.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                state.periodOptions.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                        pair.forEach { kind ->
                            val on = kind == state.periodKind
                            Box(
                                Modifier.weight(1f).box(if (on) p.PeriodOn else p.PeriodBg, if (on) p.PeriodOnBorder else p.PeriodBorder, 15.dp)
                                    .tap { onPeriod(kind) }.padding(11.25.dp + 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                WebText(kind.label, 11.25f, if (on) p.PeriodOnText else p.PeriodText, if (on) FontWeight.Black else FontWeight.Bold, lineHeight = 15f)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
