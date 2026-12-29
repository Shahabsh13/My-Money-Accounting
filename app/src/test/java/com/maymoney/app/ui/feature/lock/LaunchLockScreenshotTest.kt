package com.maymoney.app.ui.feature.lock

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر قفل شروع (067 WebView) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با ViewModel واقعی و همان لمس‌های مرجع
 * `tools/reference-capture/screens/launch-lock.cjs` (مرجع‌ها `docs/references/lock/`): بی اثر انگشت، دو رقم، خطا، با اثر انگشت و
 * اثر انگشت ناموفق — تیره و روشن ⇒ `lock-*-{dark,light}.png` و `.bounds.txt` در `app/build/home-screenshots`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class LaunchLockScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun capture(name: String): Bitmap {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Float, yDp: Float, expected: Long) {
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= 3 })
    }

    private fun show(seed: Map<String, String>, theme: String): LaunchLockTestStore {
        val f = LaunchLockTestStore(seed, theme = theme)
        f.vm.launchOnce()
        compose.setContent {
            val state by f.vm.state.collectAsState()
            LaunchLockScreen(state = state, onKey = f.vm::press, onBiometric = f.vm::requestBiometric)
        }
        compose.waitForIdle()
        return f
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun pinStates(theme: String) {
        show(LaunchLockTestStore.LOCKED, theme)
        compose.onNodeWithText("قفل امنیتی برنامه").assertExists()
        val pin = capture("lock-pin-$theme")
        assertPixel(pin, 200f, 400f, if (theme == "light") 0xFFEEF3F6 else 0xFF0C0A09)
        tap("۱")
        tap("۲")
        capture("lock-typing-$theme")
    }

    @Test fun pinDark() = pinStates("dark")

    @Test fun pinLight() = pinStates("light")

    private fun errorState(theme: String) {
        val f = show(LaunchLockTestStore.LOCKED, theme)
        repeat(4) { tap("۹") }
        compose.onNodeWithText("تأیید نشد؛ دوباره تلاش کنید یا رمز ۴ رقمی را وارد کنید").assertExists()
        capture("lock-error-$theme")
        listOf("۱", "۲", "۳", "۴").forEach(::tap)
        assertEquals(false, f.vm.state.value.visible)
    }

    @Test fun errorDark() = errorState("dark")

    @Test fun errorLight() = errorState("light")

    private fun biometricStates(theme: String) {
        val f = show(LaunchLockTestStore.BIOMETRIC, theme)
        capture("lock-biometric-$theme")
        tap("بازگشایی با اثر انگشت")
        assertEquals(1L, f.vm.state.value.biometricRequest)
        // بی پنجرهٔ سیستم در آزمون: همان نتیجهٔ ناموفق مرجع (`__hesabnoOnBiometricAuthResult(false)`).
        f.vm.biometricResult(false)
        compose.waitForIdle()
        capture("lock-biometric-error-$theme")
    }

    @Test fun biometricDark() = biometricStates("dark")

    @Test fun biometricLight() = biometricStates("light")
}
