package com.maymoney.app.ui.feature.onboarding

import android.graphics.BlurMaskFilter
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * ابزار رسم CSS برای صفحه‌های اجرای اول (217/235 WebView): `linear-gradient(<angle>)`، `radial-gradient(... at x% y%)` با اندازهٔ
 * `farthest-corner`، و `box-shadow` بیرونی (Gaussian با sigma = blur / 2). RTL هیچ‌کدام را آینه نمی‌کند (مثل CSS).
 */
internal object OnboardingDraw {
    /** `linear-gradient(angle, stops)`: خط گرادیان از مرکز، طولش `|w sin a| + |h cos a|` (۰deg = رو به بالا). */
    fun linear(angleDeg: Float, size: Size, vararg stops: Pair<Float, Color>): Brush {
        val a = angleDeg / 180f * PI.toFloat()
        val dx = sin(a)
        val dy = -cos(a)
        val half = (abs(size.width * dx) + abs(size.height * dy)) / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        return Brush.linearGradient(
            *stops,
            start = Offset(c.x - dx * half, c.y - dy * half),
            end = Offset(c.x + dx * half, c.y + dy * half),
        )
    }

    /**
     * `radial-gradient(ellipse|circle at fx fy, color, transparent stop)` با `farthest-corner`. شفاف = همان رنگ با آلفای ۰ (درون‌یابی
     * premultiplied CSS).
     */
    fun DrawScope.radialGlow(fx: Float, fy: Float, color: Color, stop: Float, circle: Boolean) {
        val cx = size.width * fx
        val cy = size.height * fy
        val farX = max(cx, size.width - cx)
        val farY = max(cy, size.height - cy)
        val rx: Float
        val ry: Float
        if (circle) {
            rx = hypot(farX, farY)
            ry = rx
        } else {
            rx = farX * sqrt(2f)
            ry = farY * sqrt(2f)
        }
        val brush = Brush.radialGradient(
            0f to color, stop to color.copy(alpha = 0f), 1f to color.copy(alpha = 0f),
            center = Offset(cx, cy), radius = rx,
        )
        scale(1f, ry / rx, pivot = Offset(cx, cy)) {
            drawRect(brush, topLeft = Offset(0f, (cy - (cy) * rx / ry)), size = Size(size.width, size.height * rx / ry))
        }
    }

    /** `box-shadow: 0 y blur color` زیر یک جعبهٔ گرد. */
    fun Modifier.cssShadow(color: Color, offsetY: Dp, blur: Dp, radius: Dp): Modifier = this.drawBehind {
        val sigma = blur.toPx() / 2f
        if (sigma <= 0f || color.alpha == 0f) return@drawBehind
        drawIntoCanvas { canvas ->
            val paint = Paint()
            val frame = paint.asFrameworkPaint()
            frame.isAntiAlias = true
            frame.color = color.toArgb()
            // BlurMaskFilter: sigma = radius × 0.57735 + 0.5 (Skia).
            frame.maskFilter = BlurMaskFilter(max((sigma - 0.5f) / 0.57735f, 0.1f), BlurMaskFilter.Blur.NORMAL)
            val r = radius.toPx()
            canvas.drawRoundRect(0f, offsetY.toPx(), size.width, size.height + offsetY.toPx(), r, r, paint)
        }
    }

    /** حلقهٔ `outline: w solid color` با فاصلهٔ [offset] بیرون جعبهٔ گرد. */
    fun Modifier.cssOutline(color: Color, width: Dp, offset: Dp, radius: Dp): Modifier = this.drawBehind {
        val w = width.toPx()
        val o = offset.toPx() + w / 2f
        drawRoundRect(
            color = color,
            topLeft = Offset(-o, -o),
            size = Size(size.width + 2 * o, size.height + 2 * o),
            cornerRadius = CornerRadius(radius.toPx() + o),
            style = Stroke(w),
        )
    }
}
