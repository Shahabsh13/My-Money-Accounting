package com.maymoney.app.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.reflect.KProperty

/**
 * B231/B232 (۲۰۲۷-۰۱-۰۱): صفحهٔ فعال میزبان Native و «حافظهٔ» هر صفحه.
 *
 * - **B232:** هر صفحه در [RouteMemory] با کلید خودش نگه داشته می‌شود (`SaveableStateProvider`)، پس `rememberLazyListState`/
 *   `rememberScrollState` هر فهرست پس از برگشت از صفحهٔ زیرین (مثلاً «بیشتر» ⇐ «پشتیبان‌گیری و بازیابی») همان‌جا می‌ماند. رفتن **به جلو**
 *   ([RouteNav.FORWARD]) حافظهٔ صفحهٔ مقصد را پاک می‌کند (صفحهٔ تازه از بالا)؛ **برگشت** ([RouteNav.BACK]) آن را نگه می‌دارد.
 * - **B231:** جابه‌جایی با زبانه‌های پایین ([RouteNav.TAB]) مثل پیش زبانهٔ مقصد را تازه باز می‌کند و برای زبانهٔ ترک‌شده و زبانهٔ مقصد
 *   [onResetTab] را صدا می‌زند (ردیف باز «تراکنش‌ها» بسته می‌شود)؛ برگشت از صفحهٔ زیرین ردیف باز را نگه می‌دارد.
 *
 * پیش‌فرض نوع جابه‌جایی: مقصد زبانه ⇒ [RouteNav.BACK] (برگشت از صفحه‌های زیرین)، بقیه ⇒ [RouteNav.FORWARD]؛ جای دیگر با [mark] پیش از
 * جابه‌جایی. میزبان با `var screen by navigator` همان انتساب‌های پیشین `screen = …` را نگه می‌دارد.
 */
class RouteNavigator(
    initial: Int,
    private val tabs: Set<Int>,
    private val forget: (Int) -> Unit,
    private val onResetTab: (Int) -> Unit,
) {
    var screen: Int by mutableIntStateOf(initial)
        private set

    private var pending: RouteNav? = null

    /** نوع جابه‌جایی بعدی (فقط برای همان یک جابه‌جایی). */
    fun mark(nav: RouteNav) {
        pending = nav
    }

    fun go(target: Int) {
        val nav = pending ?: if (target in tabs) RouteNav.BACK else RouteNav.FORWARD
        pending = null
        val from = screen
        if (from != target) {
            when (nav) {
                RouteNav.BACK -> Unit
                RouteNav.FORWARD -> forget(target)
                RouteNav.TAB -> {
                    if (from in tabs) onResetTab(from)
                    forget(target)
                    if (target in tabs) onResetTab(target)
                }
            }
        }
        screen = target
    }

    operator fun getValue(thisRef: Any?, property: KProperty<*>): Int = screen

    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) = go(value)
}
