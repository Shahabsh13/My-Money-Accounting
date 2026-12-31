package com.maymoney.app.ui.feature.lock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.R
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.motion.Motion
import com.maymoney.app.ui.motion.pressScale
import com.maymoney.app.ui.motion.rememberHaptics
import com.maymoney.app.ui.motion.rememberPressSource

/**
 * صفحهٔ قفل (B211، بازطراحی تأییدشدهٔ مالک ۲۰۲۶-۱۲-۳۱؛ رفتار همان 067 WebView): هر دو تم با زبان طراحی خانه، چیدمان عمودی متوازن
 * (فضای خالی بالا و میان با وزن، نه یک شکاف بزرگ)، نشان برنامه + «قفل امنیتی برنامه» + زیرعنوان، چهار نقطهٔ PIN با پر شدن متحرک،
 * لرزش و لرزش لمسی سبک برای رمز نادرست، صفحه‌کلید گرد با حاشیهٔ کناری (کلیدها به لبه نمی‌چسبند)، بی حلقهٔ فوکوس روی «۱»، و
 * اثر انگشت و «⌫» در ردیف پایین کنار «۰» (بی نوار تمام‌عرض). insetها را ریشهٔ میزبان می‌دهد (B160). لایهٔ modal: لمس به صفحهٔ زیر
 * نمی‌رسد؛ Back را میزبان به بستن برنامه می‌دهد.
 */
