package com.maymoney.app.ui.components

import androidx.compose.ui.text.style.TextMotion

/**
 * هم‌ترازی اندازه‌گیری و شکست خط متن Compose با WebView اندروید.
 *
 * - [Motion]: WebView (Blink روی اندروید) پهنای متن را با advanceهای خطی و بدون hinting حساب می‌کند. پیش‌فرض Compose
 *   (`TextMotion.Static`) hinting و جای‌گیری روی پیکسل را روشن می‌کند و در اندازه‌های کسری px وب (مثلاً ۱۱٫۲۵ × ۳)
 *   متن را حدود ۲٪ باریک‌تر می‌سنجد؛ پس شکست خط و جا شدن نشان‌ها با WebView فرق می‌کرد. `TextMotion.Animated`
 *   همان advanceهای خطی (برابر HarfBuzz/Blink) را می‌دهد.
 * - [blinkLineBreaks]: Blink بعد از «/» وقتی حرف یا رقم پس از آن بیاید سطر را نمی‌شکند («اکسل/CSV» با هم به سطر بعد می‌رود)،
 *   ولی شکست‌دهندهٔ خط اندروید آن‌جا می‌شکند. با WORD JOINER (U+2060، نامرئی و بی‌پهنا) همان رفتار Blink بازتولید می‌شود.
 */
object WebText {
    /** حالت رسم متن صفحه‌هایی که با WebView مقایسه می‌شوند. */
    val Motion: TextMotion = TextMotion.Animated

    private const val WORD_JOINER = '\u2060'

    /** متن نمایشی با همان فرصت‌های شکست خط Blink در کنار «/»: پیوند‌دهنده فقط وقتی پس از «/» حرف یا رقم بیاید (نه فاصله، پرانتز یا پایان متن). */
    fun blinkLineBreaks(text: String): String {
        if ('/' !in text) return text
        val out = StringBuilder(text.length + 4)
        text.forEachIndexed { i, c ->
            out.append(c)
            if (c == '/' && i + 1 < text.length && text[i + 1].isLetterOrDigit()) out.append(WORD_JOINER)
        }
        return out.toString()
    }
}
