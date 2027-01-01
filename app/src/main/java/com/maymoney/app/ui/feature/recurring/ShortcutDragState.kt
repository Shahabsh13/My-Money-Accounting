package com.maymoney.app.ui.feature.recurring

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect

/**
 * B237 (۲۰۲۷-۰۱-۰۲): حالت کشیدن ردیف‌های «مدیریت میانبرها» (همان منطق `dragStart`/`dragOver`/`dragEnd` «تنظیمات صفحه اول»): ردیف در
 * حال کشیدن ([dragging]) و ردیف زیر انگشت ([target]) با جای قلم؛ [rows] جای هر ردیف در ریشه (فقط برای پیدا کردن ردیف زیر انگشت).
 * رها کردن روی ردیف دیگری ⇒ [onMove] (مبدأ، مقصد).
 */
@Stable
class ShortcutDragState {
    var dragging by mutableStateOf<Int?>(null)
    var target by mutableStateOf<Int?>(null)
    val rows: MutableMap<Int, Rect> = HashMap()
    var onMove: (Int, Int) -> Unit = { _, _ -> }

    fun start(position: Int) {
        dragging = position
        target = null
    }

    /** ردیف زیر انگشت؛ فقط ردیفی جز خود ردیف کشیده‌شده. */
    fun over(position: Int?) {
        val from = dragging ?: return
        val next = position?.takeIf { it != from }
        if (next != target) target = next
    }

    fun end() {
        val from = dragging
        val to = target
        dragging = null
        target = null
        if (from != null && to != null) onMove(from, to)
    }

    fun cancel() {
        dragging = null
        target = null
    }
}
