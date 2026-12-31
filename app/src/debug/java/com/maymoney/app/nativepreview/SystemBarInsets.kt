package com.maymoney.app.nativepreview

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import android.view.Window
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
 * بالا (وضعیت) = نوار بالایی زمینهٔ ریشه ([Bars]) به بلندی inset بالا (رنگ سربرگ)، با آیکون تیره روی رنگ روشن و آیکون روشن روی رنگ تیره.
 */
object SystemBarInsets {
    const val BACKGROUND: Int = 0xFF0C1F1D.toInt()

    val TYPES: Int = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()

    fun of(insets: WindowInsetsCompat): Insets = insets.getInsets(TYPES)

    fun install(root: View) {
        // N13/B190: هر دو رنگ در زمینهٔ ریشه کشیده می‌شوند. پیش‌تر نوار بالا foreground ریشه بود؛ اما `android.R.id.content` در
        // `screen_simple` سیستم `foregroundInsidePadding=false` و `foregroundGravity=fill_horizontal|top` دارد، پس foreground از زیر
        // padding بالا (یعنی از y = inset بالا) شروع می‌شد: ناحیهٔ نوار وضعیت رنگ پایین می‌گرفت و نوار رنگی دوم، به همان بلندی، روی سربرگ
        // صفحه‌ها می‌افتاد (inset بالا دوبار دیده می‌شد). مرز زمینه همیشه کل نما (0,0,w,h) است، پس نوار دقیقاً روی ناحیهٔ padding بالاست.
        val bars = Bars(BACKGROUND, BACKGROUND)
        root.background = bars
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val i = of(insets)
            v.setPadding(i.left, i.top, i.right, i.bottom)
            bars.topHeight = i.top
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
        val bars = root.background as? Bars ?: Bars(style.topArgb, style.bottomArgb).also { root.background = it }
        bars.topColor = style.topArgb
        bars.bottomColor = style.bottomArgb
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = style.darkStatusIcons
            controller.isAppearanceLightNavigationBars = style.darkNavigationIcons
        }
    }

    /**
     * زمینهٔ ریشه (D1، N13/B190): کل نما به رنگ [bottomColor] (ناحیهٔ نوار ناوبری و زیر صفحه‌ها) و نوار بالایی به بلندی [topHeight]
     * (inset بالا، ناحیهٔ نوار وضعیت) به رنگ [topColor]. زمینه زیر فرزندان کشیده می‌شود و فرزندان (ComposeView) زیر padding بالا
     * چیده می‌شوند، پس نوار بالا هیچ‌وقت روی محتوا نمی‌افتد.
     */
    class Bars(top: Int, bottom: Int) : Drawable() {
        private val topPaint = Paint().apply { color = top }
        private val bottomPaint = Paint().apply { color = bottom }
        var topColor: Int
            get() = topPaint.color
            set(value) {
                if (topPaint.color != value) {
                    topPaint.color = value
                    invalidateSelf()
                }
            }
        var bottomColor: Int
            get() = bottomPaint.color
            set(value) {
                if (bottomPaint.color != value) {
                    bottomPaint.color = value
                    invalidateSelf()
                }
            }
        var topHeight: Int = 0
            set(value) {
                if (field != value) {
                    field = value
                    invalidateSelf()
                }
            }

        /** ناحیهٔ نوار بالا در مختصات نمای ریشه (از لبهٔ بالای نما، نه از زیر padding). */
        fun topBandRect(): android.graphics.Rect =
            android.graphics.Rect(bounds.left, bounds.top, bounds.right, bounds.top + topHeight.coerceAtMost(bounds.height()))

        override fun draw(canvas: Canvas) {
            canvas.drawRect(bounds, bottomPaint)
            if (topHeight > 0) canvas.drawRect(topBandRect(), topPaint)
        }

        override fun setAlpha(alpha: Int) {
            topPaint.alpha = alpha
            bottomPaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            topPaint.colorFilter = colorFilter
            bottomPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
