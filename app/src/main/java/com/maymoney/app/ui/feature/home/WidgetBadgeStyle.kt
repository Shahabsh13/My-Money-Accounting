package com.maymoney.app.ui.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** رنگ و وزن نشان کنار عنوان ویجت؛ رنگ‌ها از پالت تم فعلی خوانده می‌شوند. */
enum class WidgetBadgeStyle(val bold: Boolean) {
    /** `bg-stone-900 text-stone-400` (میانبرها، دوره‌ای، بانک‌ها). */
    Plain(false),
    /** `bg-purple-500/20 text-purple-300 font-bold` («N وام فعال»). */
    Purple(true),
    /** `bg-stone-700/60 text-stone-400 font-bold` («بدون وام»). */
    Muted(true);

    /** زمینهٔ نشان در تم فعلی. */
    @Composable
    @ReadOnlyComposable
    fun background(): Color = when (this) {
        Plain -> HomeColors.BadgePlainBg
        Purple -> HomeColors.Purple.soft(0.2f)
        Muted -> HomeColors.BadgeMutedBg
    }

    /** رنگ متن نشان در تم فعلی. */
    @Composable
    @ReadOnlyComposable
    fun text(): Color = when (this) {
        Plain, Muted -> HomeColors.TextMuted
        Purple -> HomeColors.Purple.text
    }
}
