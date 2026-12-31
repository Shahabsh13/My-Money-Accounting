package com.maymoney.app.ui.feature.reports

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.components.appButtonSurface
import androidx.compose.foundation.shape.RoundedCornerShape
import com.maymoney.app.ui.feature.home.softCard
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.ReportRangeDay
import com.maymoney.app.domain.model.ReportRangeDayKind
import com.maymoney.app.domain.model.ReportRangeStep
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.WebText

/**
 * انتخابگر «بازه زمانی دلخواه» (`ul`) به‌صورت لایهٔ تمام‌صفحه (`hesabno-fullpage-layer`) با ابعاد computed style مرجع
 * `reports-custom-sheet-*`: دستگیره، سربرگ مرحله (آیکون تقویم، عنوان، راهنما، ✕)، دو برگهٔ «۱. از تاریخ (شروع)» و
 * «۲. تا تاریخ (پایان)»، سال و ماه با «‹ ›»، نام روزهای هفته (جمعه صورتی)، شبکهٔ روزها (شروع و پایان آبی با بزرگ‌نمایی ۱٫۰۵،
 * درون بازه بنفش کم‌رنگ، جمعه صورتی)، میانبرهای «امروز / از اول ماه جاری / از اول امسال» و «انصراف» / «تأیید و اعمال بازه».
 * همه در حافظه؛ قواعد در `ReportRangePickerRules` (دامنه، از راه ViewModel).
 */
@Composable
fun ReportRangePickerSheet(
    picker: ReportRangePickerUi,
    extras: ReportsExtrasPalette,
    onStep: (ReportRangeStep) -> Unit = {},
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onDay: (Int) -> Unit = {},
    onToday: () -> Unit = {},
    onMonthStart: () -> Unit = {},
    onYearStart: () -> Unit = {},
    onConfirm: () -> Unit = {},
    onCancel: () -> Unit = {},
) {
    Box(Modifier.fillMaxSize().background(extras.Sheet).tap {}) {
        Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
            // دستگیره در WebView با سبک 235 (`[data-hesabno-range-picker="true"] > div > div:first-child { visibility: hidden }`)
            // پنهان است ولی جایش را نگه می‌دارد؛ Native هم فقط فاصلهٔ آن را می‌گذارد.
            Box(Modifier.fillMaxWidth().padding(top = 9.375.dp, bottom = 3.75.dp), contentAlignment = Alignment.Center) {
                Spacer(Modifier.width(45.dp).height(3.8.dp))
            }
            StepHeader(picker, extras, onCancel)
            Divider(extras.Divider)
            Column(Modifier.fillMaxWidth().background(extras.TabsArea).padding(11.25.dp)) {
                Row(Modifier.fillMaxWidth().height(58.3.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    StepTab("۱", ". از تاریخ (شروع)", picker.startLabel, picker.step == ReportRangeStep.START, extras, Modifier.weight(1f)) {
                        onStep(ReportRangeStep.START)
                    }
                    StepTab("۲", ". تا تاریخ (پایان)", picker.endLabel, picker.step == ReportRangeStep.END, extras, Modifier.weight(1f)) {
                        onStep(ReportRangeStep.END)
                    }
                }
            }
            Divider(extras.Divider)
            MonthRow(picker, extras, onPreviousMonth, onNextMonth)
            Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 5.625.dp)) {
                listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEachIndexed { i, d ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        WebText(d, 11f, if (i == 6) extras.Friday else extras.Weekday, extras.WeekdayWeight, lineHeight = 16.5f)
                    }
                }
            }
            DayGrid(picker, extras, onDay)
            Divider(extras.Divider)
            Row(
                Modifier.fillMaxWidth().background(extras.ChipsBar).padding(horizontal = 15.dp, vertical = 7.5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Chip("امروز", extras, onToday)
                Chip("از اول ماه جاری", extras, onMonthStart)
                Chip("از اول امسال", extras, onYearStart)
            }
            Divider(extras.Divider)
            Row(
                Modifier.fillMaxWidth().background(extras.Footer).padding(15.dp),
                horizontalArrangement = Arrangement.spacedBy(7.5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.height(33.8.dp).appButtonTonal(extras.CancelText, RoundedCornerShape(11.25.dp)).tap(onCancel).padding(horizontal = 15.dp), contentAlignment = Alignment.Center) {
                    WebText("انصراف", 11.25f, extras.CancelText, FontWeight.Bold, lineHeight = 15f)
                }
                Row(
                    Modifier.weight(1f).height(34.8.dp).appButtonSurface(extras.Confirm, RoundedCornerShape(11.25.dp)).tap(onConfirm),
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(Lucide.Check, 16.dp, Color.White)
                    WebText("تأیید و اعمال بازه", 11.25f, Color.White, FontWeight.Black, lineHeight = 15f)
                }
            }
        }
    }
}

