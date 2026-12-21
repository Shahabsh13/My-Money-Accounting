package com.maymoney.app.ui.feature.transactions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** پالت تم فعلی صفحهٔ تراکنش‌ها؛ [TransactionsScreen] آن را از روی `hesabno:theme` فراهم می‌کند (پیش‌فرض تیره). */
val LocalTransactionsPalette = staticCompositionLocalOf { TransactionsPalette.Dark }

/** دسترسی کوتاه به پالت فعلی (`TransactionsColors.Title`)؛ فقط داخل Composable. */
val TransactionsColors: TransactionsPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalTransactionsPalette.current

/** پالت کارت بازشده، پنجره‌ها و پیام کوتاه (فاز C، C-1b)؛ [TransactionsScreen] آن را از روی `hesabno:theme` فراهم می‌کند. */
val LocalTransactionCardPalette = staticCompositionLocalOf { TransactionCardPalette.Dark }
