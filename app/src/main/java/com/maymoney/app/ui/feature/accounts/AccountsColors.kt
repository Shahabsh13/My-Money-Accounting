package com.maymoney.app.ui.feature.accounts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** پالت تم فعلی صفحهٔ «سرفصل حساب‌ها»؛ [AccountsScreen] آن را از `AccountsUiState.themeRaw` فراهم می‌کند. */
val LocalAccountsPalette = staticCompositionLocalOf { AccountsPalette.Dark }

/** دسترسی کوتاه به پالت فعلی؛ فقط داخل Composable. */
val AccountsColors: AccountsPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalAccountsPalette.current
