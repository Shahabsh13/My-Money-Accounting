package com.maymoney.app.ui.feature.profile

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های «ویرایش پروفایل» (بند ۸-۲) در دو تم، از computed style DOM WebView (`Gq` با لایه‌های تم روشن 013/030/050/901 و
 * 235؛ Chromium موبایل ۳۹۳×۸۷۳، مرجع `docs/references/item8/profile-*.txt`؛ oklch/oklab به sRGB). رنگ placeholder از پیکسل
 * عکس‌های `profile-empty-*`. گرادیان‌های آواتار در `MorePalette.avatarGradient` (جدول ۹ رنگی مشترک).
 */
class ProfilePalette(
    val Page: Color,
    val HeaderLine: Color,
    val BackBg: Color,
    val BackIcon: Color,
    val Title: Color,
    val CardBg: Color,
    val CardBorder: Color,
    val Name: Color,
    val Code: Color,
    val CodeIcon: Color,
    val MemberLabel: Color,
    val MemberDate: Color,
    val BadgeBg: Color,
    val BadgeBorder: Color,
    val Emerald: Color,
    val PickerTitle: Color,
    val PickerLive: Color,
    val GroupTitle: Color,
    val TileBg: Color,
    val TileBorder: Color,
    val TileSelectedBg: Color,
    val TileSelectedBorder: Color,
    val Divider: Color,
    val SectionTitle: Color,
    val Label: Color,
    val InputBg: Color,
    val InputBorder: Color,
    val InputText: Color,
    val Placeholder: Color,
    val InputIcon: Color,
    /** حلقهٔ ۱px بیرونی فیلد فوکوس‌دار؛ در تم تیره WebView هیچ نشانهٔ فوکوسی ندارد (مرجع `profile-focus-dark`). */
    val FocusRing: Color?,
    val SaveBg: Color,
    val SaveText: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        /** `ring-1 ring-rose-500/30` + `box-shadow` 235: `rgba(244, 63, 94, .35)` در هر دو تم. */
        val ErrorRing = Color(0x59F43F5E)
        val ToastBg = Color(0xF71C1917)
        val ToastBorder = Color(0x5978716C)
        val ToastText = Color(0xFFF5F5F4)
        val ToastBar = Color(0xFF34D399)
        val White = Color(0xFFFFFFFF)

        val Dark = ProfilePalette(
            Page = Color(0xFF181B20), HeaderLine = Color(0xFF39414D), BackBg = Color(0xFF252A32), BackIcon = Color(0xFFCBD5E1),
            Title = Color(0xFFF8FAFC), CardBg = Color(0xFF20242B), CardBorder = Color(0x17FFFFFF), Name = Color(0xFFF8FAFC),
            Code = Color(0xFF94A3B8), CodeIcon = Color(0xFF94A3B8), MemberLabel = Color(0xFF64748B), MemberDate = Color(0xFF94A3B8),
            BadgeBg = Color(0xFF181B20), BadgeBorder = Color(0x17FFFFFF), Emerald = Color(0xFF00D492),
            PickerTitle = Color(0xFFCBD5E1), PickerLive = Color(0xFF00D492), GroupTitle = Color(0xFF94A3B8),
            TileBg = Color(0xFF252A32), TileBorder = Color(0x17FFFFFF),
            // `bg-emerald-500/25` روی زمینهٔ کارت انتخابگر.
            TileSelectedBg = Color(0x4000BC7D), TileSelectedBorder = Color(0xFF00BC7D), Divider = Color(0xFF39414D),
            SectionTitle = Color(0xFFCBD5E1), Label = Color(0xFFCBD5E1),
            InputBg = Color(0xFF181B20), InputBorder = Color(0x17FFFFFF), InputText = Color(0xFFF8FAFC),
            Placeholder = Color(0xFF64748B), InputIcon = Color(0xFF64748B), FocusRing = null,
            SaveBg = Color(0xFF00BC7D), SaveText = Color(0xFF0C0A09),
        )

        val Light = ProfilePalette(
            Page = Color(0xFFEEF3F6), HeaderLine = Color(0xFFC8D5DE), BackBg = Color(0xFFF1F5F9), BackIcon = Color(0xFF4B5A68),
            Title = Color(0xFF26343E), CardBg = Color(0xFFE6EDF1), CardBorder = Color(0x1F0F2A3A), Name = Color(0xFF26343E),
            Code = Color(0xFF3F4B5C), CodeIcon = Color(0xFF667684), MemberLabel = Color(0xFF3F4A5A), MemberDate = Color(0xFF3F4B5C),
            BadgeBg = Color(0xFFEEF3F6), BadgeBorder = Color(0x1F0F2A3A), Emerald = Color(0xFF007B40),
            PickerTitle = Color(0xFF3F4D5C), PickerLive = Color(0xFF055838), GroupTitle = Color(0xFF3F4B5C),
            TileBg = Color(0xFFEEF3F6), TileBorder = Color(0x1F0F2A3A),
            TileSelectedBg = Color(0xFFE3F1EB), TileSelectedBorder = Color(0xFF9BCFBA), Divider = Color(0xFFC8D5DE),
            SectionTitle = Color(0xFF3F4D5C), Label = Color(0xFF3F4D5C),
            InputBg = Color(0xFFF8FAFB), InputBorder = Color(0x1F0F2A3A), InputText = Color(0xFF17212B),
            Placeholder = Color(0xFF8796A3), InputIcon = Color(0xFF8796A3), FocusRing = Color(0xFF5BA98C),
            SaveBg = Color(0xFF2B8A73), SaveText = Color(0xFFFFFFFF),
        )

        fun forTheme(light: Boolean): ProfilePalette = if (light) Light else Dark

        /**
         * حلقهٔ بیرونی ورودی در Native: نامعتبر ⇒ [ErrorRing] همیشه (B11، تصمیم ۱۰ بند ۸)، وگرنه فوکوس ⇒ [FocusRing] تم، وگرنه هیچ.
         */
        fun ring(p: ProfilePalette, invalid: Boolean, focused: Boolean): Color? = when {
            invalid -> ErrorRing
            focused -> p.FocusRing
            else -> null
        }

        /**
         * رفتار WebView (B11، فقط مستندسازی): در تم روشن حلقهٔ فوکوس زمردی (`rgb(91,169,140)`، 901) روی حلقهٔ صورتی فیلد نامعتبر
         * می‌نشیند، پس نام خالیِ فوکوس‌دار هیچ نشانهٔ خطایی ندارد (مرجع `profile-error-focused-light` در برابر `profile-error-light`).
         */
        fun webViewRing(light: Boolean, invalid: Boolean, focused: Boolean): Color? = when {
            light && focused -> Light.FocusRing
            invalid -> ErrorRing
            else -> null
        }
    }
}
