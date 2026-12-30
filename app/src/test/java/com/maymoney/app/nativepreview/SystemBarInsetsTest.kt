package com.maymoney.app.nativepreview

import android.view.View
import android.widget.FrameLayout
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * B160: ریشهٔ محتوای میزبان Native مثل ریشهٔ `MainActivity` WebView padding نوار وضعیت/ناوبری/بریدگی/صفحه‌کلید را می‌گیرد و
 * insetها را مصرف می‌کند، پس هیچ فرزندی (ComposeView صفحه‌ها) دوباره inset نمی‌گیرد.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SystemBarInsetsTest {
    private fun insets(top: Int, bottom: Int, ime: Int = 0, cutoutLeft: Int = 0): WindowInsetsCompat = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, top, 0, 0))
        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bottom))
        .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(cutoutLeft, 0, 0, 0))
        .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, ime))
        .build()

    @Test
    fun rootTakesSystemBarsCutoutAndImeAndChildrenGetNothing() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context)
        val child = View(context)
        root.addView(child)
        val seen = mutableListOf<WindowInsetsCompat>()
        ViewCompat.setOnApplyWindowInsetsListener(child) { _, i -> seen += i; i }
        SystemBarInsets.install(root)
        ViewCompat.dispatchApplyWindowInsets(root, insets(top = 96, bottom = 63, cutoutLeft = 4))
        assertEquals(listOf(4, 96, 0, 63), listOf(root.paddingLeft, root.paddingTop, root.paddingRight, root.paddingBottom))
        assertTrue(seen.all { it.getInsets(SystemBarInsets.TYPES) == Insets.NONE })
        // صفحه‌کلید باز (adjustResize WebView): پایین = بزرگ‌ترِ ناوبری و صفحه‌کلید.
        ViewCompat.dispatchApplyWindowInsets(root, insets(top = 96, bottom = 63, ime = 800))
        assertEquals(800, root.paddingBottom)
        assertEquals(SystemBarInsets.BACKGROUND, (root.background as android.graphics.drawable.ColorDrawable).color)
    }
}
