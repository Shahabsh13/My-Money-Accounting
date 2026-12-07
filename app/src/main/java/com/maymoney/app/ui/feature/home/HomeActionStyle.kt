package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color

/**
 * ظاهر یکی از سه دکمهٔ «دریافت/پرداخت/انتقال». در تم روشن مربع آیکون گرادیان ۱۳۵ درجه دارد
 * ([boxStart] → [boxEnd])؛ در تم تیره هر دو یک رنگ‌اند.
 */
data class HomeActionStyle(
    val background: Color,
    val border: Color,
    val boxStart: Color,
    val boxEnd: Color,
    val icon: Color,
    val label: Color,
)
