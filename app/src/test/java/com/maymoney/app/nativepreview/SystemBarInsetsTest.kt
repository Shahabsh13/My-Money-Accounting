package com.maymoney.app.nativepreview

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.graphics.Color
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
import org.robolectric.annotation.GraphicsMode
import com.maymoney.app.ui.components.SystemBarStyle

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
        assertEquals(SystemBarInsets.BACKGROUND, (root.background as SystemBarInsets.Bars).bottomColor)
        assertEquals(SystemBarInsets.BACKGROUND, (root.background as SystemBarInsets.Bars).topColor)
    }

    /**
     * N13/B190: ریشهٔ واقعی (`android.R.id.content` از `screen_simple` سیستم، با `foregroundInsidePadding=false`) پس از D1: ناحیهٔ
     * نوار وضعیت (y < inset بالا) رنگ سربرگ است و درست زیر آن محتوای صفحه، بی نوار خالی دوم به بلندی inset بالا. پیش از اصلاح نوار
     * رنگی foreground بود و از y = inset بالا روی محتوا کشیده می‌شد (inset بالا دوبار).
     */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun topBarColourFillsStatusBarOnlyAndContentStartsRightBelowIt() {
        val context = RuntimeEnvironment.getApplication()
        val layout = context.resources.getIdentifier("screen_simple", "layout", "android")
        assertTrue("system screen_simple layout", layout != 0)
        val decorChild = LayoutInflater.from(context).inflate(layout, null)
        val root = decorChild.findViewById<FrameLayout>(android.R.id.content)
        val content = View(context).apply { setBackgroundColor(CONTENT) }
        root.addView(content, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        SystemBarInsets.install(root)
        SystemBarInsets.applyStyle(root, null, SystemBarStyle(Color(HEADER), Color(NAV)))
        ViewCompat.dispatchApplyWindowInsets(root, insets(top = TOP, bottom = BOTTOM))
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, W, H)
        assertEquals(TOP, content.top)
        val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        val x = W / 2
        // نوار وضعیت: سراسر رنگ سربرگ.
        for (y in listOf(0, TOP / 2, TOP - 1)) assertEquals("status bar at y=$y", HEADER, bitmap.getPixel(x, y))
        // درست زیر نوار وضعیت و به بلندی یک inset دیگر: خود محتوا، نه نوار دوم.
        for (y in listOf(TOP, TOP + TOP / 2, 2 * TOP - 1, 2 * TOP + 4)) assertEquals("content at y=$y", CONTENT, bitmap.getPixel(x, y))
        // نوار ناوبری پایین: رنگ نوار زبانه‌ها (بی تغییر).
        assertEquals("navigation bar", NAV, bitmap.getPixel(x, H - BOTTOM / 2))
        assertEquals("content above navigation bar", CONTENT, bitmap.getPixel(x, H - BOTTOM - 1))
    }

    private companion object {
        const val W = 400
        const val H = 800
        const val TOP = 96
        const val BOTTOM = 63
        const val HEADER = 0xFFFF0000.toInt()
        const val NAV = 0xFF0000FF.toInt()
        const val CONTENT = 0xFF00FF00.toInt()
    }
}
