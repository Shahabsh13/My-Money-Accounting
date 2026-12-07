package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color

/** رنگ و وزن نشان کنار عنوان ویجت. */
enum class WidgetBadgeStyle(val background: Color, val text: Color, val bold: Boolean) {
    /** `bg-stone-900 text-stone-400` (میانبرها، دوره‌ای، بانک‌ها). */
    Plain(HomeColors.WidgetSurface, HomeColors.TextMuted, false),
    /** `bg-purple-500/20 text-purple-300 font-bold` («N وام فعال»). */
    Purple(HomeColors.Purple500.copy(alpha = 0.2f), HomeColors.Purple300, true),
    /** `bg-stone-700/60 text-stone-400 font-bold` («بدون وام»). */
    Muted(HomeColors.Stone700a60, HomeColors.TextMuted, true),
}
