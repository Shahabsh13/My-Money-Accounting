package com.maymoney.app.ui.feature.permissions

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import com.maymoney.app.settings.PermissionsWriteTestStore
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.transactions.TransactionToast
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * «مدیریت دسترسی‌ها» پس از کنش‌های نوشتنی (فاز C، C-8c) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با ViewModel/use case/مخزن واقعی روی
 * `stored_values` درون‌حافظه ([PermissionsWriteTestStore]، گوشی «فقط حافظه» = مرجع بی‌پل)؛ پیام کوتاه سراسری همان
 * [TransactionToast] میزبان پیش‌نمایش (۸۸dp بالای لبهٔ پایین). مرجع‌ها: `docs/references/phaseC/permissions-{off-toast,after-reset}-*`
 * (`tools/reference-capture/screens/permissions-actions.cjs`)؛ تصویرها در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class PermissionsActionsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val granted = mapOf(
        "hesabno:permissions" to """{"storage":true,"sms":false,"notifications":false,"camera":false,"biometrics":true,"clipboard":true,"clipboardGranted":true,"network":true}""",
        "hesabno:biometric" to "true",
    )

    private fun save(name: String) {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }

    private fun show(st: PermissionsWriteTestStore) {
        compose.setContent {
            val state by st.vm.state.collectAsState()
            Box(Modifier.fillMaxSize()) {
                PermissionsScreen(
                    state = state,
                    onBack = {},
                    onToggleDetails = st.vm::toggleDetails,
                    onToggle = st.vm::toggle,
                    onAction = st.vm::onAction,
                )
                // نوار پیام در مرجع (۳۰۰ms پس از لمس، با زمان گرفتن عکس) حدود ۰٫۴۲ مانده است.
                state.toast?.let { TransactionToast(it, {}, {}, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp), progress = 0.42f) }
            }
        }
        compose.waitForIdle()
    }

    private fun theme(name: String) = if (name == "light") "light" else null

    private fun offToast(name: String) {
        val st = PermissionsWriteTestStore(emptyMap(), theme = theme(name))
        show(st)
        compose.onNodeWithText("(۲ از ۷ فعال)").assertExists()
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))[0]
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("(۱ از ۷ فعال)").assertExists()
        compose.onNodeWithText("دسترسی «حافظه و ذخیره‌سازی فایل‌ها» غیرفعال شد.").assertExists()
        assertEquals(mapOf("hesabno:permissions" to """{"storage":false}"""), st.values.toMap())
        save("permissions-off-toast-$name")
    }

    @Test fun offToastDark() = offToast("dark")

    @Test fun offToastLight() = offToast("light")

    private fun afterReset(name: String) {
        val st = PermissionsWriteTestStore(granted, theme = theme(name))
        show(st)
        compose.onNodeWithText("(۴ از ۷ فعال)").assertExists()
        compose.onNodeWithText("بازنشانی پیش‌فرض").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("مجوزهای دسترسی به حالت پیش‌فرض بازنشانی شدند.").assertExists()
        // مرجع پس از رفتن پیام (۳٫۶ ثانیه).
        st.vm.consumeToast()
        compose.waitForIdle()
        compose.onNodeWithText("(۲ از ۷ فعال)").assertExists()
        assertEquals(2, compose.onAllNodesWithText("✓ مجاز").fetchSemanticsNodes().size)
        assertEquals("false", st.values["hesabno:biometric"])
        save("permissions-after-reset-$name")
    }

    @Test fun afterResetDark() = afterReset("dark")

    @Test fun afterResetLight() = afterReset("light")
}
