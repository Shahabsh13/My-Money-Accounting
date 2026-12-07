package com.maymoney.app.ui.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** پالت تم فعلی خانه؛ [HomeScreen] آن را از روی `hesabno:theme` فراهم می‌کند (پیش‌فرض تیره، مثل WebView). */
val LocalHomePalette = staticCompositionLocalOf { HomePalette.Dark }

/**
 * دسترسی کوتاه ویجت‌ها به پالت تم فعلی (`HomeColors.TextPrimary`). فقط داخل Composable خوانده می‌شود؛ در
 * lambdaهای رسم (`Canvas`/`drawBehind`) رنگ باید پیش از lambda در یک متغیر گرفته شود.
 */
val HomeColors: HomePalette
    @Composable
    @ReadOnlyComposable
    get() = LocalHomePalette.current
