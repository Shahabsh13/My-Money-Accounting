package com.maymoney.app.nativepreview

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import android.view.Window
import android.widget.FrameLayout
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.maymoney.app.ui.components.SystemBarStyle

/**
 * B160: همان رفتار ریشهٔ `MainActivity` WebView: padding = insetهای `systemBars | displayCutout | ime` و زمینهٔ #0C1F1D پشت نوارها.
 * insetها مصرف می‌شوند تا `WindowInsets.statusBars`های درون صفحه‌های Compose صفر شوند (دوبار حساب نشوند).
 *
 * D1 (نمونهٔ طراحی ۲، UI-M2؛ تأیید مالک ۲۰۲۶-۱۲-۳۰ ۲۲:۴۰): نوارهای سیستم هم‌رنگ برنامه، بی نوار سیاه. padding ریشه (B160/B182) همان
 * است؛ فقط رنگ‌های ناحیهٔ padding عوض می‌شوند: نوار پایین (ناوبری) = زمینهٔ ریشه ([applyStyle] ⇒ رنگ نوار زبانه‌ها یا صفحه) و نوار
 * بالا (وضعیت) = نوار رنگی [TopBand] به بلندی inset بالا (رنگ سربرگ)، با آیکون تیره روی رنگ روشن و آیکون روشن روی رنگ تیره.
 */
object SystemBarInsets {
    const val BACKGROUND: Int = 0xFF0C1F1D.toInt()

    val TYPES: Int = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()

    fun of(insets: WindowInsetsCompat): Insets = insets.getInsets(TYPES)

    fun install(root: View) {
        root.setBackgroundColor(BACKGROUND)
        val band = TopBand(BACKGROUND)
        (root as? FrameLayout)?.foreground = band
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val i = of(insets)
            v.setPadding(i.left, i.top, i.right, i.bottom)
            band.height = i.top
            WindowInsetsCompat.CONSUMED
        }
    }

    /**
     * D1: پنجره لبه‌به‌لبه روی همهٔ نسخه‌های اندروید (روی ۱۵ با targetSdk 35 خودش اجباری است) و نوارهای سیستم شفاف، تا رنگ‌های
     * [applyStyle] پشت آن‌ها دیده شوند؛ بی پردهٔ کنتراست خاکستری روی ناوبری سه‌دکمه‌ای.
     */
    @Suppress("DEPRECATION")
    fun edgeToEdge(window: Window) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
    }

    /** D1: رنگ نوار وضعیت (بالا) و ناوبری (پایین) و رنگ آیکون‌های سیستم. */
    fun applyStyle(root: View, window: Window?, style: SystemBarStyle) {
        root.setBackgroundColor(style.bottomArgb)
        ((root as? FrameLayout)?.foreground as? TopBand)?.color = style.topArgb
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = style.darkStatusIcons
            controller.isAppearanceLightNavigationBars = style.darkNavigationIcons
        }
    }

    /** نوار رنگی بالای ریشه به بلندی inset نوار وضعیت؛ روی فرزندان نمی‌افتد چون آن‌ها زیر padding بالا چیده می‌شوند. */
    class TopBand(initial: Int) : Drawable() {
        private val paint = Paint().apply { color = initial }
        var color: Int
            get() = paint.color
            set(value) {
                if (paint.color != value) {
                    paint.color = value
                    invalidateSelf()
                }
            }
        var height: Int = 0
            set(value) {
                if (field != value) {
                    field = value
                    invalidateSelf()
                }
            }

        override fun draw(canvas: Canvas) {
            if (height > 0) canvas.drawRect(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), (bounds.top + height).toFloat(), paint)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
