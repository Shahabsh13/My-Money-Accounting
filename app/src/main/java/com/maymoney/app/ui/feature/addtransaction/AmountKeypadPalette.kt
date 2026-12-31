package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های صفحه‌کلید مبلغ (`#hesabno-amount-keyboard`، CSS بستهٔ 235) از computed style WebView در ۳۹۳px، تیره و روشن
 * (`hesabno:theme == "light"`).
 */
class AmountKeypadPalette(
    val scrim: Color,
    val panel: Color,
    val panelBorder: Color,
    val display: Color,
    val displayBorder: Color,
    /** زمینهٔ خود `input` مقدار (۱۸۳×۱۶٫۸ در WebView، رنگ متفاوت از نمایشگر). */
    val valueBg: Color,
    val value: Color,
    val currency: Color,
    /** `border-inline-start` «ریال» (تیره `rgba(52,211,153,.3)`، روشن `rgba(5,150,105,.3)`). */
    val currencyDivider: Color = Color(0x4D34D399),
    val closeBg: Color,
    val closeBorder: Color,
    val closeText: Color,
    val backspaceBg: Color,
    val backspaceBorder: Color,
    val backspaceText: Color,
    val clearBg: Color,
    val clearBorder: Color,
    val clearText: Color,
    val zerosBg: Color,
    val zerosBorder: Color,
    val zerosText: Color,
    val digitBg: Color,
    val digitBorder: Color,
    val digitText: Color,
    val confirmFrom: Color,
    val confirmTo: Color,
    val confirmBorder: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = AmountKeypadPalette(
            scrim = Color(0x5C020617),
            panel = Color(0xF50F172A),
            panelBorder = Color(0x2E94A3B8),
            display = Color(0xFF090E17),
            displayBorder = Color(0x3894A3B8),
            valueBg = Color(0xFF181B20),
            value = Color(0xFFF8FAFC),
            currency = Color(0xFF34D399),
            closeBg = Color(0x24F43F5E),
            closeBorder = Color(0x47F43F5E),
            closeText = Color(0xFFFB7185),
            backspaceBg = Color(0x24F43F5E),
            backspaceBorder = Color(0x4DF43F5E),
            backspaceText = Color(0xFFFB7185),
            clearBg = Color(0x24F59E0B),
            clearBorder = Color(0x4DF59E0B),
            clearText = Color(0xFFFBBF24),
            zerosBg = Color(0xFF182232),
            zerosBorder = Color(0x2494A3B8),
            zerosText = Color(0xFFCBD5E1),
            digitBg = Color(0xFF1E293B),
            digitBorder = Color(0x2E94A3B8),
            digitText = Color(0xFFF8FAFC),
            confirmFrom = Color(0xFF10B981),
            confirmTo = Color(0xFF059669),
            confirmBorder = Color(0xFF34D399),
        )

        val Light = AmountKeypadPalette(
            scrim = Color(0x6BF8FAFC),
            panel = Color(0xFAF8FAFC),
            panelBorder = Color(0x1F0F2A3A),
            display = Color(0xFFFFFFFF),
            displayBorder = Color(0x1F0F2A3A),
            valueBg = Color(0xFFF8FAFB),
            value = Color(0xFF0F172A),
            currency = Color(0xFF059669),
            currencyDivider = Color(0x4D059669),
            closeBg = Color(0xFFFEE2E2),
            closeBorder = Color(0xFFFCA5A5),
            closeText = Color(0xFFDC2626),
            backspaceBg = Color(0xFFFFE4E6),
            backspaceBorder = Color(0xFFFECDD3),
            backspaceText = Color(0xFFE11D48),
            clearBg = Color(0xFFFEF3C7),
            clearBorder = Color(0xFFFDE68A),
            clearText = Color(0xFFB45309),
            zerosBg = Color(0xFFF1F5F9),
            zerosBorder = Color(0x1F0F2A3A),
            zerosText = Color(0xFF334155),
            digitBg = Color(0xFFFFFFFF),
            digitBorder = Color(0x1F0F2A3A),
            digitText = Color(0xFF0F172A),
            confirmFrom = Color(0xFF10B981),
            confirmTo = Color(0xFF047857),
            confirmBorder = Color(0xFF059669),
        )

        /** قاعدهٔ `pg`: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): AmountKeypadPalette = if (raw == "light") Light else Dark
    }
}
