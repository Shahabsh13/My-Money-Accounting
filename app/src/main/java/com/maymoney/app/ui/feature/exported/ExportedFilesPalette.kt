package com.maymoney.app.ui.feature.exported

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌های «فایل‌های خروجی و بایگانی گزارش‌ها» (بند ۷-۲، `yq`) و نمایشگر/لایهٔ پاک‌سازی آن در دو تم، از computed style DOM
 * WebView (Chromium موبایل ۳۹۳×۸۷۳، مرجع `work/ref-item7`، `exported-*.txt`؛ oklch/oklab به sRGB). [Normal] وزن متن معمولی
 * (تم روشن ۵۰۰). رنگ‌های گزارش HTML سفید ([Report*]) همان CSS درون `contentHtml` (`W$`) است و در هر دو تم یکی است.
 */
class ExportedFilesPalette(
    val Main: Color,
    val Header: Color,
    val Line: Color,
    val Normal: FontWeight,
    val BackBg: Color,
    val BackBorder: Color,
    val BackIcon: Color,
    val Title: Color,
    val TitleIcon: Color,
    val PurpleBg: Color,
    val PurpleBorder: Color,
    val PurpleIcon: Color,
    val RoseBg: Color,
    val RoseBorder: Color,
    val RoseIcon: Color,
    val GroupBg: Color,
    val GroupBorder: Color,
    val TabActive: Color,
    val TabInactive: Color,
    val InputBg: Color,
    val InputBorder: Color,
    val InputText: Color,
    val InputIcon: Color,
    val InfoBg: Color,
    val InfoBorder: Color,
    val InfoText: Color,
    val InfoCount: Color,
    val CardBg: Color,
    val CardBorder: Color,
    val CardTitle: Color,
    val Meta: Color,
    val Divider: Color,
    val TilePdfBg: Color,
    val TilePdfBorder: Color,
    val TileExcelBg: Color,
    val TileExcelBorder: Color,
    val Excel: Color,
    val BadgePdfText: Color,
    val BadgePdfBg: Color,
    val BadgePdfBorder: Color,
    val BadgeExcelText: Color,
    val BadgeExcelBg: Color,
    val BadgeExcelBorder: Color,
    val BadgeJsonText: Color,
    val BadgeJsonBg: Color,
    val BadgeJsonBorder: Color,
    val ViewBg: Color,
    val ViewBorder: Color,
    val ViewText: Color,
    val SaveBg: Color,
    val SaveText: Color,
    val TrashBg: Color,
    val TrashBorder: Color,
    val TrashIcon: Color,
    val EmptyBg: Color,
    val EmptyBorder: Color,
    val EmptyIcon: Color,
    val EmptyTitle: Color,
    val EmptyText: Color,
    val Window: Color,
    val SubText: Color,
    val SaveFileBg: Color,
    val CloseBg: Color,
    val CloseIcon: Color,
    val SummaryBg: Color,
    val SummaryBorder: Color,
    val SummaryLabel: Color,
    val SummaryValue: Color,
    val TableBg: Color,
    val TableBorder: Color,
    val TheadBg: Color,
    val TheadLine: Color,
    val Th: Color,
    val Td: Color,
    val RowLine: Color,
    val Footer: Color,
    val BankMarkBg: Color,
    val BankMarkBorder: Color,
    val HtmlBorder: Color,
    /** رنگ تاریخ‌های برچسب 105 در گزارش HTML (لایهٔ ارقام WebView: تیره #B9CBD4، روشن #526875). */
    val HtmlDate: Color,
    val Scrim: Color,
    val DialogBg: Color,
    val DialogBorder: Color,
    val CancelBg: Color,
    val CancelText: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val ReportGreen = Color(0xFF059669)
        val ReportText = Color(0xFF1C1917)
        val ReportSub = Color(0xFF57534E)
        val ReportMeta = Color(0xFFF5F5F4)
        val ReportTh = Color(0xFFE7E5E4)
        val ReportThBorder = Color(0xFFD6D3D1)
        val ReportTdBorder = Color(0xFFE7E5E4)
        val ReportEven = Color(0xFFFAFAF9)
        val ReportTotalsBg = Color(0xFFF0FDF4)
        val ReportTotalsBorder = Color(0xFFBBF7D0)
        val ReportFooter = Color(0xFF78716C)
        val ReportRose = Color(0xFFE11D48)
        /** `.total-row td` (`Y$`). */
        val ReportTotalRow = Color(0xFFF0FDFA)
        val Rose = Color(0xFFEC003F)

        val Dark = ExportedFilesPalette(
            Main = Color(0xFF121519), Header = Color(0xFF181B20), Line = Color(0xFF39414D), Normal = FontWeight.Normal,
            BackBg = Color(0xFF252A32), BackBorder = Color(0x17FFFFFF), BackIcon = Color(0xFFCBD5E1),
            Title = Color(0xFFF8FAFC), TitleIcon = Color(0xFF51A2FF),
            PurpleBg = Color(0x1AAD46FF), PurpleBorder = Color(0x40AD46FF), PurpleIcon = Color(0xFFDAB2FF),
            RoseBg = Color(0x1AFF2056), RoseBorder = Color(0x33FF2056), RoseIcon = Color(0xFFFF637E),
            GroupBg = Color(0xFF252A32), GroupBorder = Color(0x17FFFFFF), TabActive = Color(0xFF155DFC), TabInactive = Color(0xFF94A3B8),
            InputBg = Color(0xFF181B20), InputBorder = Color(0x17FFFFFF), InputText = Color(0xFFF8FAFC), InputIcon = Color(0xFF64748B),
            InfoBg = Color(0xFF252A32), InfoBorder = Color(0x17FFFFFF), InfoText = Color(0xFF94A3B8), InfoCount = Color(0xFFCBD5E1),
            CardBg = Color(0xFF252A32), CardBorder = Color(0x17FFFFFF), CardTitle = Color(0xFFF8FAFC), Meta = Color(0xFF94A3B8),
            Divider = Color(0xFF39414D),
            TilePdfBg = Color(0x1AFF2056), TilePdfBorder = Color(0x33FF2056), TileExcelBg = Color(0x1A00BC7D), TileExcelBorder = Color(0x3300BC7D),
            Excel = Color(0xFF00D492),
            BadgePdfText = Color(0xFFFF637E), BadgePdfBg = Color(0x26FF2056), BadgePdfBorder = Color(0x4DFF2056),
            BadgeExcelText = Color(0xFF00D492), BadgeExcelBg = Color(0x2600BC7D), BadgeExcelBorder = Color(0x4D00BC7D),
            BadgeJsonText = Color(0xFFC27AFF), BadgeJsonBg = Color(0x26AD46FF), BadgeJsonBorder = Color(0x4DAD46FF),
            ViewBg = Color(0x262B7FFF), ViewBorder = Color(0x4D2B7FFF), ViewText = Color(0xFF8EC5FF),
            SaveBg = Color(0xFF44403B), SaveText = Color(0xFFE5E7EB),
            TrashBg = Color(0xFF252A32), TrashBorder = Color(0x17FFFFFF), TrashIcon = Color(0xFF94A3B8),
            EmptyBg = Color(0xFF252A32), EmptyBorder = Color(0x17FFFFFF), EmptyIcon = Color(0xFF64748B), EmptyTitle = Color(0xFFE5E7EB),
            EmptyText = Color(0xFF94A3B8),
            Window = Color(0xFF181B20), SubText = Color(0xFF94A3B8), SaveFileBg = Color(0xFF009966), CloseBg = Color(0xFF252A32),
            CloseIcon = Color(0xFF94A3B8),
            SummaryBg = Color(0xFF252A32), SummaryBorder = Color(0x17FFFFFF), SummaryLabel = Color(0xFF94A3B8), SummaryValue = Color(0xFFE5E7EB),
            TableBg = Color(0xFF252A32), TableBorder = Color(0x17FFFFFF), TheadBg = Color(0xFF181B20), TheadLine = Color(0xFF39414D),
            Th = Color(0xFFCBD5E1), Td = Color(0xFFCBD5E1), RowLine = Color(0x8044403B), Footer = Color(0xFF94A3B8),
            BankMarkBg = Color(0xFFD9EEF7), BankMarkBorder = Color(0x7394A3B8), HtmlBorder = Color(0x17FFFFFF), HtmlDate = Color(0xFFB9CBD4),
            Scrim = Color(0x73020817), DialogBg = Color(0xFF181B20), DialogBorder = Color(0x17FFFFFF),
            CancelBg = Color(0xFF252A32), CancelText = Color(0xFFCBD5E1),
        )

        val Light = ExportedFilesPalette(
            Main = Color(0xFFEEF3F6), Header = Color(0xFFEEF3F6), Line = Color(0xFFC8D5DE), Normal = FontWeight.Medium,
            BackBg = Color(0xFFE1E8ED), BackBorder = Color(0x1F0F2A3A), BackIcon = Color(0xFF475569),
            Title = Color(0xFF26343E), TitleIcon = Color(0xFF2E5D92),
            PurpleBg = Color(0xFFEEEAF4), PurpleBorder = Color(0xFFC9BADB), PurpleIcon = Color(0xFF695085),
            RoseBg = Color(0xFFF7E8E9), RoseBorder = Color(0xFFE2B4BA), RoseIcon = Color(0xFFB23A4B),
            GroupBg = Color(0xFFE1E8ED), GroupBorder = Color(0x1F0F2A3A), TabActive = Color(0xFF155DFC), TabInactive = Color(0xFF475569),
            InputBg = Color(0xFFF8FAFB), InputBorder = Color(0x1F0F2A3A), InputText = Color(0xFF17212B), InputIcon = Color(0xFF8796A3),
            InfoBg = Color(0xFFE1E8ED), InfoBorder = Color(0x1F0F2A3A), InfoText = Color(0xFF3F4C60), InfoCount = Color(0xFF475569),
            CardBg = Color(0xFFE1E8ED), CardBorder = Color(0x1F0F2A3A), CardTitle = Color(0xFF26343E), Meta = Color(0xFF3F4C60),
            Divider = Color(0xFFC8D5DE),
            TilePdfBg = Color(0xFFF7E8E9), TilePdfBorder = Color(0xFFE2B4BA), TileExcelBg = Color(0xFFE3F1EB), TileExcelBorder = Color(0xFF9BCFBA),
            Excel = Color(0xFF167257),
            BadgePdfText = Color(0xFF813041), BadgePdfBg = Color(0xFFF7E8E9), BadgePdfBorder = Color(0xFFE2B4BA),
            BadgeExcelText = Color(0xFF14574A), BadgeExcelBg = Color(0xFFE3F1EB), BadgeExcelBorder = Color(0xFF9BCFBA),
            BadgeJsonText = Color(0xFF695085), BadgeJsonBg = Color(0xFFEEEAF4), BadgeJsonBorder = Color(0xFFC9BADB),
            ViewBg = Color(0x262B7FFF), ViewBorder = Color(0x4D2B7FFF), ViewText = Color(0xFF264C78),
            SaveBg = Color(0xFFF8FAFC), SaveText = Color(0xFF475569),
            TrashBg = Color(0xFFE1E8ED), TrashBorder = Color(0xFFE2B4BA), TrashIcon = Color(0xFF475569),
            EmptyBg = Color(0xFFE1E8ED), EmptyBorder = Color(0x1F0F2A3A), EmptyIcon = Color(0xFF8796A3), EmptyTitle = Color(0xFF475569),
            EmptyText = Color(0xFF475569),
            Window = Color(0xFFEEF3F6), SubText = Color(0xFF445266), SaveFileBg = Color(0xFF277C68), CloseBg = Color(0xFFF1F5F9),
            CloseIcon = Color(0xFF475569),
            SummaryBg = Color(0xFFE1E8ED), SummaryBorder = Color(0x1F0F2A3A), SummaryLabel = Color(0xFF475569), SummaryValue = Color(0xFF475569),
            TableBg = Color(0xFFE1E8ED), TableBorder = Color(0x1F0F2A3A), TheadBg = Color(0xFFE1E8ED), TheadLine = Color(0xFFC8D5DE),
            Th = Color(0xFF3F4C60), Td = Color(0xFF475569), RowLine = Color(0x8044403B), Footer = Color(0xFF445266),
            BankMarkBg = Color(0xFFE1F5FE), BankMarkBorder = Color(0x5994A3B8), HtmlBorder = Color(0x1F0F2A3A), HtmlDate = Color(0xFF526875),
            Scrim = Color(0x990F172A), DialogBg = Color(0xFFEEF3F6), DialogBorder = Color(0x1F0F2A3A),
            CancelBg = Color(0xFFE1E8ED), CancelText = Color(0xFF475569),
        )

        fun forTheme(themeRaw: String?): ExportedFilesPalette = if (themeRaw == "light") Light else Dark
    }
}
