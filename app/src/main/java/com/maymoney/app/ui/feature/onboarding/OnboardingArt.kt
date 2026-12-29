package com.maymoney.app.ui.feature.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.min

/**
 * تصویرهای SVG چهار اسلاید تور معرفی (`slides[i].svg` در 217، viewBox 200×160، `width/height: 100%` با
 * `preserveAspectRatio` پیش‌فرض xMidYMid meet). عنصرها یک‌به‌یک: rect با rx، circle، path با stroke گرد؛ گرادیان‌های
 * `objectBoundingBox` (۰,۰)→(۱,۱) روی مستطیل‌های تقریباً مربع همان قطر جعبه‌اند. انیمیشن‌های `mockIn`/`introSheen` ایستا
 * (حالت پایانی/پنهان) رسم می‌شوند (مثل نقطهٔ pulse ایستای خانه؛ آزمون عکس با انیمیشن بی‌پایان بیکار نمی‌شود).
 */
@Composable
internal fun OnboardingArt(index: Int, modifier: Modifier = Modifier) {
    val paths = remember(index) { PATHS[index].map { (d, _) -> PathParser().parsePathString(d).toPath() } }
    Canvas(modifier) {
        val s = min(size.width / 200f, size.height / 160f)
        translate((size.width - 200f * s) / 2f, (size.height - 160f * s) / 2f) {
            scale(s, s, pivot = Offset.Zero) {
                frame()
                when (index) {
                    0 -> slide0(paths)
                    1 -> slide1(paths)
                    2 -> slide2(paths)
                    else -> slide3(paths)
                }
            }
        }
    }
}

private val FRAME_FROM = Color(0xFF134E4A)
private val FRAME_TO = Color(0xFF0F2A2E)
private val FRAME_STROKE = Color(0xFF2B5B58)
private val TILE = Color(0xFF0F2127)
private val TILE_STROKE = Color(0xFF244047)

/** مسیرهای هر اسلاید (d، رنگ stroke). */
private val PATHS: List<List<Pair<String, Color>>> = listOf(
    listOf("M52 116 L78 94 L100 104 L124 76 L148 86" to Color(0xFF6EE7B7), "M50 120 h100" to FRAME_STROKE),
    listOf(
        "M72 74 V52 M64 60 l8 -8 8 8" to Color(0xFF6EE7B7),
        "M128 50 V74 M120 66 l8 8 8 -8" to Color(0xFFFCD34D),
        "M80 128 l5 -5 5 5 5 -5 5 5 5 -5 5 5 5 -5 5 5 5 -5 5 5" to Color(0xFF0E6B58),
    ),
    listOf("M62 78 L86 62 L110 72 L134 50" to Color(0xFFA7F3D0), "M52 122 h100" to FRAME_STROKE),
    listOf("M125 42 v10 M120 47 h10" to Color(0xFFFBBF24), "M118 90 l8 8 M126 90 l-8 8" to Color(0xFF6EE7B7)),
)

private val ROUND = StrokeCap.Round
private fun stroke(w: Float, cap: StrokeCap = ROUND, join: StrokeJoin = StrokeJoin.Round) = Stroke(width = w, cap = cap, join = join)

/** `<rect x=35 y=8 width=130 height=134 rx=26 fill=url(#tN) stroke=#2b5b58 stroke-width=1.5>`. */
private fun DrawScope.frame() {
    roundRect(35f, 8f, 130f, 134f, 26f, Brush.linearGradient(listOf(FRAME_FROM, FRAME_TO), Offset(35f, 8f), Offset(165f, 142f)))
    roundRectStroke(35f, 8f, 130f, 134f, 26f, FRAME_STROKE, 1.5f)
}

private fun DrawScope.roundRect(x: Float, y: Float, w: Float, h: Float, r: Float, brush: Brush, alpha: Float = 1f) =
    drawRoundRect(brush, Offset(x, y), Size(w, h), CornerRadius(r), alpha = alpha)

