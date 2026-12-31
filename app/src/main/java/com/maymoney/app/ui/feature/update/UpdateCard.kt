package com.maymoney.app.ui.feature.update

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.AppButton
import com.maymoney.app.ui.components.AppButtonKind
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.motion.Motion
import com.maymoney.app.ui.theme.Vazirmatn

const val UPDATE_CARD_TAG = "update-card"

private class UpdatePalette(light: Boolean) {
    val isLight = light
    val card = if (light) Color.White else Color(0xFF19202A)
    val title = if (light) Color(0xFF0F2A3A) else Color(0xFFF1F5F9)
    val text = if (light) Color(0xFF334155) else Color(0xFFCBD5E1)
    val muted = if (light) Color(0xFF64748B) else Color(0xFF94A3B8)
    val notesBg = if (light) Color(0xFFF4F8FA) else Color(0xFF20242B)
    val iconBg = if (light) Color(0xFFDCEFE7) else Color(0x1A00BC7D)
    val icon = if (light) Color(0xFF167257) else Color(0xFF00D492)
    val track = if (light) Color(0xFFE2E8F0) else Color(0xFF2C323B)
    val bar = Color(0xFF10B981)
    val warn = if (light) Color(0xFFB45309) else Color(0xFFFBBF24)
}

private fun st(size: Float, color: Color, weight: FontWeight, lineHeight: Float = size * 1.6f) = TextStyle(
    fontFamily = Vazirmatn, fontSize = size.sp, lineHeight = lineHeight.sp, color = color, fontWeight = weight, fontFeatureSettings = PROPORTIONAL_DIGITS,
)

/**
 * N30: کارت «نسخهٔ X آماده است» (پنجرهٔ وسط با پرده، حرکت `Motion.sheet`، هر دو تم): یادداشت‌های انتشار پیمایشی، نوار پیشرفت دانلود با
 * «لغو»، پیام نرم و دکمه‌های «دانلود و نصب»/«بعداً».
 */
@Composable
fun UpdateCard(state: UpdateUiState, onPrimary: () -> Unit, onLater: () -> Unit, onCancel: () -> Unit) {
    val p = UpdatePalette(state.themeRaw?.trim()?.trim('"') == "light")
    val density = LocalDensity.current
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, Motion.sheet()) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalDensity provides Density(density.density, fontScale = 1f)) {
        Box(
            Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(alpha = 0.5f), alpha = appear.value.coerceIn(0f, 1f)) }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    if (state.phase == UpdatePhase.IDLE) onLater()
                }
                .padding(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.fillMaxWidth().testTag(UPDATE_CARD_TAG)
                    .graphicsLayer {
                        val s = appear.value.coerceIn(0f, 1f)
                        alpha = s
                        translationY = (1f - appear.value).coerceAtLeast(0f) * 48.dp.toPx()
                    }
                    .softCard(p.isLight, RoundedCornerShape(24.dp), p.card)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(p.iconBg), contentAlignment = Alignment.Center) {
                        LucideIcon(Lucide.Download, 22.dp, p.icon)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.title, style = st(16f, p.title, FontWeight.Black))
                        Text("به‌روزرسانی My Money", style = st(11.5f, p.muted, FontWeight.Medium))
                    }
                }
                if (state.notes.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(14.dp)).background(p.notesBg)) {
                        Text(state.notes, style = st(12.5f, p.text, FontWeight.Normal, 21f), modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp))
                    }
                }
                if (state.phase == UpdatePhase.DOWNLOADING || (state.progress > 0f && state.phase != UpdatePhase.IDLE)) {
                    Spacer(Modifier.height(14.dp))
                    val shown by animateFloatAsState(state.progress, label = "update-progress")
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(p.track)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(shown.coerceIn(0f, 1f)).clip(CircleShape).background(p.bar))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(state.progressText, style = st(11f, p.muted, FontWeight.Medium))
                }
                if (state.phase == UpdatePhase.INSTALLING) {
                    Spacer(Modifier.height(12.dp))
                    Text("در حال آماده‌سازی نصب…", style = st(12f, p.muted, FontWeight.Medium))
                }
                state.message?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, style = st(12f, p.warn, FontWeight.Medium, 19f))
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.phase == UpdatePhase.DOWNLOADING) {
                        AppButton(UpdateViewModel.CANCEL, onCancel, Modifier.weight(1f), kind = AppButtonKind.Secondary)
                    } else {
                        AppButton(state.primaryLabel, onPrimary, Modifier.weight(1f), enabled = state.phase == UpdatePhase.IDLE)
                        AppButton(UpdateViewModel.LATER, onLater, Modifier.weight(0.7f), kind = AppButtonKind.Secondary, enabled = state.phase == UpdatePhase.IDLE)
                    }
                }
            }
        }
    }
}
