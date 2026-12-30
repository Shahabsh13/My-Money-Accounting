package com.maymoney.app.ui.feature.transactions

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn
import com.maymoney.app.ui.motion.swipeToDismiss
import androidx.compose.ui.platform.testTag

/** برچسب آزمون پیام کوتاه سراسری (N11/B188). */
const val TOAST_TAG = "transaction-toast"

/** رنگ‌های ثابت `.hn-toast` (235؛ در هر دو تم یکسان، مرجع `tx-undo-toast`/`tx-edit-toast`). */
private val ToastBg = Color(28, 25, 23).copy(alpha = 0.97f)
private val ToastBorder = Color(120, 113, 108).copy(alpha = 0.35f)
private val ToastText = Color(0xFFF5F5F4)
private val ToastAccent = Color(0xFF34D399)
private val ToastButtonBg = Color(16, 185, 129).copy(alpha = 0.15f)

private fun toastStyle(size: Float, color: Color, weight: FontWeight, lineHeight: Float) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    color = color,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebMetrics.Motion,
)

/**
 * پیام کوتاه `.hn-toast` (078 + 235): پایین صفحه با فاصلهٔ ۸۸ از لبه (بالای نوار پایین)، عرض `min(92vw, 420px)`، `r=16`، متن ۱۳ با
 * `line-height: 1.6`، دکمهٔ «برگرداندن» (فقط [TransactionToastUi.undo]) و نوار پیشرفت ۳px که در [TransactionToastUi.durationMs]
 * از راست جمع می‌شود. پس از پایان زمان [onDone]؛ «برگرداندن» [onUndo] و سپس [onDone]. **N11/B188:** کشیدن افقی (مثل `pointermove`
 * اسکریپت 078: بیش از ۷۰، کدری `max(0.2, 1 - |dx|/250)`) یا رو به پایین پیام را پیش از پایان زمان می‌بندد ([onDone])؛ زمان‌سنج
 * می‌ماند. [progress] برای تصویر آزمون: کسر ثابت نوار (null یعنی متحرک).
 */
@Composable
fun TransactionToast(
    toast: TransactionToastUi,
    onUndo: (TransactionToastUi) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
) {
    val bar = remember(toast.id) { Animatable(progress ?: 1f) }
    LaunchedEffect(toast.id) {
        if (progress == null) {
            bar.animateTo(0f, tween(toast.durationMs.toInt(), easing = LinearEasing))
            onDone()
        }
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        val shape = RoundedCornerShape(16.dp)
        Column(
            modifier.widthIn(max = 420.dp).fillMaxWidth(0.92f)
                .swipeToDismiss(toast.id, onDone)
                .clip(shape).background(ToastBg).border(1.dp, ToastBorder, shape)
                .testTag(TOAST_TAG),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, top = 13.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(toast.text, Modifier.weight(1f), style = toastStyle(13f, ToastText, FontWeight.Normal, 20.8f))
                if (toast.hasUndo) {
                    Box(
                        Modifier.clip(RoundedCornerShape(10.dp)).background(ToastButtonBg).clickable { onUndo(toast); onDone() }
                            .padding(horizontal = 12.dp, vertical = 6.dp).semantics { contentDescription = "برگرداندن" },
                    ) { Text("برگرداندن", Modifier.webLineBox(12f, 18f), maxLines = 1, style = toastStyle(12f, ToastAccent, FontWeight.Bold, 18f)) }
                }
            }
            // `transform-origin: right` و `scaleX(1 → 0)`.
            Box(
                Modifier.padding(start = 1.dp, end = 1.dp, bottom = 1.dp).fillMaxWidth().height(3.dp)
                    .graphicsLayer {
                        scaleX = bar.value
                        transformOrigin = TransformOrigin(1f, 0.5f)
                    }
                    .background(ToastAccent),
            )
        }
    }
}
