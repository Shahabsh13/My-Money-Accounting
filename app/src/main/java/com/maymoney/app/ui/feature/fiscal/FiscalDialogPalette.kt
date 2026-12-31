package com.maymoney.app.ui.feature.fiscal

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های پنجره‌های نوشتنی «سال مالی و دوره‌ها» (فاز C، C-9) از computed style مرجع‌های موبایل
 * `docs/references/phaseC/fiscal-{new-period,new-period-error,auto-confirm,auto-confirm-checked,reopen-confirm}-{dark,light}`
 * (کلاس‌های `stone-*` با تم برنامه بازنگاشته شده‌اند). کادر تیک همان کادر بومی Chromium (اندروید WebView) است.
 */
class FiscalDialogPalette(
    val Scrim: Color,
    val CardBg: Color,
    val CardBorder: Color,
    val HeaderIcon: Color,
    val Title: Color,
    val Close: Color,
    val Label: Color,
    val InputBg: Color,
    val InputBorder: Color,
    val InputText: Color,
    val Placeholder: Color,
    val FieldBg: Color,
    val FieldBorder: Color,
    val FieldSmall: Color,
    val FieldText: Color,
    val CancelBg: Color,
    val CancelText: Color,
    val SubmitBg: Color,
    val Body: Color,
    val Strong: Color,
    val BoxBg: Color,
    val RowLabel: Color,
    val Positive: Color,
    val Negative: Color,
    val Count: Color,
    val CheckRowBg: Color,
    val CheckRowBorder: Color,
    val CheckRowText: Color,
    val CheckFill: Color,
    val CheckBorder: Color,
    val CheckedFill: Color,
    val CheckMark: Color,
    val Amber: Color,
    val AmberStrong: Color,
    val AmberBg: Color,
    val AmberText: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val ErrorRing = Color(0x59F43F5E)
        val White = Color(0xFFFFFFFF)

        val Dark = FiscalDialogPalette(
            Scrim = Color(0x73020817),
            CardBg = Color(0xFF181B20),
            CardBorder = Color(0x17FFFFFF),
            HeaderIcon = Color(0xFF00D492),
            Title = Color(0xFFF8FAFC),
            Close = Color(0xFF94A3B8),
            Label = Color(0xFFCBD5E1),
            InputBg = Color(0xFF181B20),
            InputBorder = Color(0x17FFFFFF),
            InputText = Color(0xFFF8FAFC),
            Placeholder = Color(0xFF64748B),
            FieldBg = Color(0xFF252A32),
            FieldBorder = Color(0x17FFFFFF),
            FieldSmall = Color(0xFF94A3B8),
            FieldText = Color(0xFFF8FAFC),
            CancelBg = Color(0xFF2C323B),
            CancelText = Color(0xFFCBD5E1),
            SubmitBg = Color(0xFF009966),
            Body = Color(0xFFCBD5E1),
            Strong = Color(0xFF00D492),
            BoxBg = Color(0xFF101214),
            RowLabel = Color(0xFFCBD5E1),
            Positive = Color(0xFF00D492),
            Negative = Color(0xFFFF637E),
            Count = Color(0xFFE5E7EB),
            CheckRowBg = Color(0xFF252A32),
            CheckRowBorder = Color(0x17FFFFFF),
            CheckRowText = Color(0xFFE5E7EB),
            CheckFill = Color(0xFF3B3B3B),
            CheckBorder = Color(0xFF858585),
            CheckedFill = Color(0xFF99C8FF),
            CheckMark = Color(0xFF3B3B3B),
            Amber = Color(0xFFFFB900),
            AmberStrong = Color(0xFFFFD230),
            AmberBg = Color(0xFFFE9A00),
            AmberText = Color(0xFF0C0A09),
        )

        val Light = FiscalDialogPalette(
            Scrim = Color(0x990F172A),
            CardBg = Color(0xFFEEF3F6),
            CardBorder = Color(0x1F0F2A3A),
            HeaderIcon = Color(0xFF007B40),
            Title = Color(0xFF26343E),
            Close = Color(0xFF667684),
            Label = Color(0xFF455362),
            InputBg = Color(0xFFF8FAFB),
            InputBorder = Color(0x1F0F2A3A),
            InputText = Color(0xFF17212B),
            Placeholder = Color(0xFF8696A2),
            FieldBg = Color(0xFFE1E8ED),
            FieldBorder = Color(0x1F0F2A3A),
            FieldSmall = Color(0xFF3F4B5C),
            FieldText = Color(0xFF26343E),
            CancelBg = Color(0xFFE1E8ED),
            CancelText = Color(0xFF3C4959),
            SubmitBg = Color(0xFF277C68),
            Body = Color(0xFF455362),
            Strong = Color(0xFF055D39),
            BoxBg = Color(0xFFD9E3E9),
            RowLabel = Color(0xFF3C4959),
            Positive = Color(0xFF065337),
            Negative = Color(0xFF911B32),
            Count = Color(0xFF374650),
            CheckRowBg = Color(0xFFE1E8ED),
            CheckRowBorder = Color(0x1F0F2A3A),
            CheckRowText = Color(0xFF374650),
            CheckFill = Color(0xFFFFFFFF),
            CheckBorder = Color(0xFF767676),
            CheckedFill = Color(0xFF0075FF),
            CheckMark = Color(0xFFFFFFFF),
            Amber = Color(0xFF986F14),
            AmberStrong = Color(0xFF614C1D),
            AmberBg = Color(0xFFB48A35),
            AmberText = Color(0xFFFFFFFF),
        )

        fun forTheme(raw: String?): FiscalDialogPalette = if (raw == "light") Light else Dark
    }
}
