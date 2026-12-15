package com.maymoney.app.ui.feature.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.fiscal.FT
import com.maymoney.app.ui.feature.fiscal.fiscalBox
import com.maymoney.app.ui.feature.fiscal.fiscalStyle

/**
 * یک فیلد فرم پروفایل (`space-y-1`): برچسب ۱۱٫۲۵/۵۰۰/۱۵، ۳٫۷۵ فاصله و [ProfileInput].
 */
@Composable
internal fun ProfileFieldBlock(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    icon: Lucide,
    iconSize: Dp,
    description: String,
    p: ProfilePalette,
    modifier: Modifier = Modifier,
    ltr: Boolean = false,
    mono: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    invalid: Boolean = false,
) {
    Column(modifier) {
        FT(label, 11.25f, p.Label, FontWeight.Medium, 15f)
        Spacer(Modifier.height(3.75.dp))
        ProfileInput(value, onValue, placeholder, icon, iconSize, description, p, ltr, mono, keyboardType, invalid)
    }
}

/**
 * ورودی `rounded-xl pr-9 pl-3 py-2.5 text-xs` (۳۶٫۸ بلند): آیکون در ۱۱٫۲۵ از راست، متن ۱۲/۱۶. [ltr] برای موبایل و ایمیل که در
 * WebView چپ‌چین‌اند (`dir="ltr" text-left` ایمیل؛ `type="tel"` موبایل در مرجع هم چپ‌چین است)؛ [mono] = `font-mono` (وزیرمتن +
 * `tnum`). حلقهٔ ۱px بیرونی (`box-shadow 0 0 0 1px`): نامعتبر ⇒ صورتی همیشه، حتی با فوکوس (B11، تصمیم ۱۰)؛ وگرنه فوکوس ⇒
 * [ProfilePalette.FocusRing] (فقط تم روشن).
 */
@Composable
internal fun ProfileInput(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    icon: Lucide,
    iconSize: Dp,
    description: String,
    p: ProfilePalette,
    ltr: Boolean,
    mono: Boolean,
    keyboardType: KeyboardType,
    invalid: Boolean,
) {
    var focused by remember { mutableStateOf(false) }
    val ring: Color? = ProfilePalette.ring(p, invalid, focused)
    val shape = RoundedCornerShape(11.25.dp)
    Box(
        Modifier.fillMaxWidth().height(36.8.dp)
            .drawBehind {
                if (ring != null) {
                    val w = 1.dp.toPx()
                    drawRoundRect(
                        color = ring,
                        topLeft = Offset(-w / 2f, -w / 2f),
                        size = Size(size.width + w, size.height + w),
                        cornerRadius = CornerRadius(11.25.dp.toPx() + w / 2f),
                        style = Stroke(w),
                    )
                }
            }
            .fiscalBox(p.InputBg, p.InputBorder, shape),
    ) {
        LucideIcon(icon, iconSize, p.InputIcon, modifier = Modifier.align(AbsoluteAlignment.CenterRight).absolutePadding(right = 11.25.dp))
        // حاشیهٔ Compose روی محتوا کشیده می‌شود: ۱۱٫۲۵/۳۳٫۷۵ پدینگ CSS + ۱ حاشیه.
        Box(
            Modifier.fillMaxSize().absolutePadding(left = 12.25.dp, right = 34.75.dp),
            contentAlignment = if (ltr) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides if (ltr) LayoutDirection.Ltr else LayoutDirection.Rtl) {
                val align = if (ltr) TextAlign.Left else TextAlign.Right
                if (value.isEmpty()) FT(placeholder, 12f, p.Placeholder, FontWeight.Normal, 16f, mono = mono, align = align, modifier = Modifier.fillMaxWidth())
                BasicTextField(
                    value = value,
                    onValueChange = onValue,
                    singleLine = true,
                    textStyle = fiscalStyle(12f, p.InputText, FontWeight.Normal, 16f, mono = mono, align = align)
                        .copy(textDirection = if (ltr) TextDirection.Ltr else TextDirection.Rtl),
                    cursorBrush = SolidColor(p.InputText),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.semantics { contentDescription = description },
                )
            }
        }
    }
}
