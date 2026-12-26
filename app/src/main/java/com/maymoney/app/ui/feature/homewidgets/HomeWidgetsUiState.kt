package com.maymoney.app.ui.feature.homewidgets

import com.maymoney.app.ui.feature.home.HomeToastUi
import com.maymoney.app.ui.feature.transactions.TransactionToastUi

/**
 * وضعیت پنجرهٔ «تنظیمات صفحه اول» (فاز C، C-8b). [dialog] null یعنی بسته؛ [themeRaw] = `hesabno:theme` هنگام باز شدن. پیام‌ها بر
 * پایهٔ ورودی: [toast] سراسری (`.hn-toast`، ورودی «تنظیمات پایه») یا [homeToast] محلی خانه (ورودی منوی «…»)؛ میزبان نشانشان
 * می‌دهد و با `consumeToast` پاک می‌کند. [saved] پس از هر ذخیره یکی زیاد می‌شود تا خانه دوباره خوانده شود.
 */
data class HomeWidgetsUiState(
    val dialog: HomeWidgetsDialogUi? = null,
    val origin: HomeWidgetsOrigin = HomeWidgetsOrigin.SETTINGS,
    val themeRaw: String? = null,
    val toast: TransactionToastUi? = null,
    val homeToast: HomeToastUi? = null,
    val saved: Int = 0,
)
