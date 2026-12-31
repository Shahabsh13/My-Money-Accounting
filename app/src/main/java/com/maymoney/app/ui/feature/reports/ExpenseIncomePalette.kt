package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌های «گزارش هزینه و درآمد» (`V9`، بند 9-4) در دو تم، از جفت computed style تیره/روشن مرجع‌های
 * `docs/references/item9/reports-pnl{,-full,-categories,-resources}-{dark,light}` (oklab/oklch به sRGB تبدیل شده‌اند؛ لایهٔ روشن
 * 901 برای هر متن رنگ کنتراست جدا می‌سازد، این‌جا نزدیک‌ترین رنگ هر گروه). [inherit] وزن متن‌هایی است که کلاس وزن ندارند: در
 * تم روشن ۵۰۰. بخش‌های بی‌مرجع (حباب ستون، برگهٔ ماه، تفکیک تفصیلی، نشان ⚠) از نزدیک‌ترین توکن‌های همین صفحه رنگ گرفته‌اند.
 * سازندهٔ تک‌پارامتری (درس 9-3: سازندهٔ پرپارامتر از سقف ۲۵۵ slot JVM می‌گذرد).
 */
class ExpenseIncomePalette private constructor(private val light: Boolean) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = light

    private fun c(dark: Color, light: Color) = if (this.light) light else dark

    val inherit: FontWeight? = if (light) FontWeight.Medium else null

    fun w(parent: FontWeight): FontWeight = inherit ?: parent

    // قاب
    val Page: Color = c(Color(0xFF0B111A), Color(0xFFDFE8EE))
    val Line: Color = c(Color(0xFF39414D), Color(0xFFC8D5DE))
    val CardLine: Color = c(Color(0xFF3F4A57), Color(0xFFC8D5DE))
    val Box850: Color = c(Color(0xFF20242B), Color(0xFFE6EDF1))
    val Box800: Color = c(Color(0xFF252A32), Color(0xFFE1E8ED))
    val Box800Border: Color = c(Color(0xFF46515F), Color(0xFFC8D5DE))
    val Box900: Color = c(Color(0xFF181B20), Color(0xFFEEF3F6))
    val ButtonBg: Color = c(Color(0xFF252A32), Color(0xFFE6EDF1))
    val NavBg: Color = c(Color(0xFF252A32), Color(0xFFEEF3F6))
    val Active: Color = c(Color(0xFF2C323B), Color(0xFFD5E0E6))
    val Title: Color = c(Color(0xFFF8FAFC), Color(0xFF26343E))
    val ButtonText: Color = c(Color(0xFFCBD5E1), Color(0xFF475569))
    val TabText: Color = c(Color(0xFF94A3B8), Color(0xFF414F63))
    val TabIcon: Color = c(Color(0xFF94A3B8), Color(0xFF475569))
    val Muted: Color = c(Color(0xFF94A3B8), Color(0xFF475569))
    val Muted500: Color = c(Color(0xFF64748B), Color(0xFF455060))
    val Head: Color = c(Color(0xFFE5E7EB), Color(0xFF475569))
    val HeadSpan: Color = c(Color(0xFFE5E7EB), Color(0xFF3F4C60))

    // رنگ‌های معنایی
    val Emerald: Color = c(Color(0xFF00D492), Color(0xFF007B40))
    val EmeraldText: Color = c(Color(0xFF00D492), Color(0xFF065337))
    val Rose: Color = c(Color(0xFFFF637E), Color(0xFFC91C36))
    val RoseText: Color = c(Color(0xFFFF637E), Color(0xFF911B32))
    val Sky: Color = c(Color(0xFF00BCFF), Color(0xFF2E6786))
    val SkyText: Color = c(Color(0xFF00BCFF), Color(0xFF254F6A))
    val Cyan: Color = Color(0xFF00D3F2)
    val Amber: Color = c(Color(0xFFFFB900), Color(0xFF986F14))
    val Purple: Color = c(Color(0xFFC27AFF), Color(0xFF5C4777))
    val PurpleStrong: Color = c(Color(0xFFDAB2FF), Color(0xFF5C4777))
    val Plain: Color = c(Color(0xFFCBD5E1), Color(0xFF475569))

    // نمودار ۳ ماهه
    val ChartBox: Color = c(Color(0xFF181B20), Color(0xFFEEF3F6))
    val ChartBottom: Color = c(Color(0xFF596575), Color(0xFFC8D5DE))
    val GridLine: Color = c(Color(0xFF39414D), Color(0xFFC8D5DE))
    val SideIncome: Color = c(Color(0xB300BC7D), Color(0xFFE3F1EB))
    val SideExpense: Color = c(Color(0xB3FF2056), Color(0xFFF7E8E9))
    val CenterIncome: Color = c(Color(0xFF00BC7D), Color(0xFF2B8A73))
    val CenterExpense: Color = c(Color(0xFFFF2056), Color(0xFFC75C6C))
    val LegendIncome: Color = c(Color(0xFF00BC7D), Color(0xFF2B8A73))
    val LegendExpense: Color = c(Color(0xFFFF2056), Color(0xFFC75C6C))
    val SideLabel: Color = c(Color(0xFF94A3B8), Color(0xFF475569))
    val CenterBox: Color = c(Color(0xFF252A32), Color(0xFFE1E8ED))
    val BubbleBg: Color = c(Color(0xF20C0A09), Color(0xF2FFFFFF))
    val BubbleIncomeBorder: Color = c(Color(0x6600BC7D), Color(0xFF86BFA8))
    val BubbleExpenseBorder: Color = c(Color(0x66FF2056), Color(0xFFE2B4BA))
    val BubbleIncomeBadge: Color = c(Color(0x3300BC7D), Color(0xFFDCEFE7))
    val BubbleExpenseBadge: Color = c(Color(0x33FF2056), Color(0xFFF7E8E9))
    val BubbleIncomeHot: Color = c(Color(0x80002C22), Color(0xFFDCEFE7))
    val BubbleExpenseHot: Color = c(Color(0x804D0218), Color(0xFFF7E8E9))
    val EmeraldSoft: Color = c(Color(0xFF5EE9B5), Color(0xFF167257))
    val RoseSoft: Color = c(Color(0xFFFFA1AD), Color(0xFF813041))

    // روزها
    val DayDot: Color = c(Color(0xFF34D399), Color(0xFF228C6B))
    val DayDate: Color = c(Color(0xFFB9CBD4), Color(0xFF526875))
    val RowBg: Color = c(Color(0xFF20242B), Color(0xFFEEF3F6))
    val RowTitle: Color = c(Color(0xFFE5E7EB), Color(0xFF475569))
    val RowIconBg: Color = c(Color(0xFF252A32), Color(0xFFE1E8ED))
    val RowIconText: Color = c(Color(0xFFF8FAFC), Color(0xFF1E293B))
    val RowRose: Color = c(Color(0xFFFF637E), Color(0xFF9B1B33))
    val RowEmerald: Color = c(Color(0xFF00D492), Color(0xFF055D39))
    val ReversalBg: Color = c(Color(0x33461901), Color(0x33461901))
    val ReversalBorder: Color = c(Color(0x4DFFB900), Color(0xFFFDE68A))
    val ReversalTitle: Color = c(Color(0xFFFFD230), Color(0xFF614C1D))
    val ReversalAmount: Color = c(Color(0xFFFFB900), Color(0xFF614C1D))
    val ReversedBg: Color = c(Color(0x1A4D0218), Color(0x1A4D0218))
    val ReversedBorder: Color = c(Color(0x40FF2056), Color(0xFFFECDD3))
    val Struck: Color = c(Color(0xFF94A3B8), Color(0xFF475569))
    val BadgeBg: Color = c(Color(0x33FF2056), Color(0xFFF7E8E9))
    val BadgeBorder: Color = c(Color(0x4DFF2056), Color(0xFFE2B4BA))
    val BadgeText: Color = c(Color(0xFFFFA1AD), Color(0xFF813041))
    val EmptyIcon: Color = c(Color(0xFF57534E), Color(0xFF94A3B8))

    // دسته‌ها
    val ChipExpenseBg: Color = c(Color(0x33FF2056), Color(0xFFF7E8E9))
    val ChipExpenseBorder: Color = c(Color(0x4DFF2056), Color(0xFFE2B4BA))
    val ChipExpenseText: Color = c(Color(0xFFFFA1AD), Color(0xFF813041))
    val ChipExpenseIcon: Color = c(Color(0xFFFFA1AD), Color(0xFFB23A4B))
    val ChipIncomeBg: Color = c(Color(0x3300BC7D), Color(0xFFDCEFE7))
    val ChipIncomeBorder: Color = c(Color(0x4D00BC7D), Color(0xFF86BFA8))
    val ChipIncomeText: Color = c(Color(0xFF5EE9B5), Color(0xFF065337))
    val ChipText: Color = c(Color(0xFF94A3B8), Color(0xFF414F63))
    val ChipIcon: Color = c(Color(0xFF94A3B8), Color(0xFF475569))
    val HintText: Color = c(Color(0xFF94A3B8), Color(0xFF445266))
    val DrillBg: Color = c(Color(0x4D3C0366), Color(0xFFF3E8FF))
    val DrillBorder: Color = c(Color(0x4DAD46FF), Color(0xFFD8B4FE))
    val DrillButton: Color = c(Color(0x33AD46FF), Color(0xFFEDE0FB))
    val LegendBg: Color = c(Color(0xFF252A32), Color(0xFFEEF3F6))
    val LegendName: Color = c(Color(0xFFE5E7EB), Color(0xFF475569))
    val LegendAmount: Color = c(Color(0xFFF8FAFC), Color(0xFF26343E))
    val Hole: Color = c(Color(0xFF181B20), Color(0xFFEEF3F6))
    val CenterValue: Color = c(Color(0xFFE5E7EB), Color(0xFF475569))
    val ListBg: Color = c(Color(0xFF252A32), Color(0xFFEEF3F6))
    val RankBg: Color = c(Color(0xFF252A32), Color(0xFFF1F5F9))
    val ListName: Color = c(Color(0xFFF8FAFC), Color(0xFF26343E))
    val ListAmount: Color = c(Color(0xFFCBD5E1), Color(0xFF475569))
    val Track: Color = c(Color(0xFF252A32), Color(0xFFE1E8ED))

    // منابع مالی
    val LogoBg: Color = c(Color(0xFFFFFFFF), Color(0xFFE2E8F0))
    val LogoBorder: Color = c(Color(0xFF39414D), Color(0xFFC8D5DE))
    val CashIconBg: Color = c(Color(0x9946515F), Color(0xFFE2E8F0))
    val CashIconBorder: Color = c(Color(0x66596575), Color(0xFFC8D5DE))
    val FlowBg: Color = c(Color(0xFF181B20), Color(0xFFEEF3F6))
    val FlowBorder: Color = c(Color(0xFF39414D), Color(0xFFC8D5DE))

    // برگهٔ ماه
    val SheetScrim: Color = Color(0xB3000000)
    val SheetBg: Color = c(Color(0xFF181B20), Color(0xFFEEF3F6))
    val MonthOn: Color = c(Color(0xFF00BC7D), Color(0xFF2B8A73))
    val MonthOnText: Color = c(Color(0xFF0C0A09), Color(0xFFFFFFFF))

    companion object {
        private val DARK = ExpenseIncomePalette(false)
        private val LIGHT = ExpenseIncomePalette(true)

        fun forTheme(themeRaw: String?): ExpenseIncomePalette = if (themeRaw == "light") LIGHT else DARK
    }
}
