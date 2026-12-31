package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌های بخش‌های بند ۹-۲ «گزارش‌ها» در دو تم، از جفت computed style تیره/روشن مرجع‌های `docs/references/item9`
 * (Chromium ۳۹۳px): «ریز سرفصل» (`sq` + لایه‌های 121/139/235)، حباب ستون روزانه (122/235)، انتخابگر «بازه زمانی دلخواه» (`ul`)
 * و منوی «پیشرفته» (`B` در `aq`). رنگ‌های oklab/oklch مرجع به sRGB تبدیل شده‌اند.
 */
class ReportsExtrasPalette(
    // ریز سرفصل
    val DrillIconBox: Color, val DrillIconBorder: Color, val DrillName: Color,
    val BackBg: Color, val BackBorder: Color, val BackText: Color, val BackWeight: FontWeight, val BackChevron: Color,
    val ListCard: Color, val ListCardBorder: Color, val ListTitle: Color,
    val CountBg: Color, val CountBorder: Color, val CountText: Color,
    val ListRow: Color, val DateText: Color, val DateLine: Color,
    val RowBox: Color, val RowBoxBorder: Color,
    val MarkBg: Color, val MarkBorder: Color,
    val Bank: Color, val Amount: Color, val Arrow: Color, val ArrowWeight: FontWeight, val Description: Color,
    val InvalidBadge: Color,
    // حباب ستون
    val BubbleBg: Color, val BubbleBorderExpense: Color, val BubbleBorderIncome: Color, val BubbleLabel: Color,
    val BubbleExpense: Color, val BubbleIncome: Color, val BubbleLine: Color,
    val SelectedExpense: Color, val SelectedIncome: Color, val RingExpense: Color, val RingIncome: Color,
    // انتخابگر بازه
    val Sheet: Color, val Handle: Color, val Divider: Color,
    val StepIconBox: Color, val StepIconBorder: Color, val StepIcon: Color,
    val PickerTitle: Color, val PickerHint: Color, val PickerHintWeight: FontWeight, val CloseBg: Color, val CloseIcon: Color,
    val TabsArea: Color,
    val TabActiveBg: Color, val TabActiveBorder: Color, val TabActiveRing: Color, val TabActiveLabel: Color, val TabActiveDigit: Color,
    val TabInactiveBg: Color, val TabInactiveBorder: Color, val TabInactiveLabel: Color, val TabDate: Color, val TabDot: Color,
    val YearBg: Color, val YearBorder: Color, val YearText: Color,
    val MonthBox: Color, val MonthBorder: Color, val MonthNavBg: Color, val MonthNavIcon: Color, val MonthText: Color,
    val Weekday: Color, val WeekdayWeight: FontWeight, val Friday: Color,
    val Day: Color, val DayText: Color, val DayWeight: FontWeight, val InRange: Color, val InRangeText: Color,
    val StartDay: Color, val EndDay: Color, val TodayDot: Color,
    val ChipsBar: Color, val ChipBg: Color, val ChipBorder: Color, val ChipText: Color,
    val Footer: Color, val CancelBg: Color, val CancelText: Color, val Confirm: Color,
    // منوی پیشرفته
    val MenuCard: Color?, val MenuCardBorder: Color?, val MenuRow: Color, val MenuRowBorder: Color, val MenuRowInset: Boolean,
    val MenuIconBox: Color, val MenuTitle: Color, val MenuSubtitle: Color, val MenuSubtitleWeight: FontWeight, val MenuChevron: Color,
    val MenuIcons: List<Color>, val MenuBorders: List<Color>,
    /** N22: آلفای ته‌رنگ کاشی آیکون منو (هم‌خانوادهٔ رنگ آیکون، بی حلقه). */
    val MenuIconTintAlpha: Float,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        /** شش رنگ گرادیان `from-*` و `via-*` ردیف‌های منو (هر دو تم یکی‌اند؛ آلفا ۰٫۲ و ۰٫۱). */
        val MenuFrom = listOf(Color(0xFFAD46FF), Color(0xFFFF2056), Color(0xFFFE9A00), Color(0xFF00A6F4), Color(0xFF00BC7D), Color(0xFF00BBA7))
        val MenuVia = listOf(Color(0xFF615FFF), Color(0xFFFE9A00), Color(0xFFF0B100), Color(0xFF2B7FFF), Color(0xFF00BBA7), Color(0xFF00B8DB))

        val Dark = ReportsExtrasPalette(
            DrillIconBox = Color(0xFF252A32), DrillIconBorder = Color(0x17FFFFFF), DrillName = Color(0xFFF8FAFC),
            BackBg = Color(0xFF252A32), BackBorder = Color(0x17FFFFFF), BackText = Color(0xFFE5E7EB), BackWeight = FontWeight.Bold,
            BackChevron = Color(0xFFFFB900),
            ListCard = Color(0xFF202833), ListCardBorder = Color(0xFF364152), ListTitle = Color(0xFFF8FAFC),
            CountBg = Color(0xFF252A32), CountBorder = Color(0x17FFFFFF), CountText = Color(0xFFCBD5E1),
            ListRow = Color(0xFF252C35), DateText = Color(0xFF9BB0B9), DateLine = Color(0xFF38434C),
            RowBox = Color(0xFF252C35), RowBoxBorder = Color(0x17FFFFFF),
            MarkBg = Color(0xFFD9EEF7), MarkBorder = Color(0x7394A3B8),
            Bank = Color(0xFFEEF4F8), Amount = Color(0xFFEEF4F8), Arrow = Color(0xFF94A3B8), ArrowWeight = FontWeight.Normal,
            Description = Color(0xFFAEBDC5),
            InvalidBadge = Color(0xFFFFB900),
            BubbleBg = Color(0xFF181B20), BubbleBorderExpense = Color(0xFFF8FAFC), BubbleBorderIncome = Color(0x8000BC7D),
            BubbleLabel = Color(0xFF94A3B8), BubbleExpense = Color(0xFFFFA1AD), BubbleIncome = Color(0xFF5EE9B5), BubbleLine = Color(0xFF2C323C),
            SelectedExpense = Color(0xFFFB7185), SelectedIncome = Color(0xFF34D399), RingExpense = Color(0xFFFFA1AD), RingIncome = Color(0xFF5EE9B5),
            Sheet = Color(0xFF181B20), Handle = Color(0xFF44403B), Divider = Color(0xFF39414D),
            StepIconBox = Color(0x26AD46FF), StepIconBorder = Color(0x4DAD46FF), StepIcon = Color(0xFF93C5FD),
            PickerTitle = Color(0xFFF8FAFC), PickerHint = Color(0xFF94A3B8), PickerHintWeight = FontWeight.Normal,
            CloseBg = Color(0xFF252A32), CloseIcon = Color(0xFF94A3B8),
            TabsArea = Color(0xFF101214),
            TabActiveBg = Color(0x2E3B82F6), TabActiveBorder = Color(0xD960A5FA), TabActiveRing = Color(0x4DAD46FF), TabActiveLabel = Color(0xFF93C5FD),
            TabActiveDigit = Color(0xFF93C5FD),
            TabInactiveBg = Color(0xFF20242B), TabInactiveBorder = Color(0x17FFFFFF), TabInactiveLabel = Color(0xFF51A2FF),
            TabDate = Color(0xFFB9CBD4), TabDot = Color(0xFFC27AFF),
            YearBg = Color(0xFF252A32), YearBorder = Color(0x17FFFFFF), YearText = Color(0xFFE5E7EB),
            MonthBox = Color(0xFF20242B), MonthBorder = Color(0x17FFFFFF), MonthNavBg = Color(0xFF252A32), MonthNavIcon = Color(0xFF94A3B8),
            MonthText = Color(0xFFE5E7EB),
            Weekday = Color(0xFF94A3B8), WeekdayWeight = FontWeight.Bold, Friday = Color(0xFFFF637E),
            Day = Color(0xFF252A32), DayText = Color(0xFFE5E7EB), DayWeight = FontWeight.Bold, InRange = Color(0x33AD46FF), InRangeText = Color(0xFF93C5FD),
            StartDay = Color(0xFF2563EB), EndDay = Color(0xFF155DFC), TodayDot = Color(0xFF00D492),
            ChipsBar = Color(0xFF101214), ChipBg = Color(0xFF2C323B), ChipBorder = Color(0x17FFFFFF), ChipText = Color(0xFFCBD5E1),
            Footer = Color(0xFF181B20), CancelBg = Color(0xFF2C323B), CancelText = Color(0xFFCBD5E1), Confirm = Color(0xFF2563EB),
            MenuCard = null, MenuCardBorder = null, MenuRow = Color(0xFF19202A), MenuRowBorder = Color(0x17FFFFFF),
            MenuRowInset = true,
            MenuIconBox = Color(0xFF181B20), MenuTitle = Color(0xFFF8FAFC), MenuSubtitle = Color(0xFF94A3B8), MenuSubtitleWeight = FontWeight.Normal,
            MenuChevron = Color(0x9964748B), MenuIconTintAlpha = 0.14f,
            MenuIcons = listOf(Color(0xFFDAB2FF), Color(0xFFFFA1AD), Color(0xFFFFD230), Color(0xFF74D4FF), Color(0xFF5EE9B5), Color(0xFF46ECD5)),
            MenuBorders = MenuFrom.map { it.copy(alpha = 0.3f) },
        )

        val Light = ReportsExtrasPalette(
            DrillIconBox = Color(0xFFE1E8ED), DrillIconBorder = Color(0x1F0F2A3A), DrillName = Color(0xFF26343E),
            BackBg = Color(0xFFE6EDF1), BackBorder = Color(0x1F0F2A3A), BackText = Color(0xFF414F63), BackWeight = FontWeight.Medium,
            BackChevron = Color(0xFF986F14),
            ListCard = Color(0xFFE3EDF2), ListCardBorder = Color(0x1F0F2A3A), ListTitle = Color(0xFF26343E),
            CountBg = Color(0xFFE1E8ED), CountBorder = Color(0x1F0F2A3A), CountText = Color(0xFF475569),
            ListRow = Color.Transparent, DateText = Color(0xFF404F5D), DateLine = Color(0xFFC5D2D8),
            RowBox = Color(0xFFF8FBFD), RowBoxBorder = Color(0x1F0F2A3A),
            MarkBg = Color(0xFFE1F5FE), MarkBorder = Color(0x5994A3B8),
            Bank = Color(0xFF1B2A34), Amount = Color(0xFF1B2A34), Arrow = Color(0xFF475569), ArrowWeight = FontWeight.Medium,
            Description = Color(0xFF70818C),
            InvalidBadge = Color(0xFF986F14),
            BubbleBg = Color(0xFFEEF3F6), BubbleBorderExpense = Color(0xFF0F172A), BubbleBorderIncome = Color(0x8000BC7D),
            BubbleLabel = Color(0xFF475569), BubbleExpense = Color(0xFF9B1B33), BubbleIncome = Color(0xFF055D39), BubbleLine = Color(0xFFD7E1E8),
            SelectedExpense = Color(0xFFC84F61), SelectedIncome = Color(0xFF228C6B), RingExpense = Color(0xFFFFA1AD), RingIncome = Color(0xFF5EE9B5),
            Sheet = Color(0xFFEEF3F6), Handle = Color(0xFFF8FAFC), Divider = Color(0xFFC8D5DE),
            StepIconBox = Color(0xFFEEEAF4), StepIconBorder = Color(0xFFC9BADB), StepIcon = Color(0xFF93C5FD),
            PickerTitle = Color(0xFF26343E), PickerHint = Color(0xFF475569), PickerHintWeight = FontWeight.Medium,
            CloseBg = Color(0xFFF1F5F9), CloseIcon = Color(0xFF475569),
            TabsArea = Color(0xFFF1F5F9),
            TabActiveBg = Color(0x2E3B82F6), TabActiveBorder = Color(0xD960A5FA), TabActiveRing = Color(0x4DAD46FF), TabActiveLabel = Color(0xFF93C5FD),
            TabActiveDigit = Color(0xFF3D5474),
            TabInactiveBg = Color(0xFFE6EDF1), TabInactiveBorder = Color(0x1F0F2A3A), TabInactiveLabel = Color(0xFF284F7D),
            TabDate = Color(0xFF526875), TabDot = Color(0xFFC27AFF),
            YearBg = Color(0xFFE1E8ED), YearBorder = Color(0x1F0F2A3A), YearText = Color(0xFF475569),
            MonthBox = Color(0xFFE6EDF1), MonthBorder = Color(0x1F0F2A3A), MonthNavBg = Color(0xFFF1F5F9), MonthNavIcon = Color(0xFF475569),
            MonthText = Color(0xFF475569),
            Weekday = Color(0xFF445266), WeekdayWeight = FontWeight.Medium, Friday = Color(0xFF9B1B33),
            Day = Color(0xFFF1F5F9), DayText = Color(0xFF445266), DayWeight = FontWeight.Medium, InRange = Color(0xFFEEEAF4), InRangeText = Color(0xFF374B69),
            StartDay = Color(0xFF2563EB), EndDay = Color(0xFF155DFC), TodayDot = Color(0xFF167257),
            ChipsBar = Color(0xFFF1F5F9), ChipBg = Color(0xFFE1E8ED), ChipBorder = Color(0x1F0F2A3A), ChipText = Color(0xFF475569),
            Footer = Color(0xFFEEF3F6), CancelBg = Color(0xFFE1E8ED), CancelText = Color(0xFF475569), Confirm = Color(0xFF2563EB),
            MenuCard = null, MenuCardBorder = null, MenuRow = Color(0xFFF8FBFD), MenuRowBorder = Color(0x1F0F2A3A), MenuRowInset = false,
            MenuIconBox = Color(0xFFEEF3F6), MenuTitle = Color(0xFF26343E), MenuSubtitle = Color(0xFF475569), MenuSubtitleWeight = FontWeight.Medium,
            MenuChevron = Color(0x99475569), MenuIconTintAlpha = 0.12f,
            MenuIcons = listOf(Color(0xFF695085), Color(0xFFC91C36), Color(0xFF986F14), Color(0xFF2E6786), Color(0xFF007B40), Color(0xFF2A6E68)),
            MenuBorders = listOf(Color(0xFFDDD6FE), Color(0xFFFECDD3), Color(0xFFFDE68A), Color(0xFFBAE6FD), Color(0xFFA7F3D0), Color(0x4D00BBA7)),
        )

        /** قاعدهٔ `pg`: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): ReportsExtrasPalette = if (raw == "light") Light else Dark
    }
}
