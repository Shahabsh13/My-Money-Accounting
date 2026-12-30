package com.maymoney.app.ui.datepicker

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDatePickerRules
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.components.AppButton
import com.maymoney.app.ui.components.AppButtonKind
import com.maymoney.app.ui.motion.LocalSheetClosing
import com.maymoney.app.ui.motion.Motion
import com.maymoney.app.ui.motion.rememberHaptics
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch

private val PersianMonths = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
)
private val PersianWeekdays = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

/**
 * انتخابگر تاریخ تکی بومی، هم‌رفتار با `Nk` در `067-inline.js` و ظاهر CSS بستهٔ 235 (۵ه-۳ب): لمس روز فقط تاریخ
 * «در انتظار» را عوض می‌کند و فقط «تأیید تاریخ» آن را برمی‌گرداند و می‌بندد؛ «امروز» به ماه امروز می‌رود و آن را در
 * انتظار می‌گذارد (نمی‌بندد)؛ × و Back بی‌تغییر می‌بندند؛ لمس پرده کاری نمی‌کند (`stopPropagation`). سقف پیش‌فرض
 * امروز است مگر [allowFuture]. لایه‌ای تمام‌صفحه است و فراخوان آن را روی صفحه (در یک Box) می‌گذارد.
 */
@Composable
fun JalaliDatePickerSheet(
    value: JalaliDate,
    today: JalaliDate,
    onDateSelected: (JalaliDate) -> Unit,
    onDismiss: () -> Unit,
    minDate: JalaliDate? = null,
    maxDate: JalaliDate? = null,
    allowFuture: Boolean = false,
    themeRaw: String? = null,
) {
    val effectiveMaxDate = if (allowFuture) null else maxDate ?: today
    val palette = JalaliDatePickerPalette.forTheme(themeRaw)
    var visibleYear by remember(value) { mutableIntStateOf(value.year) }
    var visibleMonth by remember(value) { mutableIntStateOf(value.month) }
    var pending by remember(value) { mutableStateOf(value) }
    var choosingYear by remember(value) { mutableStateOf(false) }
    val years = remember(today, minDate, effectiveMaxDate) {
        JalaliDatePickerRules.availableYears(today, minDate, effectiveMaxDate)
    }
    val canGoPrevious = JalaliDatePickerRules.canNavigateMonth(visibleYear, visibleMonth, -1, minDate, effectiveMaxDate)
    val canGoNext = JalaliDatePickerRules.canNavigateMonth(visibleYear, visibleMonth, 1, minDate, effectiveMaxDate)

    // نمونهٔ حرکت (مالک ۲۰۲۶-۱۲-۳۰): برگه با فنر از پایین می‌آید و پرده نرم پدیدار می‌شود؛ در MotionSheetHost با فنر پایین می‌رود.
    // کشیدن به پایین (بیش از Motion.SHEET_DISMISS_DP یا پرتاب تند) همان × است. تأیید/× مثل قبل هم‌زمان صدا زده می‌شوند.
    val closing = LocalSheetClosing.current
    val appear = remember { Animatable(0f) }
    LaunchedEffect(closing) { appear.animateTo(if (closing) 0f else 1f, Motion.sheet()) }
    var dragPx by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    // N12/B189: Back فقط برگه را می‌بندد؛ در مدت فنر خروج هم Back گرفته می‌شود (بی‌اثر) تا به صفحهٔ زیر نرسد و از آن بیرون نرود.
    BackHandler { if (!closing) onDismiss() }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        // A-2: Motion + `webLineBox` پس از مقایسه با مرجع موبایل `Nk` (همهٔ متن‌ها در جعبهٔ ثابت وسط‌چین‌اند).
        LocalWebTextMetrics provides true,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawRect(palette.scrim, alpha = appear.value.coerceIn(0f, 1f)) }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // `height: min(68vh, 580px)`، `min-height: min(74vh, 460px)`، `max-height: 78vh`.
            val sheetHeight = minOf(maxOf(minOf(maxHeight * 0.68f, 580.dp), minOf(maxHeight * 0.74f, 460.dp)), maxHeight * 0.78f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sheetHeight)
                    .graphicsLayer {
                        val hidden = (1f - appear.value).coerceAtLeast(0f)
                        translationY = hidden * sheetHeight.toPx() + dragPx
                    }
                    .draggable(
                        orientation = Orientation.Vertical,
                        enabled = !closing,
                        state = rememberDraggableState { delta -> dragPx = (dragPx + delta).coerceAtLeast(0f) },
                        onDragStopped = { velocity ->
                            val far = dragPx > Motion.SHEET_DISMISS_DP * density.density
                            val fling = velocity > Motion.SHEET_FLING_DP_PER_S * density.density
                            if (far || fling) {
                                onDismiss()
                            } else {
                                scope.launch { animate(dragPx, 0f, animationSpec = Motion.sheet()) { v, _ -> dragPx = v } }
                            }
                        },
                    )
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(palette.sheet)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                // دستگیرهٔ تزئینی با `visibility: hidden` فقط جای خود را نگه می‌دارد.
                Spacer(Modifier.height(3.75.dp + 15.dp))
                Header(
                    palette, visibleYear, visibleMonth, canGoPrevious, canGoNext,
                    onYear = { choosingYear = !choosingYear },
                    onPrevious = {
                        if (canGoPrevious) {
                            if (visibleMonth == 1) { visibleYear -= 1; visibleMonth = 12 } else visibleMonth -= 1
                        }
                    },
                    onNext = {
                        if (canGoNext) {
                            if (visibleMonth == 12) { visibleYear += 1; visibleMonth = 1 } else visibleMonth += 1
                        }
                    },
                    onClose = { onDismiss() },
                )
                if (choosingYear) {
                    YearGrid(palette, years, visibleYear) { year ->
                        visibleYear = year
                        choosingYear = false
                    }
                } else {
                    MonthGrid(palette, visibleYear, visibleMonth, pending, today, minDate, effectiveMaxDate) {
                        haptics.tick()
                        pending = it
                    }
                }
                Footer(
                    palette,
                    onToday = {
                        visibleYear = today.year
                        visibleMonth = today.month
                        pending = today
                    },
                    onConfirm = {
                        haptics.tick()
                        val date = pending
                        onDateSelected(date)
                        onDismiss()
                    },
                )
            }
        }
    }
}

