package com.maymoney.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** ارتفاع CSS ثابت (dp، کسری) یک فرزند [WebFracColumn]. */
private data class WebCssHeight(val height: Float)

/**
 * ارتفاع CSS فرزندی که n سطر/ردیف هم‌اندازه دارد (متن `webLineBox` با [line] یا flex-wrap با ردیف [line] و فاصلهٔ [gap]):
 * n از ارتفاع اندازه‌گیری‌شده (px صحیح) پیدا و ارتفاع کسری n × line + (n − 1) × gap به کار می‌رود.
 */
private data class WebCssLines(val line: Float, val gap: Float)

/** ارتفاع CSS ثابت این فرزند در [WebFracColumn] (بی آن ارتفاع اندازه‌گیری‌شده به کار می‌رود). */
fun Modifier.cssHeight(height: Float): Modifier = this.layoutId(WebCssHeight(height))

/** ارتفاع CSS این فرزند چندسطری در [WebFracColumn]: n × [line] + (n − 1) × [gap]. */
fun Modifier.cssLines(line: Float, gap: Float = 0f): Modifier = this.layoutId(WebCssLines(line, gap))

/** فاصلهٔ کسری CSS (`mb-*`، `space-y-*`، padding) میان فرزندان [WebFracColumn]. */
@Composable
fun CssGap(height: Float) = Box(Modifier.cssHeight(height))

/**
 * ستون با جای کسری فرزندان (درس ۳ A-1، همان `FracColumn` وام‌ها/`CardStack` چک‌ها برای صفحه‌های A-4): جای هر فرزند جمع ارتفاع‌های
 * CSS قبلی است و فقط هنگام گذاشتن گرد می‌شود؛ پس گرد کردن px هر فاصله/جعبه در ۳x (۱۱٫۲۵ ⇒ ۳۴px، ۹٫۳۷۵ ⇒ ۲۸px) روی هم جمع
 * نمی‌شود. فرزند با [cssHeight]/[cssLines] ارتفاع کسری CSS خود را می‌گیرد و بقیه ارتفاع اندازه‌گیری‌شده را.
 */
@Composable
fun WebFracColumn(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)
        val placeables = measurables.map { it.measure(childConstraints) }
        var y = 0f
        val tops = IntArray(placeables.size)
        measurables.forEachIndexed { i, m ->
            tops[i] = y.roundToInt()
            val measured = placeables[i].height
            y += when (val id = m.layoutId) {
                is WebCssHeight -> id.height.dp.toPx()
                is WebCssLines -> if (measured == 0) 0f else {
                    val n = ((measured.toDp().value + id.gap) / (id.line + id.gap)).roundToInt().coerceAtLeast(1)
                    (n * id.line + (n - 1) * id.gap).dp.toPx()
                }
                else -> measured.toFloat()
            }
        }
        // پهنا مثل `Column`: پهن‌ترین فرزند (برای پر کردن عرض `fillMaxWidth` بدهید).
        val width = (placeables.maxOfOrNull { it.width } ?: 0).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = y.roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            placeables.forEachIndexed { i, pl -> pl.place(horizontalAlignment.align(pl.width, width, layoutDirection), tops[i]) }
        }
    }
}
