package com.maymoney.app.ui.feature.budgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * ردیف `display:flex` با فرزندان `flex: 0 1 auto` و `min-width: auto` (فاز C، C-6): هر فرزند پهنای max-content خود را می‌گیرد؛ اگر
 * جا کم باشد کمبود به نسبت همان پهنا از همه کم می‌شود ولی هیچ فرزندی کمتر از min-content نمی‌شود (الگوریتم «resolve flexible
 * lengths» CSS با یخ‌زدن). سربرگ کارت بودجه با عنوان بلند مدل ۵۰-۳۰-۲۰ (عنوان، نشان درصد، «چرخشی» و ستون سقف/مانده) در WebView
 * همین‌طور می‌شکند. [alignment] `items-start` (Top) یا `items-center` (CenterVertically)؛ جای افقی با جهت چیدمان (RTL از راست).
 */
@Composable
internal fun CssShrinkRow(
    modifier: Modifier = Modifier,
    gap: Dp = 0.dp,
    alignment: Alignment.Vertical = Alignment.Top,
    /** `justify-between`: جای اضافه میان فرزندان پخش می‌شود (آخری به لبهٔ پایانی می‌چسبد). */
    justifyBetween: Boolean = false,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier, measurePolicy = CssShrinkPolicy(gap, alignment, justifyBetween))
}

private class CssShrinkPolicy(
    private val gap: Dp,
    private val alignment: Alignment.Vertical,
    private val justifyBetween: Boolean,
) : MeasurePolicy {
    /** پهنای هر فرزند در [available] (px). */
    private fun widths(max: List<Int>, min: List<Int>, available: Int): IntArray {
        val result = IntArray(max.size) { max[it] }
        if (max.sum() <= available) return result
        val frozen = BooleanArray(max.size)
        val target = DoubleArray(max.size) { max[it].toDouble() }
        while (true) {
            val unfrozen = max.indices.filter { !frozen[it] }
            if (unfrozen.isEmpty()) break
            val fixed = max.indices.filter { frozen[it] }.sumOf { target[it] }
            val basis = unfrozen.sumOf { max[it].toDouble() }
            val free = available - fixed - basis
            if (basis <= 0.0) break
            var violated = false
            for (i in unfrozen) {
                val t = max[i] + free * max[i] / basis
                target[i] = t
                if (t < min[i]) violated = true
            }
            if (!violated) break
            for (i in unfrozen) if (target[i] < min[i]) {
                target[i] = min[i].toDouble()
                frozen[i] = true
            }
        }
        for (i in result.indices) result[i] = target[i].roundToInt().coerceAtLeast(min[i].coerceAtMost(max[i]))
        return result
    }

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val gapPx = gap.roundToPx()
        val gaps = gapPx * (measurables.size - 1).coerceAtLeast(0)
        val available = if (constraints.hasBoundedWidth) constraints.maxWidth - gaps else Int.MAX_VALUE / 2
        val max = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val min = measurables.map { it.minIntrinsicWidth(Constraints.Infinity) }
        val w = widths(max, min, available)
        val placeables = measurables.mapIndexed { i, m -> m.measure(Constraints(minWidth = 0, maxWidth = w[i].coerceAtLeast(0))) }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placeables.sumOf { it.width } + gaps
        val height = (placeables.maxOfOrNull { it.height } ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)
        val extra = if (justifyBetween && measurables.size > 1 && constraints.hasBoundedWidth) (available - w.sum()).coerceAtLeast(0) else 0
        return layout(width, height) {
            var x = 0f
            placeables.forEachIndexed { i, p ->
                val y = alignment.align(p.height, height)
                val left = x.roundToInt()
                val px = if (layoutDirection == LayoutDirection.Rtl) width - left - p.width else left
                p.place(px, y)
                x += w[i] + gapPx + if (measurables.size > 1) extra.toFloat() / (measurables.size - 1) else 0f
            }
        }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.sumOf { it.maxIntrinsicWidth(height) } + gap.roundToPx() * (measurables.size - 1).coerceAtLeast(0)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.sumOf { it.minIntrinsicWidth(height) } + gap.roundToPx() * (measurables.size - 1).coerceAtLeast(0)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val gapPx = gap.roundToPx()
        val available = width - gapPx * (measurables.size - 1).coerceAtLeast(0)
        val w = widths(measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }, measurables.map { it.minIntrinsicWidth(Constraints.Infinity) }, available)
        return measurables.mapIndexed { i, m -> m.minIntrinsicHeight(w[i]) }.maxOrNull() ?: 0
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        minIntrinsicHeight(measurables, width)
}
