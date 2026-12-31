package com.maymoney.app.ui.feature.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.fiscal.FT

/**
 * صفحهٔ قفل شروع (`#hesabno-app-lock-overlay` در 067 با قواعد لایهٔ تمام‌صفحهٔ WebView؛ اندازه‌ها از computed style مرجع موبایل
 * `docs/references/lock/`، rem = ۱۵px): جعبهٔ نماد اثر انگشت ۵۲٫۵ در لبهٔ بالا (گوشهٔ ۱۵)، عنوان ۱۵/۲۲٫۵، زیرعنوان ۱۱٫۲۵/۱۵، چهار
 * نقطهٔ ۱۳٫۱ (پر: بنفش و ۱۱۰٪)، پیام خطا ۱۱/۱۶٫۵، فاصله‌های `space-y-5` (۱۸٫۷۵)؛ صفحه‌کلید ۳ستونه با ارتفاع ۴۵ و فاصلهٔ ۹٫۴ چسبیده
 * به پایین (`margin-top:auto`) و دکمهٔ «بازگشایی با اثر انگشت» ۳۵٫۸ تمام‌عرض. مثل مرجع لایهٔ تمام‌صفحه padding ندارد (کلاس
 * `hesabno-fullpage-layer` padding/max-width نوشته‌شده را صفر می‌کند).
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
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: قفل و اجرای اول رنگ و متن خودشان را نگه می‌دارند (بی سبک مبلغ مشترک).
        com.maymoney.app.ui.feature.home.LocalAmountStyling provides false,
    ) {
        Column(
            // لایهٔ modal: لمس‌ها به صفحه‌های زیر نمی‌رسند (`inert` روی #root در 237).
            Modifier.fillMaxSize().background(p.Page)
                .pointerInput(Unit) { detectTapGestures { } },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val iconShape = RoundedCornerShape(15.dp)
            Box(
                Modifier.size(52.5.dp).clip(iconShape).background(p.IconBg).border(1.dp, p.IconBorder, iconShape),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.Fingerprint, 28.dp, p.Icon) }
            Spacer(Modifier.height(18.75.dp))
            FT(t.title, 15f, p.Title, FontWeight.Bold, 22.5f, align = TextAlign.Center)
            Spacer(Modifier.height(3.75.dp))
            FT(t.subtitle, 11.25f, p.Sub, FontWeight.Normal, 15f, mono = true, align = TextAlign.Center)
            Spacer(Modifier.height(18.75.dp))
            // نقطه‌ها `dir="ltr"`: پرشدن از چپ.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    Modifier.height(20.625.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.25.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(4) { i -> Dot(filled = state.enteredCount > i, error = state.error, p = p) }
                }
            }
            Spacer(Modifier.height(18.75.dp))
            if (state.error) {
                FT(t.error, 11f, p.Error, FontWeight.Bold, 16.5f, mono = true, align = TextAlign.Center)
                Spacer(Modifier.height(18.75.dp))
            }
            Spacer(Modifier.weight(1f))
            Keypad(t, p, state.pristine, onKey)
            if (state.biometric) {
                Spacer(Modifier.height(18.75.dp))
                val shape = RoundedCornerShape(15.dp)
                Row(
                    Modifier.fillMaxWidth().height(35.75.dp).clip(shape).background(p.BioBg).border(1.dp, p.BioBorder, shape)
                        .semantics(mergeDescendants = true) { role = Role.Button }
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onBiometric),
                    horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(Lucide.Fingerprint, 15.dp, p.BioText)
                    FT(t.biometricButton, 11.25f, p.BioText, FontWeight.Bold, 15f)
                }
            }
        }
    }
}

/** نقطهٔ ۱۳٫۱۲۵ (`w-3.5`): پر = بنفش با `scale-110` (۱۴٫۴)، خطا = صورتی ۴۰٪ با حاشیه، خالی = خاکستری با حاشیه. */
@Composable
private fun Dot(filled: Boolean, error: Boolean, p: LaunchLockPalette) {
    Box(Modifier.size(13.125.dp), contentAlignment = Alignment.Center) {
        if (filled) {
            Box(Modifier.size(14.4375.dp).clip(CircleShape).background(p.DotOn))
        } else {
            val bg = if (error) p.DotErr else p.DotOff
            val border = if (error) p.DotErrBorder else p.DotOffBorder
            Box(Modifier.size(13.125.dp).clip(CircleShape).background(bg).border(1.dp, border, CircleShape))
        }
    }
}

/**
 * `grid grid-cols-3 gap-2.5 pt-1` با `dir="ltr"`: کلیدهای ۴۵ بلند (گوشهٔ ۱۵، `font-mono font-black` ۱۵/۲۲٫۵؛ «⌫» ۱۳٫۱۲۵/۱۸٫۷۵).
 * [pristine]: حلقهٔ فوکوس Chromium روی «۱» تا نخستین لمس.
 */
@Composable
private fun Keypad(t: LaunchLockTexts, p: LaunchLockPalette, pristine: Boolean, onKey: (String) -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            Modifier.fillMaxWidth().padding(top = 3.75.dp),
            verticalArrangement = Arrangement.spacedBy(9.375.dp),
        ) {
            t.keys.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                    row.forEach { (id, label) ->
                        val cell = Modifier.weight(1f).height(45.dp)
                        if (id.isEmpty()) {
                            Spacer(cell)
                        } else {
                            Key(id, label, id == t.backKey, p, ring = pristine && id == t.keys.first().first, modifier = cell, onKey = onKey)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Key(id: String, label: String, back: Boolean, p: LaunchLockPalette, ring: Boolean, modifier: Modifier, onKey: (String) -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier
            .drawBehind {
                if (ring) {
                    val w = 1.dp.toPx()
                    drawRoundRect(p.FocusOuter, Offset(-w / 2, -w / 2), Size(size.width + w, size.height + w), CornerRadius(15.dp.toPx() + w / 2), style = Stroke(w))
                }
            }
            .clip(shape).background(p.Key).border(1.dp, p.KeyBorder, shape)
            .drawWithContent {
                drawContent()
                if (ring) {
                    val w = 2.dp.toPx()
                    drawRoundRect(p.FocusInner, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(15.dp.toPx() - w / 2), style = Stroke(w))
                }
            }
            .semantics(mergeDescendants = true) { role = Role.Button; if (back) contentDescription = "⌫" }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onKey(id) },
        contentAlignment = Alignment.Center,
    ) {
        if (back) {
            FT(label, 13.125f, p.BackKeyText, FontWeight.Bold, 18.75f, mono = true)
        } else {
            FT(label, 15f, p.KeyText, FontWeight.Bold, 22.5f, mono = true)
        }
    }
}
