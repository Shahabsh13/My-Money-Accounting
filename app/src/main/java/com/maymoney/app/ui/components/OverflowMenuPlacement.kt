package com.maymoney.app.ui.components

/**
 * B234 (۲۰۲۷-۰۱-۰۱): جای منوی ⋮/«…» روی لایهٔ بالای صفحه (مختصات همان لایه، پیکسل). لبهٔ چپ منو = لبهٔ چپ دکمه (در RTL گوشهٔ
 * انتهای کارت، مثل `absolute left-0` WebView) و درون صفحه با حاشیهٔ [margin]؛ زیر دکمه با فاصلهٔ [gap]، و اگر تا پایین ناحیه (منهای
 * [bottomReserve]، مثل نوار زبانه‌ها) جا نیست **رو به بالا** (بالای دکمه)؛ اگر آن‌جا هم جا نیست، تا جای ممکن بالا و درون صفحه.
 */
object OverflowMenuPlacement {
    data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float)

    data class Spot(val x: Int, val y: Int, val above: Boolean)

    fun place(
        anchor: Box,
        menuWidth: Int,
        menuHeight: Int,
        areaWidth: Int,
        areaHeight: Int,
        gap: Float,
        margin: Float,
        bottomReserve: Float = 0f,
    ): Spot {
        val maxX = (areaWidth - menuWidth - margin).coerceAtLeast(margin)
        val x = anchor.left.coerceIn(margin, maxX)
        val below = anchor.bottom + gap
        val limit = areaHeight - bottomReserve - margin
        if (below + menuHeight <= limit) return Spot(x.toInt(), below.toInt(), false)
        val above = anchor.top - gap - menuHeight
        if (above >= margin) return Spot(x.toInt(), above.toInt(), true)
        // هیچ‌کدام کامل جا نمی‌شود: پایین‌ترین جای ممکن که پایین منو بیرون نزند.
        val y = (limit - menuHeight).coerceAtLeast(margin)
        return Spot(x.toInt(), y.toInt(), y < anchor.top)
    }
}