@Composable
private fun Divider(color: Color) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
private fun StepHeader(picker: ReportRangePickerUi, extras: ReportsExtrasPalette, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.75.dp, vertical = 11.25.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).box(extras.StepIconBox, extras.StepIconBorder, 11.25.dp), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.Calendar, 16.dp, extras.StepIcon)
            }
            Column {
                WebText(picker.title, 13.125f, extras.PickerTitle, FontWeight.Black, lineHeight = 18.75f)
                WebText(picker.hint, 10f, extras.PickerHint, extras.PickerHintWeight, lineHeight = 15f)
            }
        }
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(extras.CloseBg).tap(onClose).semantics { contentDescription = "بستن" },
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.X, 16.dp, extras.CloseIcon) }
    }
}

@Composable
private fun StepTab(digit: String, label: String, date: String, active: Boolean, extras: ReportsExtrasPalette, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxHeight()
            .then(if (active) Modifier.ring(extras.TabActiveRing, 2.dp, 15.dp) else Modifier)
            .box(
                if (active) extras.TabActiveBg else extras.TabInactiveBg,
                if (active) extras.TabActiveBorder else extras.TabInactiveBorder,
                15.dp,
            )
            .tap(onClick)
            .padding(9.375.dp + 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            // رقم مرحله span جدای `font-mono` است (در برگهٔ فعال تم روشن تیره‌تر از برچسب).
            Row {
                WebText(digit, 10f, if (active) extras.TabActiveDigit else extras.TabInactiveLabel, FontWeight.Bold, lineHeight = 15f)
                WebText(label, 10f, if (active) extras.TabActiveLabel else extras.TabInactiveLabel, FontWeight.Bold, lineHeight = 15f)
            }
            Box(Modifier.height(22.5.dp), contentAlignment = Alignment.CenterStart) {
                WebText(date, 11.25f, extras.TabDate, FontWeight.Bold, lineHeight = 15f)
            }
        }
        if (active) Box(Modifier.size(7.5.dp).clip(CircleShape).background(extras.TabDot))
    }
}

@Composable
private fun MonthRow(picker: ReportRangePickerUi, extras: ReportsExtrasPalette, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.75.dp, end = 18.75.dp, top = 11.25.dp, bottom = 7.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.softCard(extras.isLight, RoundedCornerShape(11.25.dp), extras.YearBg).padding(horizontal = 11.25.dp + 1.dp, vertical = 5.625.dp + 1.dp)) {
            WebText(picker.yearText, 11.25f, extras.YearText, FontWeight.Bold, lineHeight = 15f)
        }
        Row(
            Modifier.box(extras.MonthBox, extras.MonthBorder, 15.dp).padding(horizontal = 7.5.dp + 1.dp, vertical = 3.75.dp + 1.dp),
            horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonthButton(Lucide.ChevronRight, "ماه قبل", extras, onPrevious)
            Box(Modifier.widthIn(min = 75.dp).padding(horizontal = 11.25.dp), contentAlignment = Alignment.Center) {
                WebText(picker.monthName, 11.25f, extras.MonthText, FontWeight.Black, lineHeight = 15f)
            }
            MonthButton(Lucide.ChevronLeft, "ماه بعد", extras, onNext)
        }
    }
}

