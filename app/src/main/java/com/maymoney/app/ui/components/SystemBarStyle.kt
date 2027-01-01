package com.maymoney.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/**
 * D1 (نمونهٔ طراحی ۲، UI-M2؛ تأیید مالک ۲۰۲۶-۱۲-۳۰ ۲۲:۴۰): رنگ نوار وضعیت ([top]، پشت سربرگ) و نوار ناوبری ([bottom]، ادامهٔ نوار
 * زبانه‌ها یا زمینهٔ صفحه) و رنگ آیکون‌های سیستم: روی رنگ روشن آیکون تیره، روی رنگ تیره آیکون روشن (تم تیره ⇒ نوار تیره، آیکون روشن).
 * فقط ظاهر است؛ هیچ کلید ذخیره‌سازی‌ای خوانده یا نوشته نمی‌شود.
 */
data class SystemBarStyle(val top: Color, val bottom: Color) {
    val topArgb: Int get() = top.toArgb()
    val bottomArgb: Int get() = bottom.toArgb()

    /** آیکون‌های تیرهٔ نوار وضعیت روی رنگ روشن. */
    val darkStatusIcons: Boolean get() = isLight(top)

    /** دکمه‌های تیرهٔ ناوبری روی رنگ روشن. */
    val darkNavigationIcons: Boolean get() = isLight(bottom)

    companion object {
        /** مرز روشنی (WCAG) که بالای آن آیکون تیره خواناتر است. */
        private const val LIGHT_LUMINANCE = 0.5f

        fun isLight(color: Color): Boolean = color.luminance() > LIGHT_LUMINANCE

        /**
         * B230 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱): رنگ نوارها در محو شدن پردهٔ آغاز — آمیختهٔ رنگ صفحهٔ زیر پرده ([page]) و رنگ پرده
         * ([splash]) به نسبت کدری پرده ([splashAlpha]، ۱ = فقط پرده، ۰ = فقط صفحه)؛ همان قاب پرده، پس نوار سبز روی خانهٔ روشن نمی‌ماند.
         */
        fun blend(page: SystemBarStyle, splash: SystemBarStyle, splashAlpha: Float): SystemBarStyle {
            val a = splashAlpha.coerceIn(0f, 1f)
            if (a <= 0f) return page
            if (a >= 1f) return splash
            return SystemBarStyle(
                androidx.compose.ui.graphics.lerp(page.top, splash.top, a),
                androidx.compose.ui.graphics.lerp(page.bottom, splash.bottom, a),
            )
        }

        /** پیش‌فرض پیش از دانستن تم (همان #0C1F1D ریشهٔ B160). */
        val Default = SystemBarStyle(Color(0xFF0C1F1D), Color(0xFF0C1F1D))
    }
}
