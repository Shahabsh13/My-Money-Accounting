package com.maymoney.app.ui.feature.fiscal

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های پنجرهٔ چهارمرحله‌ای «بستن دستی سال مالی» (فاز C، C-9 بخش ۲) از computed style مرجع‌های موبایل
 * `docs/references/phaseC/fiscal-manual-step{1,2,3,4}-{dark,light}` (کلاس‌های `stone-*` و `purple-*` با تم برنامه بازنگاشته شده‌اند).
 */
class FiscalManualPalette(
    val Bg: Color,
    val Border: Color,
    val HeaderIcon: Color,
    val Title: Color,
    val Close: Color,
    val TabBg: Color,
    val TabActive: Color,
    val TabIdle: Color,
    val Label: Color,
    val InputBg: Color,
    val InputBorder: Color,
    val InputText: Color,
    val FieldBg: Color,
    val FieldBorder: Color,
    val FieldText: Color,
    val FieldSmall: Color,
    val BoxBg: Color,
    val RowLabel: Color,
    val NetLabel: Color,
    val Positive: Color,
    val Negative: Color,
    val ListText: Color,
    val ListAmount: Color,
    val ListRowBg: Color,
    val ListDivider: Color,
    val PrevBg: Color,
    val PrevText: Color,
    val NextBg: Color,
    val SubmitBg: Color,
    /** light: ردیف‌ها حاشیهٔ بالا دارند (۲…n)؛ dark: حاشیهٔ پایین `divide-y` (۱…n−۱). */
    val dividerOnTop: Boolean,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val TabLine = Color(0xFFAD46FF)
        val White = Color(0xFFFFFFFF)

        val Dark = FiscalManualPalette(
            Bg = Color(0xFF181B20),
            Border = Color(0x17FFFFFF),
            HeaderIcon = Color(0xFFC27AFF),
            Title = Color(0xFFF8FAFC),
            Close = Color(0xFF94A3B8),
            TabBg = Color(0xFF20242B),
            TabActive = Color(0xFFDAB2FF),
            TabIdle = Color(0xFF64748B),
            Label = Color(0xFFCBD5E1),
            InputBg = Color(0xFF181B20),
            InputBorder = Color(0x17FFFFFF),
            InputText = Color(0xFFF8FAFC),
            FieldBg = Color(0xFF252A32),
            FieldBorder = Color(0x17FFFFFF),
            FieldText = Color(0xFFF8FAFC),
            FieldSmall = Color(0xFF94A3B8),
            BoxBg = Color(0xFF101214),
            RowLabel = Color(0xFFCBD5E1),
            NetLabel = Color(0xFFF8FAFC),
            Positive = Color(0xFF00D492),
            Negative = Color(0xFFFF637E),
            ListText = Color(0xFFF8FAFC),
            ListAmount = Color(0xFF00D492),
            ListRowBg = Color(0x00000000),
            ListDivider = Color(0xFF292524),
            PrevBg = Color(0xFF2C323B),
            PrevText = Color(0xFFCBD5E1),
            NextBg = Color(0xFF9810FA),
            SubmitBg = Color(0xFF009966),
            dividerOnTop = false,
        )

        val Light = FiscalManualPalette(
            Bg = Color(0xFFEEF3F6),
            Border = Color(0x1F0F2A3A),
            HeaderIcon = Color(0xFF695085),
            Title = Color(0xFF26343E),
            Close = Color(0xFF667684),
            TabBg = Color(0xFFE6EDF1),
            TabActive = Color(0xFF574573),
            TabIdle = Color(0xFF3F4A5A),
            Label = Color(0xFF455362),
            InputBg = Color(0xFFF8FAFB),
            InputBorder = Color(0x1F0F2A3A),
            InputText = Color(0xFF17212B),
            FieldBg = Color(0xFFE1E8ED),
            FieldBorder = Color(0x1F0F2A3A),
            FieldText = Color(0xFF26343E),
            FieldSmall = Color(0xFF3F4B5C),
            BoxBg = Color(0xFFD9E3E9),
            RowLabel = Color(0xFF3C4959),
            NetLabel = Color(0xFF26343E),
            Positive = Color(0xFF065337),
            Negative = Color(0xFF881A32),
            ListText = Color(0xFF0F172A),
            ListAmount = Color(0xFF04623B),
            ListRowBg = Color(0xFFF8FBFD),
            ListDivider = Color(0xFFE2E8F0),
            PrevBg = Color(0xFFE1E8ED),
            PrevText = Color(0xFF3C4959),
            NextBg = Color(0xFF79618F),
            SubmitBg = Color(0xFF277C68),
            dividerOnTop = true,
        )

        fun forTheme(raw: String?): FiscalManualPalette = if (raw == "light") Light else Dark
    }
}
