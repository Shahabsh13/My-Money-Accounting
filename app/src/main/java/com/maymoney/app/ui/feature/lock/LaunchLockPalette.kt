package com.maymoney.app.ui.feature.lock

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های صفحهٔ قفل (B211، بازطراحی تأییدشدهٔ مالک ۲۰۲۶-۱۲-۳۱ که قاعدهٔ «قفل رنگ خودش را نگه می‌دارد» UI-M5 را برای قفل کنار
 * گذاشت): زبان طراحی خانه در هر دو تم — زمینهٔ گرادیان ملایم سربرگ ⇒ بدنهٔ خانه، کلیدهای گرد روی سطح کارت (روشن سفید با سایهٔ نرم)،
 * نقطه‌های پر فیروزه‌ای برنامه، خطا صورتی خانه و اثر انگشت زمردی.
 */
internal class LaunchLockPalette private constructor(light: Boolean) {
    val light: Boolean = light
    val PageTop = if (light) Color(0xFFEEF3F6) else Color(0xFF181B20)
    val PageBottom = if (light) Color(0xFFDFE8EE) else Color(0xFF0B111A)
    val Title = if (light) Color(0xFF26343E) else Color(0xFFF8FAFC)
    val Sub = if (light) Color(0xFF475569) else Color(0xFF94A3B8)
    val DotOn = if (light) Color(0xFF2B806B) else Color(0xFF10B981)
    val DotOff = if (light) Color(0xFFC8D5DE) else Color(0xFF3A424E)
    val DotErr = if (light) Color(0xFFC91C36) else Color(0xFFFF637E)
    val Error = if (light) Color(0xFF9B1B33) else Color(0xFFFF637E)
    val Key = if (light) Color(0xFFFFFFFF) else Color(0xFF232830)
    val KeyText = if (light) Color(0xFF26343E) else Color(0xFFF8FAFC)
    val KeyIcon = if (light) Color(0xFF475569) else Color(0xFFCBD5E1)
    val Bio = if (light) Color(0xFF167257) else Color(0xFF5EE9B5)
    val BioBg = if (light) Color(0xFFE3F1EB) else Color(0x2600BC7D)

    companion object {
        private val DARK = LaunchLockPalette(light = false)
        private val LIGHT = LaunchLockPalette(light = true)
        fun forTheme(light: Boolean): LaunchLockPalette = if (light) LIGHT else DARK
    }
}
