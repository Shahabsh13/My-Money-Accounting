package com.maymoney.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.R
import androidx.compose.foundation.isSystemInDarkTheme

/**
 * توکن‌های بصری استخراج‌شده از CSS فعلی برنامه (`webview-reference/assets/src/styles`).
 *
 * مقادیر از اعلان‌های واقعی همان فایل‌ها برداشته شده‌اند؛ منبع هر گروه در
 * `docs/design-tokens.md` ثبت شده است. اینجا هیچ رنگ «سلیقه‌ای» تعریف نشده است.
 */
object MayMoneyPalette {
    // تم روشن — پرکاربردترین مقادیر در استایل‌های برنامه
    val LightBackground = Color(0xFFF8FAFC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFF1F5F9)
    val LightOnBackground = Color(0xFF0F172A)
    val LightOnSurfaceVariant = Color(0xFF64748B)
    val LightOutline = Color(0xFFE2E8F0)
    val LightOutlineVariant = Color(0xFFCBD5E1)
    val LightPrimary = Color(0xFF047857)
    val LightPrimaryContainer = Color(0xFFD1FAE5)
    val LightOnPrimaryContainer = Color(0xFF064E3B)
    val LightSecondary = Color(0xFF10B981)
    val LightOnSecondary = Color(0xFF04231A)
    val LightError = Color(0xFFDC2626)

    // تم تیره — متغیرهای --bg/--card/--card2/--fg
    val DarkBackground = Color(0xFF0E1117)
    val DarkSurface = Color(0xFF171B24)
    val DarkSurfaceVariant = Color(0xFF1F2430)
    val DarkOnBackground = Color(0xFFEEF1F6)
    val DarkOnSurfaceVariant = Color(0xFFCBD5E1)
    val DarkOutline = Color(0xFF39414D)
    val DarkOutlineVariant = Color(0xFF2A3140)
    val DarkPrimary = Color(0xFF34D399)
    val DarkOnPrimary = Color(0xFF052E1F)
    val DarkPrimaryContainer = Color(0xFF047857)
    val DarkOnPrimaryContainer = Color(0xFFD1FAE5)
    val DarkError = Color(0xFFF87171)
}

/** فاصله‌های ۴dp پایه که در استایل‌ها با مقیاس ۰٫۲۵rem استفاده شده‌اند. */
object MayMoneySpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 20.dp
    val Xxl = 24.dp
}

/** شعاع گوشه‌های پرتکرار CSS: 12/13/14/16 و pill. */
object MayMoneyShapes {
    val Small = RoundedCornerShape(12.dp)
    val Medium = RoundedCornerShape(14.dp)
    val Large = RoundedCornerShape(16.dp)
    val Card = RoundedCornerShape(20.dp)
    val Pill = RoundedCornerShape(999.dp)
}

/**
 * فونت وزیرمتن از همان فایل‌های `assets/assets/fonts` پروژه به TTF تبدیل شده است
 * (`app/src/main/res/font/vazirmatn_*.ttf`) تا شکل حروف با نسخهٔ WebView یکی باشد.
 */
val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private val MayMoneyTypography = Typography(
    titleLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp),
)

private val MayMoneyLightColors = lightColorScheme(
    primary = MayMoneyPalette.LightPrimary,
    onPrimary = Color.White,
    primaryContainer = MayMoneyPalette.LightPrimaryContainer,
    onPrimaryContainer = MayMoneyPalette.LightOnPrimaryContainer,
    secondary = MayMoneyPalette.LightSecondary,
    onSecondary = MayMoneyPalette.LightOnSecondary,
    secondaryContainer = MayMoneyPalette.LightPrimaryContainer,
    onSecondaryContainer = MayMoneyPalette.LightOnPrimaryContainer,
    background = MayMoneyPalette.LightBackground,
    onBackground = MayMoneyPalette.LightOnBackground,
    surface = MayMoneyPalette.LightSurface,
    onSurface = MayMoneyPalette.LightOnBackground,
    surfaceVariant = MayMoneyPalette.LightSurfaceVariant,
    onSurfaceVariant = MayMoneyPalette.LightOnSurfaceVariant,
    outline = MayMoneyPalette.LightOutline,
    outlineVariant = MayMoneyPalette.LightOutlineVariant,
    error = MayMoneyPalette.LightError,
    onError = Color.White,
)

private val MayMoneyDarkColors = darkColorScheme(
    primary = MayMoneyPalette.DarkPrimary,
    onPrimary = MayMoneyPalette.DarkOnPrimary,
    primaryContainer = MayMoneyPalette.DarkPrimaryContainer,
    onPrimaryContainer = MayMoneyPalette.DarkOnPrimaryContainer,
    secondary = MayMoneyPalette.DarkPrimary,
    onSecondary = MayMoneyPalette.DarkOnPrimary,
    secondaryContainer = MayMoneyPalette.DarkPrimaryContainer,
    onSecondaryContainer = MayMoneyPalette.DarkOnPrimaryContainer,
    background = MayMoneyPalette.DarkBackground,
    onBackground = MayMoneyPalette.DarkOnBackground,
    surface = MayMoneyPalette.DarkSurface,
    onSurface = MayMoneyPalette.DarkOnBackground,
    surfaceVariant = MayMoneyPalette.DarkSurfaceVariant,
    onSurfaceVariant = MayMoneyPalette.DarkOnSurfaceVariant,
    outline = MayMoneyPalette.DarkOutline,
    outlineVariant = MayMoneyPalette.DarkOutlineVariant,
    error = MayMoneyPalette.DarkError,
    onError = Color(0xFF2A0A0A),
)

@Composable
fun MayMoneyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) MayMoneyDarkColors else MayMoneyLightColors,
        typography = MayMoneyTypography,
        shapes = Shapes(
            extraSmall = MayMoneyShapes.Small,
            small = MayMoneyShapes.Small,
            medium = MayMoneyShapes.Medium,
            large = MayMoneyShapes.Large,
            extraLarge = MayMoneyShapes.Card,
        ),
        content = content,
    )
}
