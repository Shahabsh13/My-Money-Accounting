package com.maymoney.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

/**
 * B232: حافظهٔ وضعیت ذخیره‌پذیر هر صفحه (جای پیمایش `rememberLazyListState`/`rememberScrollState` و هر `rememberSaveable` درون آن) با
 * کلید صفحه — همان کاری که `NavHost` با `saveState` می‌کند. [Remember] دور محتوای هر صفحه؛ [forget] پیش از باز کردن تازهٔ صفحه.
 */
@Stable
class RouteMemory internal constructor(private val holder: SaveableStateHolder) {
    @Composable
    fun Remember(key: String, content: @Composable () -> Unit) = holder.SaveableStateProvider(key, content)

    fun forget(key: String) = holder.removeState(key)
}

@Composable
fun rememberRouteMemory(): RouteMemory {
    val holder = rememberSaveableStateHolder()
    return remember(holder) { RouteMemory(holder) }
}
