package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** پالت تم فعلی انتخابگر درختی حساب؛ [AccountPickerSheet] آن را از پارامتر `palette` فراهم می‌کند (پیش‌فرض تیره). */
val LocalAccountPickerPalette = staticCompositionLocalOf { AccountPickerPalette.Dark }

/** دسترسی کوتاه به پالت فعلی (`AccountPickerColors.Title`)؛ فقط داخل Composable. */
val AccountPickerColors: AccountPickerPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalAccountPickerPalette.current
