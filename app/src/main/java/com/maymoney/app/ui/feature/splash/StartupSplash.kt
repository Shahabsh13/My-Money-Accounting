package com.maymoney.app.ui.feature.splash

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/**
 * B184 (گزارش گوشی مالک N5، ۲۰۲۶-۱۲-۳۰): پردهٔ آغاز متحرک WebView (`MainActivity.createStartupSplash` +
 * `startStartupSplashAnimation` + `AnimatedStartupLogoView` در `webview-reference/`) با همان زمان‌بندی: زمینهٔ #0C1F1D، دو حلقهٔ
 * تپنده (۱۵۴ و ۱۱۸dp؛ مقیاس ۰٫۷۲→۱٫۲۲ و ۰٫۷۸→۱٫۱۶، کدری ۰٫۷۲→۰، ۱۱۵۰ms، دومی با تأخیر ۴۳۰ms)، نشان ۱۱۲dp (گوشی کج با سه میلهٔ
 * موجی و نشان تیک، چرخهٔ ۱۲۵۰ms؛ تپش مقیاس/چرخش ۱۹۰۰ms) و «My Money» ۱۸sp. کمینه [MIN_MS]، بیشینه [MAX_MS]، محو ۲۴۰ms.
 *
 * B183 (N4): تا [ready] نشده (وضعیت اجرای اول — تور/فرم شروع یا خانه — معلوم نشده) کنار نمی‌رود، پس خانه پیش از تور معرفی دیده
 * نمی‌شود. فقط یک بار در عمر Activity ([rememberSaveable]).
 */
/** D1 (UI-M2): پرده کنار رفت (یا پیش‌تر در همین Activity رفته بود) ⇒ میزبان رنگ نوارهای سیستم را به صفحه می‌سپارد. */
val LocalSplashGone = androidx.compose.runtime.staticCompositionLocalOf<() -> Unit> { {} }

/**
 * B230 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱): کدری کنونی پرده برای میزبان نوارهای سیستم (۱ = پرده کامل، ۰ = رفته). در همان قاب انیمیشن محو
 * نوشته می‌شود تا نوارها هم‌زمان با پرده از سبز به رنگ صفحه بروند؛ null ⇒ میزبانی نیست (آزمون‌ها، پیش‌نمایش).
 */
val LocalSplashAlpha = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableFloatState?> { null }

@Composable
fun StartupSplash(ready: Boolean) {
    var gone by rememberSaveable { mutableStateOf(false) }
    // D1 (UI-M2): میزبان پس از کنار رفتن پرده رنگ نوارهای سیستم را به رنگ صفحه برمی‌گرداند ([LocalSplashGone]).
    val onGone = LocalSplashGone.current
    val shared = LocalSplashAlpha.current
    if (gone) {
        androidx.compose.runtime.SideEffect { shared?.floatValue = 0f; onGone() }
        return
    }
    val startedAt = remember { SystemClock.uptimeMillis() }
    val alpha = remember { Animatable(1f) }
    var timedOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(MAX_MS)
        timedOut = true
    }
    LaunchedEffect(ready || timedOut) {
        if (!(ready || timedOut)) return@LaunchedEffect
        delay(max(0L, MIN_MS - (SystemClock.uptimeMillis() - startedAt)))
        // B230: هر قاب محو، کدری پرده به میزبان نوارها می‌رسد (پیش از بازترکیب همان قاب).
        alpha.animateTo(0f, tween(FADE_MS)) { shared?.floatValue = value }
        shared?.floatValue = 0f
        gone = true
    }
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { this.alpha = alpha.value }
            .background(BACKGROUND)
            // overlay.setClickable(true): لمس‌ها به صفحهٔ زیر نمی‌رسند.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
            .testTag("startup-splash"),
        contentAlignment = Alignment.Center,
    ) {
        val pulse = rememberInfiniteTransition(label = "splash")
        val outerScale by pulse.animateFloat(0.72f, 1.22f, ring(0), label = "outer-scale")
        val outerAlpha by pulse.animateFloat(0.72f, 0f, ring(0), label = "outer-alpha")
        val innerScale by pulse.animateFloat(0.78f, 1.16f, ring(RING_DELAY_MS), label = "inner-scale")
        val innerAlpha by pulse.animateFloat(0.72f, 0f, ring(RING_DELAY_MS), label = "inner-alpha")
        val iconScale by pulse.animateFloat(
            1f, 1f,
            infiniteRepeatable(keyframes { durationMillis = ICON_MS; 0.96f at 0; 1.02f at ICON_MS / 3; 0.98f at ICON_MS * 2 / 3; 1f at ICON_MS }, RepeatMode.Restart),
            label = "icon-scale",
        )
        val iconRotation by pulse.animateFloat(
            0f, 0f,
            infiniteRepeatable(keyframes { durationMillis = ICON_MS; 0f at 0; -2.5f at ICON_MS / 3; 2.5f at ICON_MS * 2 / 3; 0f at ICON_MS }, RepeatMode.Restart),
            label = "icon-rotation",
        )
        val phase by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(LOGO_MS, easing = LinearEasing), RepeatMode.Restart), label = "logo-phase")
        Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(154.dp).graphicsLayer { scaleX = outerScale; scaleY = outerScale; this.alpha = outerAlpha }) {
                drawCircle(Color(0xFF39D6A2), radius = size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            }
            Canvas(Modifier.size(118.dp).graphicsLayer { scaleX = innerScale; scaleY = innerScale; this.alpha = innerAlpha }) {
                drawCircle(Color(0xFF7CE8C5), radius = size.minDimension / 2 - 0.5.dp.toPx(), style = Stroke(1.dp.toPx()))
            }
            Canvas(Modifier.size(112.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale; rotationZ = iconRotation }) { drawLogo(phase) }
        }
        Text(
            "My Money",
            // FrameLayout با CENTER_VERTICAL و topMargin=145: مرکز صفحه + ۱۴۵dp.
            Modifier.offset(y = 145.dp),
            style = TextStyle(color = Color(0xFFE6FFF5), fontSize = 18.sp, fontWeight = FontWeight.Bold),
        )
    }
}

