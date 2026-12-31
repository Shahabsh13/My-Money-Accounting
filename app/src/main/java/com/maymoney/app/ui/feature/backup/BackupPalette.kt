package com.maymoney.app.ui.feature.backup

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌های پنجرهٔ «پشتیبان‌گیری و بازیابی داده‌ها» (بند ۷-۲، `vq` + کارت سلامت 078 + لایهٔ هشدار ریست 078) در دو تم، از computed
 * style DOM WebView (Chromium موبایل ۳۹۳×۸۷۳، مرجع `work/ref-item7`، `backup-*.txt`؛ oklch/oklab به sRGB با `conv.cjs`).
 * [Normal] وزن متن معمولی: تم روشن WebView متن‌های ۴۰۰ را ۵۰۰ می‌کند.
 */
class BackupPalette(
    val Page: Color,
    val Line: Color,
    val Normal: FontWeight,
    val Title: Color,
    val PurpleBoxBg: Color,
    val PurpleBoxBorderHeader: Color,
    val PurpleBoxBorder: Color,
    val PurpleIcon: Color,
    val PurpleButton: Color,
    val EmBoxBg: Color,
    val EmBoxBorder: Color,
    val EmIcon: Color,
    val EmButton: Color,
    val ExpBtnBg: Color,
    val ExpBtnBorder: Color,
    val CloseBg: Color,
    val CloseIcon: Color,
    val TabActiveBg: Color,
    val TabInactive: Color,
    val CardBg: Color,
    val CardBorderSoft: Color,
    val CardBorder: Color,
    val Label: Color,
    val LastValue: Color,
    val BadgeText: Color,
    val BadgeBg: Color,
    val BadgeBorder: Color,
    val Sky: Color,
    val DriveBg: Color,
    val DriveBorder: Color,
    val SkyBoxBg: Color,
    val SkyBoxBorder: Color,
    val ReadyChip: Color,
    val ConnChipText: Color,
    val ConnChipBg: Color,
    val ConnChipBorder: Color,
    val CardTitle: Color,
    val Desc: Color,
    val SyncDate: Color,
    val SkyButton: Color,
    val ChangeBg: Color,
    val ChangeText: Color,
    val CutBg: Color,
    val CutBorder: Color,
    val CutText: Color,
    val ResetBg: Color,
    val ResetBorder: Color,
    val RoseBoxBg: Color,
    val RoseIcon: Color,
    val WarnText: Color,
    val WarnBg: Color,
    val WarnBorder: Color,
    val WarnWeight: FontWeight,
    val ResetTitle: Color,
    val ResetButton: Color,
    val ResetButtonWeight: FontWeight,
    val HealthBg: Color,
    val HealthBorder: Color,
    val HealthTitle: Color,
    val HealthBtnText: Color,
    val HealthBtnBg: Color,
    val HealthBtnBorder: Color,
    val HealthIdle: Color,
    val HealthOk: Color,
    val HealthBad: Color,
    val ParmisBg: Color,
    val ParmisBorder: Color,
    val ParmisText: Color,
    val ParmisButton: Color,
    val Scrim: Color,
    val DialogBg: Color,
    val DialogBorder: Color,
    val DialogCloseBg: Color,
    val DialogWarn: Color,
    val CancelBg: Color,
    val CancelText: Color,
    val Amber: Color,
    val Rose: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = BackupPalette(
            Page = Color(0xFF181B20), Line = Color(0xFF39414D), Normal = FontWeight.Normal, Title = Color(0xFFF8FAFC),
            PurpleBoxBg = Color(0x26AD46FF), PurpleBoxBorderHeader = Color(0x4DAD46FF), PurpleBoxBorder = Color(0x40AD46FF),
            PurpleIcon = Color(0xFFC27AFF), PurpleButton = Color(0xFF9810FA),
            EmBoxBg = Color(0x2600BC7D), EmBoxBorder = Color(0x4000BC7D), EmIcon = Color(0xFF00D492), EmButton = Color(0xFF009966),
            ExpBtnBg = Color(0x1A00BC7D), ExpBtnBorder = Color(0x3300BC7D), CloseBg = Color(0xFF252A32), CloseIcon = Color(0xFF94A3B8),
            TabActiveBg = Color(0xFF9810FA), TabInactive = Color(0xFF94A3B8),
            CardBg = Color(0xFF252A32), CardBorderSoft = Color(0x17FFFFFF), CardBorder = Color(0x17FFFFFF),
            Label = Color(0xFF94A3B8), LastValue = Color(0xFFE5E7EB),
            BadgeText = Color(0xFF00D492), BadgeBg = Color(0x1A00BC7D), BadgeBorder = Color(0x3300BC7D),
            Sky = Color(0xFF00BCFF), DriveBg = Color(0xFF252A32), DriveBorder = Color(0x610EA5E9),
            SkyBoxBg = Color(0x2600A6F4), SkyBoxBorder = Color(0x4D00A6F4), ReadyChip = Color(0xFF74D4FF),
            ConnChipText = Color(0xFF00D492), ConnChipBg = Color(0x2600BC7D), ConnChipBorder = Color(0x4D00BC7D),
            CardTitle = Color(0xFFF8FAFC), Desc = Color(0xFF94A3B8), SyncDate = Color(0xFFB9CBD4), SkyButton = Color(0xFF0284C7),
            ChangeBg = Color(0xCC44403B), ChangeText = Color(0xFFE5E7EB),
            CutBg = Color(0x26FF2056), CutBorder = Color(0x4DFF2056), CutText = Color(0xFFFFA1AD),
            ResetBg = Color(0x334D0218), ResetBorder = Color(0x668B0836), RoseBoxBg = Color(0x26FF2056), RoseIcon = Color(0xFFFF637E),
            WarnText = Color(0xFFFFD1D1), WarnBg = Color(0x38BE2A37), WarnBorder = Color(0xFFF08B8B), WarnWeight = FontWeight.Black,
            ResetTitle = Color(0xFFFFA1AD), ResetButton = Color(0xCCEC003F), ResetButtonWeight = FontWeight.Bold,
            HealthBg = Color(0xFF28323B), HealthBorder = Color(0x17FFFFFF), HealthTitle = Color(0xFFE7F0F2),
            HealthBtnText = Color(0xFFBFFFF2), HealthBtnBg = Color(0x2649B8AA), HealthBtnBorder = Color(0xFF51B6A5),
            HealthIdle = Color(0xFF9FE4D6), HealthOk = Color(0xFF2C9D8B), HealthBad = Color(0xFFFF637E),
            ParmisBg = Color(0x1A7C3AED), ParmisBorder = Color(0x597C3AED), ParmisText = Color(0xFFF8FAFC), ParmisButton = Color(0xFF7C3AED),
            Scrim = Color(0x73020817), DialogBg = Color(0xFF181B20), DialogBorder = Color(0x808B0836), DialogCloseBg = Color(0xFF252A32),
            DialogWarn = Color(0xFFFF637E), CancelBg = Color(0xFF2C323B), CancelText = Color(0xFFCBD5E1),
            Amber = Color(0xFFE17100), Rose = Color(0xFFEC003F),
        )

        val Light = BackupPalette(
            Page = Color(0xFFEEF3F6), Line = Color(0xFFC8D5DE), Normal = FontWeight.Medium, Title = Color(0xFF26343E),
            PurpleBoxBg = Color(0xFFEEEAF4), PurpleBoxBorderHeader = Color(0xFFC9BADB), PurpleBoxBorder = Color(0xFFC9BADB),
            PurpleIcon = Color(0xFF695085), PurpleButton = Color(0xFF79618F),
            EmBoxBg = Color(0xFFE3F1EB), EmBoxBorder = Color(0xFF9BCFBA), EmIcon = Color(0xFF167257), EmButton = Color(0xFF277C68),
            ExpBtnBg = Color(0xFFE3F1EB), ExpBtnBorder = Color(0xFF9BCFBA), CloseBg = Color(0xFFF1F5F9), CloseIcon = Color(0xFF475569),
            TabActiveBg = Color(0xFF79618F), TabInactive = Color(0xFF475569),
            CardBg = Color(0xFFE1E8ED), CardBorderSoft = Color(0x1F0F2A3A), CardBorder = Color(0x1F0F2A3A),
            Label = Color(0xFF475569), LastValue = Color(0xFF3F4C60),
            BadgeText = Color(0xFF14574A), BadgeBg = Color(0xFFE3F1EB), BadgeBorder = Color(0xFF9BCFBA),
            Sky = Color(0xFF2E6786), DriveBg = Color(0xFFF0F9FF), DriveBorder = Color(0xFF7DD3FC),
            SkyBoxBg = Color(0xFFE8F1F6), SkyBoxBorder = Color(0xFFB6CCD9), ReadyChip = Color(0xFF26536F),
            ConnChipText = Color(0xFF14574A), ConnChipBg = Color(0xFFE3F1EB), ConnChipBorder = Color(0xFF9BCFBA),
            CardTitle = Color(0xFF26343E), Desc = Color(0xFF475569), SyncDate = Color(0xFF526875), SkyButton = Color(0xFF0284C7),
            // اصلاح موقت فقط Native (در انتظار تأیید مالک؛ مثل «حذف» بند ۴): تم روشن WebView متن `text-stone-200` را slate-600
            // (#475569) می‌کند ولی زمینهٔ `bg-stone-700/80` تیره می‌ماند (کنتراست ~۱٫۳:۱، «تغییر مسیر» خوانا نیست)؛ Native متن
            // تم تیره (#E5E7EB) را روی همان زمینه می‌گذارد. مقدار WebView در [WEBVIEW_LIGHT_CHANGE_TEXT] و `BackupPaletteTest`.
            ChangeBg = Color(0xCC44403B), ChangeText = Color(0xFFE5E7EB),
            CutBg = Color(0xFFF7E8E9), CutBorder = Color(0xFFE2B4BA), CutText = Color(0xFF813041),
            ResetBg = Color(0xFFFFF1F2), ResetBorder = Color(0xFFF1A6A6), RoseBoxBg = Color(0xFFF7E8E9), RoseIcon = Color(0xFFB23A4B),
            WarnText = Color(0xFF8F1A2B), WarnBg = Color(0xFFFFE0E3), WarnBorder = Color(0xFFF1A6A6), WarnWeight = FontWeight.Medium,
            ResetTitle = Color(0xFFA61B2B), ResetButton = Color(0xFFDC2626), ResetButtonWeight = FontWeight.Medium,
            HealthBg = Color(0xFFF2F8FA), HealthBorder = Color(0x1F0F2A3A), HealthTitle = Color(0xFF263746),
            HealthBtnText = Color(0xFF155653), HealthBtnBg = Color(0xFFD9F2ED), HealthBtnBorder = Color(0xFF51B6A5),
            HealthIdle = Color(0xFF9FE4D6), HealthOk = Color(0xFF257C73), HealthBad = Color(0xFFB23A4B),
            ParmisBg = Color(0x1A7C3AED), ParmisBorder = Color(0x597C3AED), ParmisText = Color(0xFF0F172A), ParmisButton = Color(0xFF7C3AED),
            Scrim = Color(0x990F172A), DialogBg = Color(0xFFEEF3F6), DialogBorder = Color(0x808B0836), DialogCloseBg = Color(0xFFF1F5F9),
            DialogWarn = Color(0xFF9B1B33), CancelBg = Color(0xFFE1E8ED), CancelText = Color(0xFF475569),
            Amber = Color(0xFFE17100), Rose = Color(0xFFEC003F),
        )

        /** رنگ متن «تغییر مسیر» در تم روشن WebView (computed style `backup-connected-light.txt`: rgb(71, 85, 105))؛ فقط سند اصلاح. */
        val WEBVIEW_LIGHT_CHANGE_TEXT = Color(0xFF475569)

        fun forTheme(themeRaw: String?): BackupPalette = if (themeRaw == "light") Light else Dark
    }
}
