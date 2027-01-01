package com.maymoney.app.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * B234 (۲۰۲۷-۰۱-۰۱): لایهٔ منوهای ⋮ فهرست‌ها — منو **بیرون از کارت و فهرست** و روی همهٔ کارت‌ها کشیده می‌شود (مثل Popup، ولی در
 * همان پنجره تا پرده، Back و تصویرهای آزمون یکی بمانند). پیش‌تر منوی ⋮ «سرفصل حساب‌ها» درون کارت (با `clip` سایهٔ `softCard`) و
 * درون ردیف `LazyColumn` بود و `zIndex` میان ردیف‌های فهرست اثر ندارد ⇒ فقط باریکه‌ای از منو زیر کارت دیده می‌شد و کارت بعدی رویش
 * می‌افتاد. جای منو با [OverflowMenuPlacement] (زیر دکمه، نزدیک پایین رو به بالا). لمس بیرون منو ⇒ بستن.
 */
@Stable
class OverflowMenuLayerState {
    internal class Entry(val owner: Any, val anchor: Rect, val onDismiss: () -> Unit, val content: @Composable () -> Unit)

    internal var entry by mutableStateOf<Entry?>(null)

    internal fun show(e: Entry) {
        entry = e
    }

    internal fun hide(owner: Any) {
        if (entry?.owner === owner) entry = null
    }
}

val LocalOverflowMenuLayer = staticCompositionLocalOf<OverflowMenuLayerState?> { null }

const val OVERFLOW_MENU_TAG = "overflow-menu"

/** ریشهٔ صفحه: [content] و بالای آن منوی باز. [bottomReserve] جای ثابت پایین (نوار زبانه‌ها) که منو رویش باز نمی‌شود. */
@Composable
fun OverflowMenuLayer(modifier: Modifier = Modifier, bottomReserve: Dp = 0.dp, content: @Composable () -> Unit) {
    val state = remember { OverflowMenuLayerState() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { origin = it.positionInWindow() }) {
        CompositionLocalProvider(LocalOverflowMenuLayer provides state) { content() }
        val e = state.entry
        if (e != null) {
            Box(Modifier.fillMaxSize().zIndex(10f).pointerInput(e) { detectTapGestures { e.onDismiss() } })
            val density = LocalDensity.current
            Layout(content = e.content, modifier = Modifier.fillMaxSize().zIndex(11f).testTag(OVERFLOW_MENU_TAG)) { measurables, constraints ->
                val p = measurables.map { it.measure(Constraints()) }
                val menu = p.firstOrNull()
                layout(constraints.maxWidth, constraints.maxHeight) {
                    if (menu != null) {
                        val a = e.anchor.translate(-origin)
                        val spot = OverflowMenuPlacement.place(
                            OverflowMenuPlacement.Box(a.left, a.top, a.right, a.bottom), menu.width, menu.height,
                            constraints.maxWidth, constraints.maxHeight,
                            gap = with(density) { 4.dp.toPx() }, margin = with(density) { 8.dp.toPx() },
                            bottomReserve = with(density) { bottomReserve.toPx() },
                        )
                        menu.place(spot.x, spot.y)
                    }
                }
            }
        }
    }
}

/**
 * جای دکمهٔ ⋮ (دور همان دکمه): وقتی [open] است منو ([menu]) در [LocalOverflowMenuLayer] باز می‌شود. بی لایه (آزمون‌های قدیمی) ⇒
 * [fallback] همان رسم درون‌کارت پیشین.
 */
@Composable
fun OverflowMenuAnchor(
    open: Boolean,
    onDismiss: () -> Unit,
    menu: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val layer = LocalOverflowMenuLayer.current
    val owner = remember { Any() }
    var bounds by remember { mutableStateOf<Rect?>(null) }
    Box(modifier.onGloballyPositioned { bounds = it.boundsInWindow() }) {
        content()
        if (open && layer == null) fallback()
    }
    if (layer != null) {
        val b = bounds
        SideEffect { if (open && b != null) layer.show(OverflowMenuLayerState.Entry(owner, b, onDismiss, menu)) else layer.hide(owner) }
        DisposableEffect(layer) { onDispose { layer.hide(owner) } }
    }
}