@Composable
fun LaunchLockScreen(
    state: LaunchLockUiState,
    onKey: (String) -> Unit,
    onBiometric: () -> Unit,
) {
    if (!state.visible) return
    val p = LaunchLockPalette.forTheme(state.isLight)
    val t = state.texts
    val density = LocalDensity.current
    // B213: ورود نرم فقط پس از دکمهٔ قفل خانه؛ قفل هنگام باز شدن برنامه بی‌درنگ (هیچ قابی از دادهٔ زیرین دیده نمی‌شود).
    val enter = remember { Animatable(if (state.animatedEntry) 0f else 1f) }
    LaunchedEffect(Unit) { if (enter.value < 1f) enter.animateTo(1f, Motion.lockEnter()) }
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        // UI-M7: صفحهٔ قفل سبک مبلغ مشترک ندارد.
        com.maymoney.app.ui.feature.home.LocalAmountStyling provides false,
    ) {
        BoxWithConstraints(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    alpha = enter.value
                    val s = Motion.LOCK_ENTER_SCALE + (1f - Motion.LOCK_ENTER_SCALE) * enter.value
                    scaleX = s
                    scaleY = s
                }
                .background(Brush.verticalGradient(listOf(p.PageTop, p.PageBottom)))
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            // کلید گرد: بیشینه ۷۴، کوچک‌تر روی صفحهٔ کوتاه/باریک؛ حاشیهٔ کناری صفحه‌کلید دست‌کم ۳۶.
            val gap = 22.dp
            val key = minOf(74.dp, (maxWidth - 72.dp - gap * 2) / 3, (maxHeight - 330.dp) / 4.6f).coerceAtLeast(52.dp)
            Column(
                Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                Image(
                    painter = painterResource(R.mipmap.ic_launcher),
                    contentDescription = null,
                    modifier = Modifier.size(68.dp).shadow(10.dp, RoundedCornerShape(20.dp), clip = false, ambientColor = Color(0x55000000), spotColor = Color(0x55000000))
                        .clip(RoundedCornerShape(20.dp)),
                )
                Spacer(Modifier.height(18.dp))
                FT(t.title, 18f, p.Title, FontWeight.Bold, 27f, align = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                FT(t.subtitle, 12.5f, p.Sub, FontWeight.Normal, 19f, align = TextAlign.Center)
                Spacer(Modifier.height(28.dp))
                PinDots(state, p)
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(38.dp), contentAlignment = Alignment.TopCenter) {
                    val errorAlpha by animateFloatAsState(if (state.error) 1f else 0f, Motion.chevron(), label = "lock-error")
                    if (state.error || errorAlpha > 0.01f) {
                        Box(Modifier.graphicsLayer { alpha = errorAlpha }) {
                            FT(t.error, 11.5f, p.Error, FontWeight.Bold, 17f, align = TextAlign.Center, maxLines = 2)
                        }
                    }
                }
                Spacer(Modifier.weight(0.7f))
                Keypad(t, p, key, gap, state.biometric, onKey, onBiometric)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/** چهار نقطه (چپ ⇒ راست مثل `dir="ltr"` مرجع): پر شدن با فنر کوچک؛ رمز نادرست ⇒ صورتی، لرزش افقی و لرزش لمسی سبک. */
@Composable
private fun PinDots(state: LaunchLockUiState, p: LaunchLockPalette) {
    val haptics = rememberHaptics()
    val shake = remember { Animatable(0f) }
    LaunchedEffect(state.error) {
        if (state.error) {
            haptics.reject()
            shake.snapTo(0f)
            shake.animateTo(0f, Motion.lockShake())
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            Modifier.height(18.dp).graphicsLayer { translationX = shake.value * density },
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) { i -> Dot(filled = state.enteredCount > i, error = state.error, p = p) }
        }
    }
}

@Composable
private fun Dot(filled: Boolean, error: Boolean, p: LaunchLockPalette) {
    val scale by animateFloatAsState(if (filled) 1f else 0.78f, Motion.lockDot(), label = "pin-dot")
    val color by animateColorAsState(
        when {
            error -> p.DotErr
            filled -> p.DotOn
            else -> p.DotOff
        },
        Motion.chevron(),
        label = "pin-dot-color",
    )
    Box(Modifier.size(15.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape).background(color))
}

/**
 * شبکهٔ ۳ستونهٔ LTR ([LaunchLockTexts.keys])؛ خانهٔ دهم (پایین چپ) اثر انگشت وقتی روشن است، وگرنه خالی؛ «⌫» پایین راست کنار «۰».
 * کلیدها گرد با سایهٔ نرم کارت (هر دو تم) و فشردن ۰٫۹۲ با لرزش لمسی سبک.
 */
@Composable
private fun Keypad(
    t: LaunchLockTexts,
    p: LaunchLockPalette,
    size: Dp,
    gap: Dp,
    biometric: Boolean,
    onKey: (String) -> Unit,
    onBiometric: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            t.keys.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { (id, label) ->
                        when {
                            id.isEmpty() && biometric -> RoundKey(size, p, solid = false, description = t.biometricButton, onClick = onBiometric) {
                                Box(Modifier.size(size * 0.62f).clip(CircleShape).background(p.BioBg), contentAlignment = Alignment.Center) {
                                    LucideIcon(Lucide.Fingerprint, 24.dp, p.Bio)
                                }
                            }
                            id.isEmpty() -> Spacer(Modifier.size(size))
                            id == t.backKey -> RoundKey(size, p, solid = false, description = label, onClick = { onKey(id) }) {
                                LucideIcon(Lucide.Delete, 24.dp, p.KeyIcon)
                            }
                            else -> RoundKey(size, p, solid = true, description = null, onClick = { onKey(id) }) {
                                FT(label, 24f, p.KeyText, FontWeight.Medium, 32f)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundKey(
    size: Dp,
    p: LaunchLockPalette,
    solid: Boolean,
    description: String?,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val source = rememberPressSource()
    val haptics = rememberHaptics()
    Box(
        Modifier.pressScale(source, 0.92f).size(size)
            .then(if (solid) Modifier.softCard(p.light, CircleShape, p.Key) else Modifier.clip(CircleShape))
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (description != null) contentDescription = description
            }
            .clickable(interactionSource = source, indication = null) { haptics.tick(); onClick() },
        contentAlignment = Alignment.Center,
    ) { content() }
}
