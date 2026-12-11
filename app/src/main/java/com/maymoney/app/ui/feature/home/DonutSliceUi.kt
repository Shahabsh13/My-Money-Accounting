package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color

/**
 * برش آمادهٔ نمودار دایره‌ای. [sweep] سهم کمان از دایره (`percent / 100`)؛ صفر برای درصد منفی یا NaN (اصلاح Native؛ در
 * WebView dasharray نامعتبر آن کل دایره را با این رنگ می‌کشد). [icon] شکلک 191؛ null یعنی تصویر/لوگو.
 */
data class DonutSliceUi(
    val name: String,
    val color: Color,
    val icon: String?,
    val loanLogo: Boolean,
    val amountText: String,
    val percentText: String,
    /** متن مبلغ در مرکز دایره هنگام انتخاب (پنهان: «••••»). */
    val centerAmountText: String,
    val sweep: Float,
    val start: Float,
)
