package com.maymoney.app.nativepreview

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.Region
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import com.maymoney.app.ui.motion.ThemeRevealOrigin
import kotlin.math.hypot
import kotlin.math.max

/**
 * N24 — تغییر تم به سبک تلگرام (تأیید مالک ۲۰۲۶-۱۲-۳۱): پیش از تغییر، تصویر کل پنجره (نوارهای سیستم هم) روی یک View بالای همه‌چیز می‌نشیند؛
 * تم عوض می‌شود و پس از کشیده شدن تم تازه، دایره‌ای از مرکز دکمهٔ تم ([ThemeRevealOrigin]) در ۴۰۰ میلی‌ثانیه باز می‌شود و تم تازه را زیر
 * تصویر کهنه آشکار می‌کند (هر دو جهت). چون تصویر کهنه تا شروع دایره کامل روی صفحه است، هیچ چشمکی دیده نمی‌شود؛ اگر تم تازه تا [FALLBACK_MS]
 * نرسید، دایره به‌هرحال باز می‌شود.
 */
class ThemeReveal(private val activity: Activity) {
    private var overlay: RevealView? = null
    private var waiting = false

    /** [switch] تم را عوض می‌کند؛ حرکت با [onThemeApplied] (یا جایگزین زمانی) شروع می‌شود. */
    fun start(switch: () -> Unit) {
        if (overlay != null) return
        val root = activity.window?.decorView as? ViewGroup
        val bitmap = root?.takeIf { it.width > 0 && it.height > 0 }?.let { v ->
            runCatching { Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) } }.getOrNull()
        }
        if (root == null || bitmap == null) {
            switch()
            return
        }
        val center = ThemeRevealOrigin.center
        val view = RevealView(activity, bitmap, center?.x ?: (root.width - 48f), center?.y ?: 64f)
        root.addView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        overlay = view
        waiting = true
        view.post { switch() }
        view.postDelayed({ onThemeApplied() }, FALLBACK_MS)
    }

    /** تم تازه به ترکیب رسید: یک قاب بعد (تا کشیده شود) دایره باز می‌شود. */
    fun onThemeApplied() {
        val view = overlay ?: return
        if (!waiting) return
        waiting = false
        view.postOnAnimation { view.reveal { finish() } }
    }

    private fun finish() {
        val view = overlay ?: return
        overlay = null
        (view.parent as? ViewGroup)?.removeView(view)
        view.release()
    }

    @SuppressLint("ViewConstructor")
    private class RevealView(context: Context, private var bitmap: Bitmap?, private val cx: Float, private val cy: Float) : View(context) {
        private var radius = 0f
        private val path = Path()

        init {
            isClickable = true // لمس‌ها در مدت حرکت به صفحهٔ زیر نمی‌رسند.
        }

        fun reveal(done: () -> Unit) {
            val far = max(max(hypot(cx, cy), hypot(width - cx, cy)), max(hypot(cx, height - cy), hypot(width - cx, height - cy)))
            ValueAnimator.ofFloat(0f, far).apply {
                duration = ThemeRevealOrigin.DURATION_MS
                interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
                addUpdateListener { radius = it.animatedValue as Float; invalidate() }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) = done()
                })
                start()
            }
        }

        fun release() {
            bitmap?.recycle()
            bitmap = null
        }

        override fun onDraw(canvas: Canvas) {
            val b = bitmap ?: return
            canvas.save()
            if (radius > 0f) {
                path.reset()
                path.addCircle(cx, cy, radius, Path.Direction.CW)
                if (Build.VERSION.SDK_INT >= 26) canvas.clipOutPath(path) else @Suppress("DEPRECATION") canvas.clipPath(path, Region.Op.DIFFERENCE)
            }
            canvas.drawBitmap(b, 0f, 0f, null)
            canvas.restore()
        }
    }

    private companion object {
        const val FALLBACK_MS = 900L
    }
}
