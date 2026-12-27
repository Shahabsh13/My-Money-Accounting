package com.maymoney.app.ui.state

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * فاز C (C-8b2): دکمهٔ چشم سربرگ خانه («مخفی کردن مبالغ (حالت امنیت)» / «نمایش مبالغ»).
 *
 * WebView آن را فقط در حافظه نگه می‌دارد (`[x,f]=M.useState(!1)` در ریشهٔ برنامه، `onToggleHidden:()=>f(!x)`) و همان `x` را به
 * خانه (`i9`/`M9`) و فهرست تراکنش‌ها (`R9`، `hidden:x`) می‌دهد؛ هیچ کلیدی نوشته نمی‌شود و با شروع دوبارهٔ برنامه مبالغ دیده
 * می‌شوند. Native هم یک نمونهٔ مشترک در حافظه (یکی برای کل برنامه، ساختهٔ ظرف وابستگی) دارد و چیزی ذخیره نمی‌کند.
 */
class AmountsVisibility(initialHidden: Boolean = false) {
    private val _hidden = MutableStateFlow(initialHidden)

    /** true یعنی مبالغ پنهان‌اند. */
    val hidden: StateFlow<Boolean> = _hidden.asStateFlow()

    /** `f(!x)`. */
    fun toggle() {
        _hidden.value = !_hidden.value
    }
}