private fun Modifier.chip(bg: Color, border: Color, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(bg).border(1.dp, border, shape)
}

/** گرادیان CSS با زاویهٔ [degrees] (۰ = رو به بالا، ساعتگرد) روی جعبهٔ [width]×[height]. */
private fun cssGradient(from: Color, to: Color, degrees: Float, width: Float, height: Float): Brush {
    val rad = Math.toRadians(degrees.toDouble())
    val dx = kotlin.math.sin(rad).toFloat()
    val dy = -kotlin.math.cos(rad).toFloat()
    val half = (kotlin.math.abs(width * dx) + kotlin.math.abs(height * dy)) / 2f
    val center = Offset(width / 2f, height / 2f)
    return Brush.linearGradient(listOf(from, to), center - Offset(dx, dy) * half, center + Offset(dx, dy) * half)
}

@Composable
private fun Header(
    palette: JalaliDatePickerPalette,
    year: Int,
    month: Int,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onYear: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val light = palette === JalaliDatePickerPalette.Light
    Row(
        Modifier.fillMaxWidth().padding(bottom = 15.dp).height(44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.height(44.dp).chip(palette.chipBg, palette.chipBorder, 14.dp).clickable(onClick = onYear).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) { WebText(JalaliCalendar.toPersianDigits(year.toString()), 13.125f, palette.chipText, FontWeight.Bold, lineHeight = 18.75f, mono = true) }
        Box(Modifier.width(175.dp).height(44.dp)) {
            val shape = RoundedCornerShape(16.dp)
            Row(
                Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .drawBehind { drawRect(cssGradient(palette.navFrom, palette.navTo, if (light) 150f else 145f, size.width, size.height)) }
                    .border(1.dp, palette.navBorder, shape)
                    .padding(horizontal = 8.5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavButton(Lucide.ChevronRight, canGoPrevious, palette, onPrevious)
                WebText(PersianMonths[month - 1], 13.125f, palette.monthText, FontWeight.Bold, lineHeight = 18.75f)
                NavButton(Lucide.ChevronLeft, canGoNext, palette, onNext)
            }
        }
        Box(
            Modifier.size(width = 33.75.dp, height = 44.dp).chip(palette.chipBg, palette.chipBorder, 14.dp).clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) { WebText("×", 22.5f, palette.chipText, lineHeight = 22.5f) }
    }
}

@Composable
private fun NavButton(icon: Lucide, enabled: Boolean, palette: JalaliDatePickerPalette, onClick: () -> Unit) {
    Box(
        Modifier
            .size(25.5.dp)
            .clip(RoundedCornerShape(7.5.dp))
            .alpha(if (enabled) 1f else 0.2f)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, 18.dp, if (enabled) palette.navIcon else palette.navDisabled) }
}

@Composable
private fun Card(palette: JalaliDatePickerPalette, padding: Dp, bottomPadding: Dp, content: @Composable () -> Unit) {
    val degrees = if (palette === JalaliDatePickerPalette.Light) 150f else 160f
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .drawBehind { drawRect(cssGradient(palette.cardFrom, palette.cardTo, degrees, size.width, size.height)) }
            .border(1.dp, palette.cardBorder, shape)
            .padding(start = padding + 1.dp, end = padding + 1.dp, top = padding + 1.dp, bottom = bottomPadding + 1.dp),
    ) { content() }
}

