package com.maymoney.app.ui.motion

import androidx.compose.ui.geometry.Offset

/**
 * N24 (حرکت تغییر تم، تأیید مالک ۲۰۲۶-۱۲-۳۱): مرکز دکمهٔ تم سربرگ خانه در مختصات پنجره (px)، تا میزبان دایرهٔ آشکارسازی تم تازه را از همان‌جا
 * باز کند. null ⇒ گوشهٔ بالای صفحه.
 */
object ThemeRevealOrigin {
    @Volatile var center: Offset? = null

    /** مدت حرکت (میلی‌ثانیه)؛ هر دو جهت یکسان. */
    const val DURATION_MS = 400L
}
