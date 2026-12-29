package com.maymoney.app.ui.feature.lock

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های قفل شروع از computed style مرجع موبایل (`tools/reference-capture/screens/launch-lock.cjs`، ۲۰۲۶-۱۲-۲۹؛ oklch/oklab تیلویند ۴
 * به sRGB). تم روشن همان قواعد سراسری روشن WebView است.
 */
internal class LaunchLockPalette private constructor(light: Boolean) {
    val Page = if (light) Color(0xFFEEF3F6) else Color(0xFF0C0A09)
    val IconBg = if (light) Color(0xFFEEEAF4) else Color(0x26AD46FF) // purple-500/15
    val IconBorder = if (light) Color(0xFFC9BADB) else Color(0x4DAD46FF) // purple-500/30
    val Icon = if (light) Color(0xFF695085) else Color(0xFFC27AFF)
    val Title = if (light) Color(0xFF26343E) else Color(0xFFF8FAFC)
    val Sub = if (light) Color(0xFF435060) else Color(0xFF94A3B8)
    val DotOn = Color(0xFFC27AFF)
    val DotOff = if (light) Color(0xFFE1E8ED) else Color(0xFF252A32)
    val DotOffBorder = if (light) Color(0xFFC8D5DE) else Color(0xFF39414D)
    val DotErr = if (light) Color(0xFFF7E8E9) else Color(0x66FF2056) // rose-500/40
    val DotErrBorder = if (light) Color(0xFFE2B4BA) else Color(0xFFFF2056)
    val Error = if (light) Color(0xFF9B1B33) else Color(0xFFFF637E)
    val Key = if (light) Color(0xFFE6EDF1) else Color(0xFF252A32)
    val KeyBorder = if (light) Color(0xFFC8D5DE) else Color(0xFF39414D)
    val KeyText = if (light) Color(0xFF26343E) else Color(0xFFF8FAFC)
    val BackKeyText = if (light) Color(0xFF3F4D5C) else Color(0xFFCBD5E1)
    val BioBg = if (light) Color(0xFFE3F1EB) else Color(0x2600BC7D) // emerald-500/15
    val BioBorder = if (light) Color(0xFF9BCFBA) else Color(0x4D00BC7D) // emerald-500/30
    val BioText = if (light) Color(0xFF167257) else Color(0xFF5EE9B5)
    /** حلقهٔ فوکوس پیش‌فرض Chromium: ۲px درون لبه و ۱px بیرون. */
    val FocusInner = if (light) Color(0xFF101010) else Color(0xFFEEEEEE)
    val FocusOuter = if (light) Color(0xFFFFFFFF) else Color(0xFF101010)

    companion object {
        private val DARK = LaunchLockPalette(light = false)
        private val LIGHT = LaunchLockPalette(light = true)
        fun forTheme(light: Boolean): LaunchLockPalette = if (light) LIGHT else DARK
    }
}
