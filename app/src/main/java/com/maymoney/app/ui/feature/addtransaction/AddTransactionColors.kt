package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** پالت تم فعلی فرم ثبت؛ [AddTransactionScreen] آن را از `hesabno:theme` فراهم می‌کند (پیش‌فرض تیره، مثل WebView). */
val LocalAddTransactionPalette = staticCompositionLocalOf { AddTransactionPalette.Dark }

/** دسترسی کوتاه به پالت فعلی (`AddTransactionColors.Title`)؛ فقط داخل Composable. */
val AddTransactionColors: AddTransactionPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalAddTransactionPalette.current
