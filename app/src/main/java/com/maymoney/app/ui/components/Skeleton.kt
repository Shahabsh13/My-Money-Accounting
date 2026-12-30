package com.maymoney.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.maymoney.app.ui.motion.Motion

/**
 * D7 (نمونهٔ طراحی ۲، UI-M2): درخشش اسکلت بارگذاری روشن/خاموش. آزمون‌ها یا پیش‌نمایش می‌توانند خاموشش کنند؛ با «مقیاس مدت انیمیشن» صفر
 * سیستم هم خاموش است ([Motion.animationsEnabled]). خاموش ⇒ همان رنگ پایه، بی هیچ حرکت بی‌پایان.
 */
val LocalShimmerEnabled = staticCompositionLocalOf { true }

/**
 * جعبهٔ اسکلت: رنگ [base] با نوار درخشان [highlight] که هر [Motion.SHIMMER_MS] یک بار از راست به چپ (جهت خواندن فارسی) می‌گذرد.
 * فقط رسم است (`drawWithCache`، بی لایهٔ گرافیکی جدا) تا روی بوم نرم‌افزاری عکس‌های آزمون هم کشیده شود.
 */
@Composable
fun Modifier.skeleton(shape: Shape, base: Color, highlight: Color): Modifier {
    val context = LocalContext.current
    val animated = LocalShimmerEnabled.current && !LocalInspectionMode.current && remember(context) { Motion.animationsEnabled(context) }
    val clipped = this.clip(shape)
    if (!animated) return clipped.background(base)
    val transition = rememberInfiniteTransition(label = "skeleton")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Motion.SHIMMER_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "skeleton-progress",
    )
    return clipped.drawWithCache {
        val band = size.width * 0.6f
        // از بیرون راست تا بیرون چپ.
        val x = size.width + band - progress * (size.width + 2 * band)
        val brush = Brush.linearGradient(listOf(base, highlight, base), start = Offset(x, 0f), end = Offset(x + band, 0f))
        onDrawBehind {
            drawRect(base)
            drawRect(brush)
        }
    }
}