@Composable
private fun MonthGrid(
    palette: JalaliDatePickerPalette,
    year: Int,
    month: Int,
    pending: JalaliDate,
    today: JalaliDate,
    minDate: JalaliDate?,
    maxDate: JalaliDate?,
    onPick: (JalaliDate) -> Unit,
) {
    val cells = remember(year, month) { JalaliDatePickerRules.monthCells(year, month) }
    Card(palette, 13.125.dp, 0.dp) {
        Column {
            Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                    PersianWeekdays.forEachIndexed { index, label ->
                        Box(Modifier.weight(1f).height(22.5.dp), contentAlignment = Alignment.Center) {
                            WebText(label, 11.25f, if (index == 6) palette.friday else palette.weekday, FontWeight.Bold, lineHeight = 15f)
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(palette.weekdayLine))
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                        for (i in 0 until 7) {
                            Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                                week.getOrNull(i)?.let { date -> DayCell(palette, date, date == pending, date == today, minDate, maxDate, onPick) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    palette: JalaliDatePickerPalette,
    date: JalaliDate,
    selected: Boolean,
    isToday: Boolean,
    minDate: JalaliDate?,
    maxDate: JalaliDate?,
    onPick: (JalaliDate) -> Unit,
) {
    val disabled = !JalaliDatePickerRules.isSelectable(date, minDate, maxDate)
    val shape = RoundedCornerShape(12.dp)
    val (bg, text, border) = when {
        disabled -> Triple(Color.Transparent, palette.disabledText, Color.Transparent)
        selected -> Triple(palette.selectedBg, Color.White, palette.selectedBorder)
        isToday -> Triple(palette.todayBg, palette.todayText, Color.Transparent)
        else -> Triple(palette.dayBg, palette.dayText, Color.Transparent)
    }
    Box(
        Modifier
            .size(width = 33.75.dp, height = 40.dp)
            .scale(if (selected && !disabled) 1.05f else 1f)
            .alpha(if (disabled) palette.disabledAlpha else 1f)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(enabled = !disabled) { onPick(date) },
        contentAlignment = Alignment.Center,
    ) { WebText(JalaliCalendar.toPersianDigits(date.day.toString()), 11.25f, text, FontWeight.Bold, lineHeight = 15f, mono = true) }
}

@Composable
private fun YearGrid(palette: JalaliDatePickerPalette, years: List<Int>, visibleYear: Int, onYear: (Int) -> Unit) {
    Card(palette, 15.dp, 15.dp) {
        Column(Modifier.heightIn(min = 290.dp - 32.dp)) {
            Box(Modifier.fillMaxWidth().padding(bottom = 11.25.dp), contentAlignment = Alignment.Center) {
                WebText("انتخاب سال شمسی", 11.25f, palette.yearTitle, FontWeight.Bold, lineHeight = 15f)
            }
            Column(
                Modifier.fillMaxWidth().height(240.dp).verticalScroll(rememberScrollState()).padding(vertical = 3.75.dp),
                verticalArrangement = Arrangement.spacedBy(9.375.dp),
            ) {
                years.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                        for (i in 0 until 3) {
                            val year = row.getOrNull(i)
                            if (year == null) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                val active = year == visibleYear
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(39.5.dp)
                                        .chip(if (active) palette.selectedBg else palette.yearBg, if (active) Color.Transparent else palette.yearBorder, 11.25.dp)
                                        .clickable { onYear(year) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    WebText(
                                        JalaliCalendar.toPersianDigits(year.toString()), 13.125f,
                                        if (active) Color.White else palette.yearText, FontWeight.Bold, lineHeight = 18.75f,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Footer(palette: JalaliDatePickerPalette, onToday: () -> Unit, onConfirm: () -> Unit) {
    // سربرگ جای نوار ناوبری را نمی‌گیرد: ریشهٔ Activity (B160) کل محتوا را بالای نوار اشاره‌ای نگه می‌دارد (B182).
    Column(Modifier.fillMaxWidth().padding(top = 15.dp).background(palette.footerBg)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.footerBorder))
        Row(
            Modifier.fillMaxWidth().padding(top = 7.5.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(11.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // نمونهٔ دکمه‌ها (مالک ۲۰۲۶-۱۲-۳۰): «امروز» تُنال، «تأیید تاریخ» اصلی (۵۲dp، گوشهٔ ۱۴، فشردن ۰٫۹۷).
            AppButton(
                "امروز", onToday, kind = AppButtonKind.Secondary, primary = palette.todayButtonText, textSize = 12f,
                leading = { c -> LucideIcon(Lucide.Calendar, 14.dp, c) },
            )
            AppButton("تأیید تاریخ", onConfirm, Modifier.weight(1f), primary = palette.selectedBg, textSize = 12f)
        }
    }
}
