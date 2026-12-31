package com.maymoney.app.ui.feature.permissions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.maymoney.app.domain.model.PermissionBarTone
import com.maymoney.app.domain.model.PermissionKey

/**
 * رنگ‌ها و وزن‌های صفحهٔ «مدیریت دسترسی‌ها» (بند ۵) در دو تم، از computed style DOM WebView (`oq` در 067 به‌صورت لایهٔ تمام‌صفحه،
 * با تضاد تم روشن 901؛ Chromium ۳۹۳px، مرجع `work/ref-item5`، فایل‌های `c-permissions-*.txt`). در تم روشن 901 وزن عنوان و
 * متن‌های بدنه/دکمه‌ها را ۵۰۰ می‌کند ([HeaderTitleWeight]، [BodyWeight]، [ButtonWeight]، [ConfirmWeight]).
 */
class PermissionsPalette(
    val Panel: Color,
    val Line: Color,
    val BackBg: Color,
    val BackIcon: Color,
    val Title: Color,
    val HeaderTitleWeight: FontWeight,
    val SummaryBg: Color,
    val SummaryBorder: Color,
    val SummaryLabel: Color,
    val Count: Color,
    val Percent: Color,
    val Track: Color,
    val PrivacyBg: Color,
    val PrivacyBorder: Color,
    val PrivacyIcon: Color,
    val PrivacyStrong: Color,
    val PrivacyText: Color,
    val BodyWeight: FontWeight,
    val CardOnBg: Color,
    val CardOffBg: Color,
    val CardBorder: Color,
    val CardTitle: Color,
    val Subtitle: Color,
    val OffIconBg: Color,
    val OffIcon: Color,
    val OnIconBg: Map<PermissionKey, Color>,
    val OnIcon: Map<PermissionKey, Color>,
    val GrantedText: Color,
    val GrantedBg: Color,
    val GrantedBorder: Color,
    val DeniedText: Color,
    val DeniedBg: Color,
    val DeniedBorder: Color,
    val CriticalText: Color,
    val CriticalBg: Color,
    val CriticalBorder: Color,
    val SwitchOn: Color,
    val SwitchOff: Color,
    val DetailsOnText: Color,
    val DetailsOffText: Color,
    val DetailsChevron: Color,
    val BoxBg: Color,
    val BoxBorder: Color,
    val WhyLabel: Color,
    val WhyText: Color,
    val NoteLabel: Color,
    val NoteText: Color,
    val ResetBg: Color,
    val ResetText: Color,
    val ResetIcon: Color,
    val ButtonWeight: FontWeight,
    val GrantText: Color,
    val ConfirmWeight: FontWeight,
) {
    /** گرادیان چپ ← راست نوار «وضعیت کلی مجوزها» (`bg-gradient-to-r`). */
    fun bar(tone: PermissionBarTone): Pair<Color, Color> = when (tone) {
        PermissionBarTone.EMERALD -> Color(0xFF00BC7D) to Color(0xFF00D5BE)
        PermissionBarTone.CYAN -> Color(0xFF00B8DB) to Color(0xFF00BCFF)
        PermissionBarTone.AMBER -> Color(0xFFFE9A00) to Color(0xFFFF8904)
    }

    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */

    val isLight: Boolean get() = this === Light


    companion object {
        /** `bg-gradient-to-tr from-cyan-600 to-sky-500` جعبهٔ سپر سربرگ (هر دو تم). */
        val ShieldFrom = Color(0xFF0092B8)
        val ShieldTo = Color(0xFF00A6F4)
        val GrantBg = Color(0x2600B8DB)
        val GrantBorder = Color(0x4C00B8DB)
        val GrantIcon = Color(0xFF00D3F2)
        val ConfirmBg = Color(0xFF00B8DB)
        val ConfirmText = Color(0xFF0C0A09)

        val Dark = PermissionsPalette(
            Panel = Color(0xFF181B20),
            Line = Color(0xFF39414D),
            BackBg = Color(0xFF2C323B),
            BackIcon = Color(0xFFCBD5E1),
            Title = Color(0xFFF8FAFC),
            HeaderTitleWeight = FontWeight.Black,
            SummaryBg = Color(0xFF20242B),
            SummaryBorder = Color(0x17FFFFFF),
            SummaryLabel = Color(0xFFE5E7EB),
            Count = Color(0xFF00D3F2),
            Percent = Color(0xFFCBD5E1),
            Track = Color(0xFF252A32),
            PrivacyBg = Color(0xFF181B20),
            PrivacyBorder = Color(0x17FFFFFF),
            PrivacyIcon = Color(0xFF00D492),
            PrivacyStrong = Color(0xFFCBD5E1),
            PrivacyText = Color(0xFF94A3B8),
            BodyWeight = FontWeight.Normal,
            CardOnBg = Color(0xFF20242B),
            CardOffBg = Color(0xFF181B20),
            CardBorder = Color(0x17FFFFFF),
            CardTitle = Color(0xFFF8FAFC),
            Subtitle = Color(0xFF94A3B8),
            OffIconBg = Color(0xFF252A32),
            OffIcon = Color(0xFF64748B),
            OnIconBg = mapOf(
                PermissionKey.STORAGE to Color(0x2600BC7D), PermissionKey.SMS to Color(0x2600A6F4),
                PermissionKey.NOTIFICATIONS to Color(0x26FE9A00), PermissionKey.CAMERA to Color(0x26615FFF),
                PermissionKey.BIOMETRICS to Color(0x26AD46FF), PermissionKey.CLIPBOARD to Color(0x2600BBA7),
                PermissionKey.NETWORK to Color(0x262B7FFF),
            ),
            OnIcon = mapOf(
                PermissionKey.STORAGE to Color(0xFF00D492), PermissionKey.SMS to Color(0xFF00BCFF),
                PermissionKey.NOTIFICATIONS to Color(0xFFFFB900), PermissionKey.CAMERA to Color(0xFF7C86FF),
                PermissionKey.BIOMETRICS to Color(0xFFC27AFF), PermissionKey.CLIPBOARD to Color(0xFF00D5BE),
                PermissionKey.NETWORK to Color(0xFF51A2FF),
            ),
            GrantedText = Color(0xFF00D492),
            GrantedBg = Color(0x1A00BC7D),
            GrantedBorder = Color(0x3300BC7D),
            DeniedText = Color(0xFF94A3B8),
            DeniedBg = Color(0xFF252A32),
            DeniedBorder = Color(0x17FFFFFF),
            CriticalText = Color(0xFFFFB900),
            CriticalBg = Color(0x1AFE9A00),
            CriticalBorder = Color(0x33FE9A00),
            SwitchOn = Color(0xFF00B8DB),
            SwitchOff = Color(0xFF2C323B),
            DetailsOnText = Color(0xFF94A3B8),
            DetailsOffText = Color(0xFF94A3B8),
            DetailsChevron = Color(0xFF94A3B8),
            BoxBg = Color(0xFF181B20),
            BoxBorder = Color(0x17FFFFFF),
            WhyLabel = Color(0xFF00D3F2),
            WhyText = Color(0xFFCBD5E1),
            NoteLabel = Color(0xFF00D492),
            NoteText = Color(0xFF94A3B8),
            ResetBg = Color(0xFF2C323B),
            ResetText = Color(0xFF94A3B8),
            ResetIcon = Color(0xFF94A3B8),
            ButtonWeight = FontWeight.Bold,
            GrantText = Color(0xFF00D3F2),
            ConfirmWeight = FontWeight.Black,
        )

        val Light = PermissionsPalette(
            Panel = Color(0xFFEEF3F6),
            Line = Color(0xFFC8D5DE),
            BackBg = Color(0xFFE1E8ED),
            BackIcon = Color(0xFF475569),
            Title = Color(0xFF26343E),
            HeaderTitleWeight = FontWeight.Medium,
            SummaryBg = Color(0xFFE6EDF1),
            SummaryBorder = Color(0x1F0F2A3A),
            SummaryLabel = Color(0xFF475569),
            Count = Color(0xFF0B4F66),
            Percent = Color(0xFF475569),
            Track = Color(0xFFE1E8ED),
            PrivacyBg = Color(0xFFEEF3F6),
            PrivacyBorder = Color(0x1F0F2A3A),
            PrivacyIcon = Color(0xFF007B40),
            PrivacyStrong = Color(0xFF475569),
            PrivacyText = Color(0xFF445266),
            BodyWeight = FontWeight.Medium,
            CardOnBg = Color(0xFFE6EDF1),
            CardOffBg = Color(0xFFEEF3F6),
            CardBorder = Color(0x1F0F2A3A),
            CardTitle = Color(0xFF26343E),
            Subtitle = Color(0xFF475569),
            OffIconBg = Color(0xFFE1E8ED),
            OffIcon = Color(0xFF8796A3),
            OnIconBg = mapOf(
                PermissionKey.STORAGE to Color(0xFFE3F1EB), PermissionKey.SMS to Color(0xFFE8F1F6),
                PermissionKey.NOTIFICATIONS to Color(0xFFF5EFE0), PermissionKey.CAMERA to Color(0xFFEEF2FF),
                PermissionKey.BIOMETRICS to Color(0xFFEEEAF4), PermissionKey.CLIPBOARD to Color(0xFFE6F1F0),
                PermissionKey.NETWORK to Color(0x262B7FFF),
            ),
            OnIcon = mapOf(
                PermissionKey.STORAGE to Color(0xFF167257), PermissionKey.SMS to Color(0xFF2E6786),
                PermissionKey.NOTIFICATIONS to Color(0xFF986F14), PermissionKey.CAMERA to Color(0xFF5B5B93),
                PermissionKey.BIOMETRICS to Color(0xFF695085), PermissionKey.CLIPBOARD to Color(0xFF2A6E68),
                PermissionKey.NETWORK to Color(0xFF2E5D92),
            ),
            GrantedText = Color(0xFF14574A),
            GrantedBg = Color(0xFFE3F1EB),
            GrantedBorder = Color(0xFF9BCFBA),
            DeniedText = Color(0xFF475569),
            DeniedBg = Color(0xFFF1F5F9),
            DeniedBorder = Color(0x1F0F2A3A),
            CriticalText = Color(0xFF614C1D),
            CriticalBg = Color(0xFFF5EFE0),
            CriticalBorder = Color(0xFFD9C28C),
            SwitchOn = Color(0xFF00B8DB),
            SwitchOff = Color(0xFFD5E0E6),
            DetailsOnText = Color(0xFF414F63),
            DetailsOffText = Color(0xFF445266),
            DetailsChevron = Color(0xFF475569),
            BoxBg = Color(0xFFEEF3F6),
            BoxBorder = Color(0x1F0F2A3A),
            WhyLabel = Color(0xFF0A5970),
            WhyText = Color(0xFF445266),
            NoteLabel = Color(0xFF055D39),
            NoteText = Color(0xFF475569),
            ResetBg = Color(0xFFF1F5F9),
            ResetText = Color(0xFF445266),
            ResetIcon = Color(0xFF475569),
            ButtonWeight = FontWeight.Medium,
            GrantText = Color(0xFF0A5970),
            ConfirmWeight = FontWeight.Medium,
        )

        /** مثل `pg` در WebView فقط "light" تم روشن است. */
        fun forTheme(themeRaw: String?): PermissionsPalette = if (themeRaw == "light") Light else Dark
    }
}