private fun ring(delayMs: Int): InfiniteRepeatableSpec<Float> =
    infiniteRepeatable(tween(RING_MS, easing = LinearEasing), RepeatMode.Restart, initialStartOffset = StartOffset(delayMs))

/** همان شکل `AnimatedStartupLogoView.onDraw` (جعبهٔ ۱۹۲ واحدی). */
private fun DrawScope.drawLogo(phase: Float) {
    val k = size.minDimension / 192f
    val wave = sin(phase * PI * 2).toFloat()
    scale(k, k, pivot = Offset.Zero) {
        drawRoundRect(
            Brush.linearGradient(listOf(Color(0xFF123E3B), Color(0xFF0B2928)), start = Offset.Zero, end = Offset(192f, 192f)),
            topLeft = Offset(5f, 5f), size = Size(182f, 182f), cornerRadius = CornerRadius(42f),
        )
        drawRoundRect(Color(0xFF245A54), Offset(12f, 12f), Size(168f, 168f), CornerRadius(38f), style = Stroke(1.5f))
        rotate(-9f + wave * 1.6f, pivot = Offset(88f, 91f)) {
            drawRoundRect(Color(0xFFBFE8D8), Offset(39f, 13f), Size(98f, 156f), CornerRadius(13f))
            drawRoundRect(Color(0xFF173D3A), Offset(44f, 20f), Size(88f, 140f), CornerRadius(7f))
            drawRoundRect(Color(0xFFE8F7EF), Offset(48f, 24f), Size(80f, 132f), CornerRadius(4f))
            drawRoundRect(Color(0xFF244E49), Offset(71f, 17f), Size(34f, 3f), CornerRadius(1.5f))
            drawRoundRect(Color(0xFF244E49), Offset(56f, 37f), Size(56f, 5f), CornerRadius(2f))
            drawRoundRect(Color(0xFF244E49), Offset(56f, 46f), Size(43f, 4f), CornerRadius(2f))
            val base = floatArrayOf(104f, 91f, 77f)
            val heights = floatArrayOf(27f, 39f, 51f)
            for (i in 0 until 3) {
                val bob = sin(phase * PI * 2 + i * 1.35).toFloat() * 5f
                val top = base[i] - heights[i] - bob
                drawRoundRect(
                    if (i == 2) Color(0xFF2A8273) else Color(0xFF5BB89B),
                    Offset(57f + i * 18f, top), Size(12f, 124f - top), CornerRadius(5f),
                )
            }
        }
        rotate(wave * 5f, pivot = Offset(145f, 123f)) {
            val lift = wave * 2.2f
            drawCircle(Color(0xFF3A9D87), 29f, Offset(145f, 123f + lift))
            drawCircle(Color(0xFFBFE8D8), 25.5f, Offset(145f, 123f + lift), style = Stroke(2.5f))
            val check = Path().apply {
                moveTo(133f, 123f + lift)
                lineTo(141f, 131f + lift)
                lineTo(157f, 114f + lift)
            }
            drawPath(check, Color.White, style = Stroke(6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private val BACKGROUND = Color(0xFF0C1F1D)
private const val MIN_MS = 1350L
private const val MAX_MS = 8000L
private const val FADE_MS = 240
private const val RING_MS = 1150
private const val RING_DELAY_MS = 430
private const val ICON_MS = 1900
private const val LOGO_MS = 1250
