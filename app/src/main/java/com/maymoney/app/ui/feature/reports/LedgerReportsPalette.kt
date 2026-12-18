package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های «گزارش مانده ها» (`tU`) و «گزارش صورتحساب» (`mS`، بند 9-5) در دو تم، از computed style مرجع‌های
 * `docs/references/item9/reports-{balances,statement,statement-empty}-{dark,light}` (oklab/oklch به sRGB). بخش‌های بی‌مرجع (فهرست
 * سرفصل، ریز اسناد، برگه‌ها) از نزدیک‌ترین رنگ همان نقش. سازندهٔ تک‌پارامتری (درس 9-3: سقف ۲۵۵ slot).
 */
class LedgerReportsPalette private constructor(private val light: Boolean) {
    private fun c(dark: Color, light: Color) = if (this.light) light else dark

    val Page: Color = c(Color(0xFF0B111A), Color(0xFFDFE8EE))
    val HeaderStart: Color = Color(0xFF1C398E)
    val HeaderMid: Color = Color(0xFF024A70)
    val HeaderEnd: Color = Color(0xFF162456)
    val HeaderBorder: Color = Color(0x8000598A)
    val HeaderButton: Color = Color(0x1AFFFFFF)
    val White: Color = Color.White
    val SkyLight: Color = Color(0xFFBAE6FD)
    val Card: Color = c(Color(0xFF252A32), Color(0xFFE6EDF1))
    val CardBorder: Color = c(Color(0xFF46515F), Color(0xFFC8D5DE))
    val Line: Color = c(Color(0xFF39414D), Color(0xFFC8D5DE))
    val Box850: Color = c(Color(0xFF20242B), Color(0xFFE6EDF1))
    val Box900: Color = c(Color(0xFF181B20), Color(0xFFEEF3F6))
    val Button: Color = c(Color(0xFF2C323B), Color(0xFFE1E8ED))
    val Title: Color = c(Color(0xFFF8FAFC), Color(0xFF26343E))
    val Text200: Color = c(Color(0xFFE5E7EB), Color(0xFF334155))
    val Text300: Color = c(Color(0xFFCBD5E1), Color(0xFF475569))
    val Muted: Color = c(Color(0xFF94A3B8), Color(0xFF475569))
    val Muted500: Color = c(Color(0xFF64748B), Color(0xFF64748B))
    val CodeBg: Color = c(Color(0xFF252A32), Color(0xFFF1F5F9))
    val CodeBorder: Color = c(Color(0xFF3F4A57), Color(0xFFE2E8F0))
    val BottomBar: Color = c(Color(0xFF101214), Color(0xFFF1F5F9))

    val Rose: Color = c(Color(0xFFFF637E), Color(0xFF911B32))
    val RoseIcon: Color = c(Color(0xFFFF637E), Color(0xFFC91C36))
    val RoseBg: Color = c(Color(0x1AFF2056), Color(0xFFF7E8E9))
    val RoseBorder: Color = c(Color(0x33FF2056), Color(0xFFE2B4BA))
    val Emerald: Color = c(Color(0xFF00D492), Color(0xFF055838))
    val EmeraldIcon: Color = c(Color(0xFF00D492), Color(0xFF007B40))
    val EmeraldBg: Color = c(Color(0x1A00BC7D), Color(0xFFE3F1EB))
    val EmeraldBorder: Color = c(Color(0x3300BC7D), Color(0xFF9BCFBA))
    val Sky: Color = c(Color(0xFF00BCFF), Color(0xFF254F6A))
    val SkyIcon: Color = c(Color(0xFF00BCFF), Color(0xFF2E6786))
    val SkyBg: Color = c(Color(0x1A00A6F4), Color(0xFFE8F1F6))
    val SkyBorder: Color = c(Color(0x3300A6F4), Color(0xFFB6CCD9))
    val Amber: Color = c(Color(0xFFFFB900), Color(0xFF986F14))
    val AmberBg: Color = c(Color(0x1AFE9A00), Color(0xFFF5EFE0))
    val AmberBorder: Color = c(Color(0x33FE9A00), Color(0xFFD9C28C))
    val Purple: Color = c(Color(0xFFC27AFF), Color(0xFF695085))
    val PurpleBg: Color = c(Color(0x1AAD46FF), Color(0xFFEEEAF4))
    val PurpleBorder: Color = c(Color(0x33AD46FF), Color(0xFFC9BADB))
    val Orange: Color = c(Color(0xFFFF8904), Color(0xFF6A4425))
    val OrangeIcon: Color = c(Color(0xFFFF8904), Color(0xFF9B5C22))
    val OrangeBg: Color = c(Color(0x1AFF6900), Color(0xFFF8EEE6))
    val OrangeBorder: Color = c(Color(0x33FF6900), Color(0xFFE0C2A7))
    val Teal: Color = c(Color(0xFF00D5BE), Color(0xFF225455))
    val TealIcon: Color = c(Color(0xFF00D5BE), Color(0xFF2A6E68))
    val TealBg: Color = c(Color(0x1A00BBA7), Color(0xFFE6F1F0))
    val TealBorder: Color = c(Color(0x3300BBA7), Color(0xFFB2D4D0))

    // صورتحساب
    val ChipActive: Color = c(Color(0xFF009966), Color(0xFF0F7A55))
    val ChipActiveBorder: Color = c(Color(0xFF00BC7D), Color(0xFF0F7A55))
    val ColumnsBg: Color = c(Color(0xFF1D2A34), Color(0xFFE3ECF1))
    val ColumnsBorder: Color = c(Color(0xFF3D5662), Color(0xFFB8CCD6))
    val ColumnsText: Color = c(Color(0xFFD5E3E7), Color(0xFF3B5563))
    val RowStart: Color = c(Color(0xFF1D2C36), Color(0xFFF2F6F8))
    val RowEnd: Color = c(Color(0xFF253943), Color(0xFFE7EEF2))
    val RowBorder: Color = c(Color(0xFF607B88), Color(0xFFB8CCD6))
    val RowDate: Color = c(Color(0xFFB9CBD4), Color(0xFF526875))
    val PartyBg: Color = c(Color(0xFF253943), Color(0xFFE1E8ED))
    val PartyBorder: Color = c(Color(0xFF4A626D), Color(0xFFC8D5DE))
    val PartyName: Color = c(Color(0xFFEDF5F7), Color(0xFF26343E))
    val Opening: Color = c(Color(0x330C4A6E), Color(0xFFE8F1F6))
    val OpeningBorder: Color = c(Color(0x4000A6F4), Color(0xFFB6CCD9))
    val Violet: Color = c(Color(0xFF9810FA), Color(0xFF7E22CE))
    val VioletSoft: Color = c(Color(0x33AD46FF), Color(0xFFEEEAF4))

    companion object {
        private val DARK = LedgerReportsPalette(false)
        private val LIGHT = LedgerReportsPalette(true)

        fun forTheme(themeRaw: String?): LedgerReportsPalette = if (themeRaw == "light") LIGHT else DARK
    }
}