@Composable
private fun MonthButton(icon: Lucide, label: String, extras: ReportsExtrasPalette, onClick: () -> Unit) {
    Box(
        Modifier.size(26.3.dp).box(extras.MonthNavBg, null, 11.25.dp).tap(onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, 16.dp, extras.MonthNavIcon) }
}

/** شبکهٔ `grid-cols-7 gap-1.5` (px-4 pb-3)؛ خانهٔ خالی پیش از روز اول، ردیف‌های ۳۷٫۵dp. */
@Composable
private fun DayGrid(picker: ReportRangePickerUi, extras: ReportsExtrasPalette, onDay: (Int) -> Unit) {
    val cells: List<ReportRangeDay?> = List<ReportRangeDay?>(picker.leadingBlanks) { null } + picker.days
    val weeks = cells.chunked(7)
    // جای هر ردیف از جمع دقیق «۳۷٫۵ + ۵٫۶۲۵» حساب می‌شود (گرد کردن جدای هر ردیف به px خطا را روی هم نمی‌ریزد).
    val height = 37.5f * weeks.size + 5.625f * (weeks.size - 1).coerceAtLeast(0)
    Box(Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, bottom = 11.25.dp).height(height.dp)) {
        weeks.forEachIndexed { r, week ->
            Row(Modifier.fillMaxWidth().offset(y = (r * 43.125f).dp).height(37.5.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                for (i in 0 until 7) {
                    val day = week.getOrNull(i)
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        if (day != null) DayCell(day, extras) { onDay(day.day) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: ReportRangeDay, extras: ReportsExtrasPalette, onClick: () -> Unit) {
    val edge = day.kind == ReportRangeDayKind.START || day.kind == ReportRangeDayKind.END
    val bg = when (day.kind) {
        ReportRangeDayKind.START -> extras.StartDay
        ReportRangeDayKind.END -> extras.EndDay
        ReportRangeDayKind.IN_RANGE -> extras.InRange
        else -> extras.Day
    }
    val text = when (day.kind) {
        ReportRangeDayKind.START, ReportRangeDayKind.END -> Color.White
        ReportRangeDayKind.IN_RANGE -> extras.InRangeText
        ReportRangeDayKind.FRIDAY -> extras.Friday
        else -> extras.DayText
    }
    // `rounded-none` درون بازه؛ شروع/پایان `scale-105`.
    val radius = if (day.kind == ReportRangeDayKind.IN_RANGE) 0.dp else 15.dp
    Box(
        Modifier
            .fillMaxSize()
            .then(if (edge) Modifier.graphicsLayer(scaleX = 1.05f, scaleY = 1.05f) else Modifier)
            .box(bg, null, radius)
            .tap(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // در WebView span رقم ۱۸px است و ۰٫۴۵ بالای مرکز خانه می‌نشیند.
            WebText(Numbers.toPersianDigits(day.day.toString()), 11.25f, text, extras.DayWeight, lineHeight = 15f, mono = true, modifier = Modifier.offset(y = (-0.5).dp))
            if (day.todayDot) {
                Spacer(Modifier.height(1.dp))
                Box(Modifier.size(4.dp).clip(CircleShape).background(extras.TodayDot))
            }
        }
    }
}

/** میانبر `px-2.5 py-1 rounded-lg` با حاشیهٔ ۱px، ۱۰/۷۰۰. */
@Composable
private fun Chip(label: String, extras: ReportsExtrasPalette, onClick: () -> Unit) {
    Box(Modifier.box(extras.ChipBg, extras.ChipBorder, 7.5.dp).tap(onClick).padding(horizontal = 9.375.dp + 1.dp, vertical = 3.75.dp + 1.dp)) {
        WebText(label, 10f, extras.ChipText, FontWeight.Bold, lineHeight = 15f)
    }
}
