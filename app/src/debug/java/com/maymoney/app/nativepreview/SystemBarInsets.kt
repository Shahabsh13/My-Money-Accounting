package com.maymoney.app.nativepreview

import android.view.View
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * B160: همان رفتار ریشهٔ `MainActivity` WebView: padding = insetهای `systemBars | displayCutout | ime` و زمینهٔ #0C1F1D پشت نوارها.
 * insetها مصرف می‌شوند تا `WindowInsets.statusBars`های درون صفحه‌های Compose صفر شوند (دوبار حساب نشوند).
 */
object SystemBarInsets {
    const val BACKGROUND: Int = 0xFF0C1F1D.toInt()

    val TYPES: Int = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()

    fun of(insets: WindowInsetsCompat): Insets = insets.getInsets(TYPES)

    fun install(root: View) {
        root.setBackgroundColor(BACKGROUND)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val i = of(insets)
            v.setPadding(i.left, i.top, i.right, i.bottom)
            WindowInsetsCompat.CONSUMED
        }
    }
}
