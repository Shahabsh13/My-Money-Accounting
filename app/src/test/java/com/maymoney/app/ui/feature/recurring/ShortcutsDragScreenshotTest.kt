package com.maymoney.app.ui.feature.recurring

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import com.maymoney.app.ui.components.SemanticsBoundsDump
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
 * B237 (۲۰۲۷-۰۱-۰۲): «مدیریت میانبرها» بی پیکان‌های ↑↓ و بی کلید فعال/غیرفعال؛ جابه‌جایی با لمس طولانی و کشیدن دستگیرهٔ ⠿ با سبک
 * کشیدن «تنظیمات صفحه اول». تصویرها (تیره/روشن): فهرست، و حالت کشیدن (ردیف ۱ در حال کشیدن روی ردیف ۳) در `build/home-screenshots`
 * (artifact `native-screenshots`)؛ کشیدن واقعی با لمس طولانی ترتیب را در مخزن عوض می‌کند.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ShortcutsDragScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
    }

    private fun show(theme: String?, drag: Pair<Int, Int?>? = null): RecurringActionsTestStore.Companion.Fixture {
        val f = RecurringActionsTestStore.viewModel(theme)
        f.vm.selectTab(RecurringTab.SHORTCUTS)
        compose.setContent {
            val state by f.vm.state.collectAsState()
            RecurringScreen(
                state = state,
                onBack = {},
                onAction = { action, position ->
                    when (action) {
                        RecurringAction.EDIT_SHORTCUT -> f.vm.openEditShortcut(position)
                        RecurringAction.DELETE_SHORTCUT -> f.vm.askDeleteShortcut(position)
                        else -> Unit
                    }
                },
                dialogs = RecurringDialogActions.of(f.vm),
                onMoveShortcut = f.vm::moveShortcutTo,
                initialShortcutDrag = drag,
            )
        }
        compose.waitForIdle()
        return f
    }

    private fun suffix(theme: String?) = if (theme == "light") "light" else "dark"

    private fun listCase(theme: String?) {
        show(theme)
        compose.onNodeWithText("مدیریت میانبرها").assertExists()
        // B237: پیکان‌ها و کلید نیستند؛ فقط دستگیره، ویرایش و حذف.
        compose.onNodeWithTag(SHORTCUT_HANDLE_TAG + 0, useUnmergedTree = true).assertExists()
        capture("shortcuts-v203-${suffix(theme)}.png")
    }

    private fun dragCase(theme: String?) {
        show(theme, drag = 0 to 2)
        capture("shortcuts-v203-dragging-${suffix(theme)}.png")
    }

    @Test fun listDark() = listCase(null)

    @Test fun listLight() = listCase("light")

    @Test fun draggingDark() = dragCase(null)

    @Test fun draggingLight() = dragCase("light")

    @Test
    fun longPressDragOnTheHandleMovesTheShortcut() {
        val f = show(null)
        val before = f.store.shortcutList.map { it.name }
        val handle = compose.onNodeWithTag(SHORTCUT_HANDLE_TAG + 0, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val target = compose.onNodeWithTag(SHORTCUT_ROW_TAG + 2, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val start = Offset((handle.left + handle.right).px() / 2, (handle.top + handle.bottom).px() / 2)
        val end = Offset(start.x, (target.top + target.bottom).px() / 2)
        compose.onRoot().performTouchInput {
            down(start)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            for (i in 1..8) moveTo(Offset(start.x, start.y + (end.y - start.y) * i / 8f))
            up()
        }
        compose.waitForIdle()
        val after = f.store.shortcutList.map { it.name }
        assertEquals(listOf(before[1], before[2], before[0]) + before.drop(3), after)
    }

    private fun Dp.px(): Float = value * compose.activity.resources.displayMetrics.density
}