private fun DrawScope.roundRect(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color, alpha: Float = 1f) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r), alpha = alpha)

private fun DrawScope.roundRectStroke(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color, width: Float) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r), style = Stroke(width))

private fun DrawScope.tile(x: Float, y: Float, w: Float, h: Float, r: Float) {
    roundRect(x, y, w, h, r, TILE)
    roundRectStroke(x, y, w, h, r, TILE_STROKE, 1f)
}

private fun DrawScope.slide0(p: List<Path>) {
    tile(52f, 26f, 26f, 18f, 7f)
    tile(82f, 26f, 26f, 18f, 7f)
    tile(112f, 26f, 26f, 18f, 7f)
    drawPath(p[0], PATHS[0][0].second, style = stroke(3f))
    drawCircle(Color(0xFF34D399), 4f, Offset(124f, 76f))
    drawPath(p[1], PATHS[0][1].second, style = stroke(2f))
}

private fun DrawScope.slide1(p: List<Path>) {
    drawCircle(Color(0xFF0D2527), 23f, Offset(72f, 62f))
    drawCircle(Color(0xFF10B981), 23f, Offset(72f, 62f), style = Stroke(2f))
    drawPath(p[0], PATHS[1][0].second, style = stroke(3f))
    drawCircle(Color(0xFF241B0C), 23f, Offset(128f, 62f))
    drawCircle(Color(0xFFF59E0B), 23f, Offset(128f, 62f), style = Stroke(2f))
    drawPath(p[1], PATHS[1][1].second, style = stroke(3f))
    roundRect(80f, 96f, 40f, 32f, 7f, Color(0xFFE8F4EF))
    roundRect(87f, 103f, 26f, 3f, 1.5f, Color(0xFF0E6B58), alpha = 0.5f)
    roundRect(87f, 110f, 18f, 3f, 1.5f, Color(0xFF0E6B58), alpha = 0.35f)
    // stroke پیش‌فرض SVG: سر butt و اتصال miter.
    drawPath(p[2], PATHS[1][2].second, style = Stroke(width = 2f, cap = StrokeCap.Butt, join = StrokeJoin.Miter))
}

private fun DrawScope.slide2(p: List<Path>) {
    fun bar(x: Float, y: Float, h: Float, alpha: Float) {
        // objectBoundingBox عمودی (۰,۰)→(۰,۱) روی همان میله.
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFF2DD4BF), Color(0xFF0D9488)), y, y + h),
            Offset(x, y), Size(16f, h), CornerRadius(5f), alpha = alpha,
        )
    }
    bar(56f, 84f, 36f, 0.55f)
    bar(80f, 68f, 52f, 0.8f)
    bar(104f, 90f, 30f, 1f)
    roundRect(128f, 58f, 16f, 62f, 5f, Color(0xFFFBBF24))
    drawPath(p[0], PATHS[2][0].second, style = stroke(2.5f))
    drawCircle(Color(0xFF6EE7B7), 3.5f, Offset(134f, 50f))
    drawPath(p[1], PATHS[2][1].second, style = stroke(2f))
}

private fun DrawScope.slide3(p: List<Path>) {
    tile(56f, 28f, 38f, 38f, 12f)
    tile(106f, 28f, 38f, 38f, 12f)
    tile(56f, 78f, 38f, 38f, 12f)
    tile(106f, 78f, 38f, 38f, 12f)
    drawCircle(Color(0xFF2DD4BF), 7f, Offset(75f, 47f), style = Stroke(2.5f))
    drawPath(p[0], PATHS[3][0].second, style = stroke(2.5f))
    drawRoundRect(Color(0xFFFB7185), Offset(70f, 92f), Size(10f, 10f), CornerRadius(3f), style = Stroke(2.5f))
    drawPath(p[1], PATHS[3][1].second, style = stroke(2.5f))
}
