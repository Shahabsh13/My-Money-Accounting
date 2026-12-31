package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌ها و وزن‌های صفحهٔ سادهٔ «گزارش‌ها» (`rq`) در دو تم، از جفت computed style تیره/روشن همان DOM WebView
 * (Chromium ۳۹۳px؛ روشن با `hesabno:theme = "light"` و اسکریپت 901). مقادیر «تخمینی» در ممیزی ۵h-2 فهرست شده‌اند.
 */
class ReportsPalette(
    val Page: Color,
    val Title: Color,
    val ModeBox: Color, val ModeBoxBorder: Color,
    val SimpleBg: Color, val SimpleBorder: Color, val SimpleText: Color,
    val AdvancedBg: Color, val AdvancedBorder: Color, val AdvancedText: Color,
    val ModeWeight: FontWeight,
    val NavButton: Color, val NavButtonBorder: Color, val NavIcon: Color,
    val PeriodButton: Color, val PeriodBorder: Color, val PeriodText: Color, val PeriodChevron: Color,
    val ExpenseActiveBg: Color, val ExpenseActiveBorder: Color, val ExpenseActiveRing: Color, val ExpenseActiveText: Color, val ExpenseActiveIcon: Color,
    val IncomeActiveBg: Color, val IncomeActiveBorder: Color, val IncomeActiveRing: Color, val IncomeActiveText: Color, val IncomeActiveIcon: Color,
    val TabBg: Color, val TabBorder: Color, val TabText: Color, val TabIcon: Color,
    val TabWeight: FontWeight,
    val ShareTrack: Color, val ShareExpense: Color, val ShareIncome: Color,
    val Caption: Color, val CaptionDigits: Color,
    val Value: Color,
    val DiffText: Color, val DiffWeight: FontWeight,
    val Amber: Color, val Emerald: Color, val Rose: Color,
    val AmberIcon: Color, val EmeraldIcon: Color, val NeutralIcon: Color,
    val AverageAmount: Color,
    val Card: Color, val CardBorder: Color,
    val CompareSide: Color, val CompareSideRing: Color,
    val CompareExpense: Color, val CompareIncome: Color, val CompareRing: Color,
    val AxisSide: Color, val AxisCenter: Color, val AxisDaily: Color, val AxisDailyMuted: Color,
    val DayExpense: Color, val DayIncome: Color, val DayDot: Color,
    val ToggleBox: Color, val ToggleBorder: Color, val ToggleActive: Color, val ToggleActiveText: Color,
    val ToggleText: Color, val ToggleWeight: FontWeight,
    val BreakdownTitle: Color,
    val ViewBox: Color, val ViewBoxBorder: Color, val ViewActive: Color, val ViewActiveIcon: Color, val ViewIcon: Color,
    val Row: Color, val RowDivider: Color, val RowDividerOnTop: Boolean,
    val RowName: Color, val RowAmount: Color, val RowChevron: Color,
    val Badge: Color, val BadgeBorder: Color, val BadgeText: Color,
    val Empty: Color, val EmptyBorder: Color, val EmptyText: Color,
    val Sheet: Color, val SheetBorder: Color, val SheetText: Color, val SheetOption: Color, val SheetOptionBorder: Color,
    val SheetOptionText: Color, val SheetSelected: Color, val SheetSelectedBorder: Color, val SheetSelectedText: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = ReportsPalette(
            Page = Color(0xFF0B111A), Title = Color(0xFFF8FAFC),
            ModeBox = Color(0xFF202833), ModeBoxBorder = Color(0x17FFFFFF),
            SimpleBg = Color(0xFFF5C453), SimpleBorder = Color(0xFFD29B2D), SimpleText = Color(0xFF3F2B00),
            AdvancedBg = Color(0xFF252C35), AdvancedBorder = Color(0x17FFFFFF), AdvancedText = Color(0xFF94A3B8),
            ModeWeight = FontWeight.Bold,
            NavButton = Color(0xFF2C323B), NavButtonBorder = Color(0x17FFFFFF), NavIcon = Color(0xFFCBD5E1),
            PeriodButton = Color(0xFF252A32), PeriodBorder = Color(0x17FFFFFF), PeriodText = Color(0xFFF8FAFC), PeriodChevron = Color(0xFF94A3B8),
            // bg-rose-500/15 روی زمینهٔ صفحه؛ حاشیه و حلقهٔ ۱px به رنگ متن (CSS اپ متن فعال را سفید می‌کند).
            ExpenseActiveBg = Color(0x26FF2056), ExpenseActiveBorder = Color(0xFFF8FAFC), ExpenseActiveRing = Color(0xFFF8FAFC),
            ExpenseActiveText = Color(0xFFF8FAFC), ExpenseActiveIcon = Color(0xFFF8FAFC),
            IncomeActiveBg = Color(0x2600BC7D), IncomeActiveBorder = Color(0xFF009966), IncomeActiveRing = Color(0xFF009966),
            IncomeActiveText = Color(0xFF009966), IncomeActiveIcon = Color(0xFF00BC7D),
            TabBg = Color(0xFF252A32), TabBorder = Color(0x17FFFFFF), TabText = Color(0xFF94A3B8), TabIcon = Color(0xFF64748B),
            TabWeight = FontWeight.Bold,
            ShareTrack = Color(0xFF3B4652), ShareExpense = Color(0xFFFB7185), ShareIncome = Color(0xFF34D399),
            Caption = Color(0xFF94A3B8), CaptionDigits = Color(0xFF94A3B8),
            Value = Color(0xFFF8FAFC),
            DiffText = Color(0xFF94A3B8), DiffWeight = FontWeight.Normal,
            Amber = Color(0xFFFFB900), Emerald = Color(0xFF00D492), Rose = Color(0xFFFF637E),
            AmberIcon = Color(0xFFFFB900), EmeraldIcon = Color(0xFF00D492), NeutralIcon = Color(0xFF94A3B8),
            AverageAmount = Color(0xFFE5E7EB),
            Card = Color(0xFF20242B), CardBorder = Color(0x17FFFFFF),
            CompareSide = Color(0xFF536371), CompareSideRing = Color(0x33C6D4DF),
            CompareExpense = Color(0xFFFB7185), CompareIncome = Color(0xFF34D399), CompareRing = Color(0xFFF8FAFC),
            AxisSide = Color(0xFF94A3B8), AxisCenter = Color(0xFFF8FAFC), AxisDaily = Color(0xFFCBD5E1), AxisDailyMuted = Color(0xFF94A3B8),
            DayExpense = Color(0xFFFB7185), DayIncome = Color(0xFF34D399), DayDot = Color(0x8044403B),
            ToggleBox = Color(0xFF181B20), ToggleBorder = Color(0x17FFFFFF), ToggleActive = Color(0xFF252A32), ToggleActiveText = Color(0xFFF8FAFC),
            ToggleText = Color(0xFF94A3B8), ToggleWeight = FontWeight.Bold,
            BreakdownTitle = Color(0xFFF8FAFC),
            ViewBox = Color(0xFF252A32), ViewBoxBorder = Color(0x17FFFFFF), ViewActive = Color(0xFF44403B), ViewActiveIcon = Color(0xFFF8FAFC),
            ViewIcon = Color(0xFF94A3B8),
            Row = Color(0xFF252A32), RowDivider = Color(0xB3292524), RowDividerOnTop = false,
            RowName = Color(0xFFF8FAFC), RowAmount = Color(0xFFF8FAFC), RowChevron = Color(0xFF94A3B8),
            Badge = Color(0xFF252A32), BadgeBorder = Color(0x17FFFFFF), BadgeText = Color(0xFFCBD5E1),
            Empty = Color(0xFF252A32), EmptyBorder = Color(0x17FFFFFF), EmptyText = Color(0xFF94A3B8),
            Sheet = Color(0xFF181B20), SheetBorder = Color(0x17FFFFFF), SheetText = Color(0xFFF8FAFC), SheetOption = Color(0xFF20242B),
            SheetOptionBorder = Color(0x17FFFFFF), SheetOptionText = Color(0xFFCBD5E1),
            SheetSelected = Color(0x26FE9A00), SheetSelectedBorder = Color(0x80FE9A00), SheetSelectedText = Color(0xFFFFD230),
        )

        val Light = ReportsPalette(
            Page = Color(0xFFDFE8EE), Title = Color(0xFF26343E),
            ModeBox = Color(0xFFE1E8ED), ModeBoxBorder = Color(0x1F0F2A3A),
            SimpleBg = Color(0xFFF5C453), SimpleBorder = Color(0xFFC18F2D), SimpleText = Color(0xFF4A3504),
            AdvancedBg = Color(0xFFF8FBFD), AdvancedBorder = Color(0xFFC3D2DB), AdvancedText = Color(0xFF475569),
            ModeWeight = FontWeight.Medium,
            NavButton = Color(0xFFE1E8ED), NavButtonBorder = Color(0x1F0F2A3A), NavIcon = Color(0xFF475569),
            PeriodButton = Color(0xFFE1E8ED), PeriodBorder = Color(0x1F0F2A3A), PeriodText = Color(0xFF26343E), PeriodChevron = Color(0xFF475569),
            ExpenseActiveBg = Color(0xFFF7E8E9), ExpenseActiveBorder = Color(0xFFE2B4BA), ExpenseActiveRing = Color(0xFFB23A4B),
            ExpenseActiveText = Color(0xFF813041), ExpenseActiveIcon = Color(0xFFB23A4B),
            IncomeActiveBg = Color(0xFFE3F1EB), IncomeActiveBorder = Color(0xFF9BCFBA), IncomeActiveRing = Color(0xFF167257),
            IncomeActiveText = Color(0xFF14574A), IncomeActiveIcon = Color(0xFF00BC7D),
            TabBg = Color(0xFFE6EDF1), TabBorder = Color(0x1F0F2A3A), TabText = Color(0xFF414F63), TabIcon = Color(0xFF8796A3),
            TabWeight = FontWeight.Medium,
            ShareTrack = Color(0xFFC5D3DC), ShareExpense = Color(0xFFC84F61), ShareIncome = Color(0xFF228C6B),
            Caption = Color(0xFF475569), CaptionDigits = Color(0xFF3F4C60),
            Value = Color(0xFF26343E),
            DiffText = Color(0xFF3F4C60), DiffWeight = FontWeight.Medium,
            Amber = Color(0xFF5A471E), Emerald = Color(0xFF065337), Rose = Color(0xFF9F1239),
            AmberIcon = Color(0xFF986F14), EmeraldIcon = Color(0xFF167257), NeutralIcon = Color(0xFF475569),
            AverageAmount = Color(0xFF475569),
            Card = Color(0xFFE6EDF1), CardBorder = Color(0x1F0F2A3A),
            CompareSide = Color(0xFFB5C3CD), CompareSideRing = Color(0x4749606F),
            CompareExpense = Color(0xFFD95D6C), CompareIncome = Color(0xFF2B9975), CompareRing = Color(0xFF26343E),
            AxisSide = Color(0xFF475569), AxisCenter = Color(0xFF26343E), AxisDaily = Color(0xFF414F63), AxisDailyMuted = Color(0xFF475569),
            DayExpense = Color(0xFFD95D6C), DayIncome = Color(0xFF2B9975), DayDot = Color(0x8044403B),
            ToggleBox = Color(0xFFEEF3F6), ToggleBorder = Color(0x1F0F2A3A), ToggleActive = Color(0xFFE1E8ED), ToggleActiveText = Color(0xFF26343E),
            ToggleText = Color(0xFF445266), ToggleWeight = FontWeight.Medium,
            BreakdownTitle = Color(0xFF26343E),
            ViewBox = Color(0xFFE1E8ED), ViewBoxBorder = Color(0x1F0F2A3A), ViewActive = Color(0xFF0F172A), ViewActiveIcon = Color(0xFFFFFFFF),
            ViewIcon = Color(0xFF475569),
            Row = Color(0xFFE1E8ED), RowDivider = Color(0xFFD5E0EA), RowDividerOnTop = true,
            RowName = Color(0xFF26343E), RowAmount = Color(0xFF26343E), RowChevron = Color(0xFF475569),
            Badge = Color(0xFFE1E8ED), BadgeBorder = Color(0x1F0F2A3A), BadgeText = Color(0xFF475569),
            Empty = Color(0xFFE1E8ED), EmptyBorder = Color(0x1F0F2A3A), EmptyText = Color(0xFF475569),
            Sheet = Color(0xFFEEF3F6), SheetBorder = Color(0x1F0F2A3A), SheetText = Color(0xFF26343E), SheetOption = Color(0xFFE6EDF1),
            SheetOptionBorder = Color(0x1F0F2A3A), SheetOptionText = Color(0xFF475569),
            SheetSelected = Color(0xFFFBF1DA), SheetSelectedBorder = Color(0xFFE0B65A), SheetSelectedText = Color(0xFF5A471E),
        )

        /** قاعدهٔ `pg`: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): ReportsPalette = if (raw == "light") Light else Dark
    }
}
