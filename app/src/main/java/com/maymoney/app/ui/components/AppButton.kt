package com.maymoney.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.motion.pressScale
import com.maymoney.app.ui.motion.rememberPressSource
import com.maymoney.app.ui.theme.Vazirmatn

/** گونه‌های دکمهٔ مشترک (نمونهٔ طراحی مالک ۲۰۲۶-۱۲-۳۰). */
enum class AppButtonKind {
    /** رنگ اصلی با گرادیان بسیار ملایم و سایهٔ نرم. */
    Primary,

    /** «تُنال»: ته‌رنگ روشن رنگ اصلی، بی حاشیه. */
    Secondary,

    /** حذف/خطر عادی: ته‌رنگ قرمز روشن با متن قرمز. */
    Destructive,

    /** فقط تأیید نهایی حذف: قرمز پُر. */
    DestructiveConfirm,
}

/** اندازه‌ها و رنگ‌های مشترک دکمه‌ها و کارت‌ها. */
object AppButtonDefaults {
    val Height: Dp = 52.dp
    val Radius: Dp = 14.dp

    /** گوشهٔ کارت‌ها، هم‌خوان با دکمه‌ها. */
    val CardRadius: Dp = 16.dp
    val CardShape = RoundedCornerShape(CardRadius)

    /** فیروزه‌ای برنامه (emerald-500 WebView). */
    val Primary = Color(0xFF10B981)
    val OnPrimary = Color.White
    val Danger = Color(0xFFF43F5E)
    val DangerText = Color(0xFFFB7185)
    val DangerSolid = Color(0xFFE11D48)
}

/**
 * دکمهٔ مشترک: ۵۲dp، گوشهٔ ۱۴، بازخورد فشردن (۰٫۹۷ با فنر). [primary]/[onPrimary] رنگ اصلی صفحه (مثلاً سبز دریافت، قرمز
 * پرداخت، آبی انتقال در فرم ثبت). غیرفعال ⇒ کم‌رنگ و بی سایه. متن [label] برای دسترس‌پذیری و آزمون‌ها همان متن قبلی است.
 */
@Composable
fun AppButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: AppButtonKind = AppButtonKind.Primary,
    enabled: Boolean = true,
    primary: Color = AppButtonDefaults.Primary,
    onPrimary: Color = AppButtonDefaults.OnPrimary,
    height: Dp = AppButtonDefaults.Height,
    textSize: Float = 14f,
    leading: (@Composable (Color) -> Unit)? = null,
    trailing: (@Composable (Color) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(AppButtonDefaults.Radius)
    val source = rememberPressSource()
    val content: Color
    val background: Modifier
    var elevated = false
    when (kind) {
        AppButtonKind.Primary -> {
            content = onPrimary
            background = Modifier.background(Brush.verticalGradient(listOf(lerp(primary, Color.White, 0.10f), primary)))
            elevated = enabled
        }
        AppButtonKind.Secondary -> {
            content = primary
            background = Modifier.background(primary.copy(alpha = 0.14f))
        }
        AppButtonKind.Destructive -> {
            content = AppButtonDefaults.DangerText
            background = Modifier.background(AppButtonDefaults.Danger.copy(alpha = 0.14f))
        }
        AppButtonKind.DestructiveConfirm -> {
            content = Color.White
            background = Modifier.background(Brush.verticalGradient(listOf(lerp(AppButtonDefaults.DangerSolid, Color.White, 0.08f), AppButtonDefaults.DangerSolid)))
            elevated = enabled
        }
    }
    val glow = if (kind == AppButtonKind.DestructiveConfirm) AppButtonDefaults.DangerSolid else primary
    Row(
        modifier
            .pressScale(source)
            .alpha(if (enabled) 1f else 0.45f)
            .height(height)
            .then(if (elevated) Modifier.shadow(6.dp, shape, clip = false, ambientColor = glow.copy(alpha = 0.35f), spotColor = glow.copy(alpha = 0.35f)) else Modifier)
            .clip(shape)
            .then(background)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke(content)
        Text(
            label,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = Vazirmatn,
                fontWeight = FontWeight.Bold,
                fontSize = textSize.sp,
                lineHeight = (textSize * 1.5f).sp,
                color = content,
                textDirection = TextDirection.Rtl,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
        )
        trailing?.invoke(content)
    }
}

/**
 * UI-M5 (نمونهٔ طراحی ۵): سطح دکمهٔ اصلی هم‌سبک [AppButton] برای دکمه‌هایی که چیدمان/اندازهٔ خودشان را نگه می‌دارند — گرادیان بسیار ملایم
 * عمودی از [color] و سایهٔ نرم هم‌رنگ؛ بی حاشیه. غیرفعال ⇒ بی سایه. اندازه و padding را عوض نمی‌کند.
 */
fun Modifier.appButtonSurface(color: Color, shape: androidx.compose.ui.graphics.Shape, enabled: Boolean = true): Modifier = this
    .then(if (enabled) Modifier.shadow(6.dp, shape, clip = false, ambientColor = color.copy(alpha = 0.35f), spotColor = color.copy(alpha = 0.35f)) else Modifier)
    .clip(shape)
    .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.10f), color)))

/** UI-M5: سطح دکمهٔ ثانویهٔ «تُنال» هم‌سبک [AppButtonKind.Secondary] — ته‌رنگ [color] بی حاشیه. */
fun Modifier.appButtonTonal(color: Color, shape: androidx.compose.ui.graphics.Shape): Modifier = this.clip(shape).background(color.copy(alpha = 0.14f))
