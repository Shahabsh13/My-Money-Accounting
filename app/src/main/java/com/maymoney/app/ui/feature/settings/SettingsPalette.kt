package com.maymoney.app.ui.feature.settings

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های صفحهٔ «تنظیمات پایه» (بند ۵) در دو تم، از computed style DOM WebView (`Rq` + `Ql` در 067 با CSS
 * `030-light-settings-fixes.css`/`040-settings-and-validation.css` و تضاد تم روشن 901؛ Chromium ۳۹۳px، مرجع `work/ref-item5`،
 * فایل‌های `c-settings-*.txt`). در تیره ردیف‌ها پشت سر هم با خط پایین‌اند؛ در روشن ([cards]) هر ردیف کارت جدا با حاشیهٔ کامل،
 * گوشهٔ ۱۶ و فاصلهٔ ۸.
 *
 * [Tints] (رنگ `absolute inset-0 opacity-20` جعبهٔ آیکون، با شفافیت نهایی) و [Icons] به ترتیب بنفش، بنفش، نارنجی، آبی آسمانی
 * (ردیف‌های صفحه اول، قفل، اعلان‌ها، ارقام).
 */
class SettingsPalette(
    val Page: Color,
    val HeaderBorder: Color,
    val BackBg: Color,
    val BackIcon: Color,
    val Title: Color,
    val cards: Boolean,
    val RowBg: Color,
    val RowBorder: Color,
    val IconBoxBg: Color,
    val IconBoxBorder: Color,
    val Tints: List<Color>,
    val Icons: List<Color>,
    val Dot: Color,
    val RowTitle: Color,
    val RowSubtitle: Color,
    val BadgeBg: Color,
    val BadgeBorder: Color,
    val BadgeText: Color,
    val Chevron: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = SettingsPalette(
            Page = Color(0xFF181B20),
            HeaderBorder = Color(0x17FFFFFF),
            BackBg = Color(0xFF252A32),
            BackIcon = Color(0xFFCBD5E1),
            Title = Color(0xFFF8FAFC),
            cards = false,
            RowBg = Color(0xFF252A32),
            RowBorder = Color(0x17FFFFFF),
            IconBoxBg = Color(0xFF181B20),
            IconBoxBorder = Color(0x17FFFFFF),
            // `bg-*-500/15` با `opacity-20` ⇒ شفافیت ۰٫۰۳.
            Tints = listOf(Color(0x08AD46FF), Color(0x08AD46FF), Color(0x08FF6900), Color(0x0800A6F4)),
            Icons = listOf(Color(0xFFC27AFF), Color(0xFFC27AFF), Color(0xFFFF8904), Color(0xFF00BCFF)),
            Dot = Color(0x66FFFFFF),
            RowTitle = Color(0xFFF8FAFC),
            RowSubtitle = Color(0xFF94A3B8),
            BadgeBg = Color(0xFF20242B),
            BadgeBorder = Color(0x17FFFFFF),
            BadgeText = Color(0xFFCBD5E1),
            Chevron = Color(0xFF64748B),
        )

        val Light = SettingsPalette(
            Page = Color(0xFFEEF3F6),
            HeaderBorder = Color(0x1F0F2A3A),
            BackBg = Color(0xFFF1F5F9),
            BackIcon = Color(0xFF4B5A68),
            Title = Color(0xFF26343E),
            cards = true,
            RowBg = Color(0xFFEEF3F6),
            RowBorder = Color(0x1F0F2A3A),
            IconBoxBg = Color(0xFFEEF3F6),
            IconBoxBorder = Color(0x1F0F2A3A),
            Tints = listOf(Color(0x33EEEAF4), Color(0x33EEEAF4), Color(0x33F8EEE6), Color(0x33E8F1F6)),
            Icons = listOf(Color(0xFF695085), Color(0xFF695085), Color(0xFF9B5C22), Color(0xFF2E6786)),
            Dot = Color(0x66FFFFFF),
            RowTitle = Color(0xFF26343E),
            RowSubtitle = Color(0xFF435060),
            BadgeBg = Color(0xFFE6EDF1),
            BadgeBorder = Color(0x1F0F2A3A),
            BadgeText = Color(0xFF3F4D5C),
            Chevron = Color(0xFF8796A3),
        )

        /** مثل `pg` در WebView فقط "light" تم روشن است. */
        fun forTheme(themeRaw: String?): SettingsPalette = if (themeRaw == "light") Light else Dark
    }
}
