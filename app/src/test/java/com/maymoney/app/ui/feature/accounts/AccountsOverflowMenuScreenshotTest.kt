package com.maymoney.app.ui.feature.accounts

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B234 (مالک ۲۰۲۷-۰۱-۰۱ ساعت ۲۱:۴۱): منوی ⋮ «سرفصل حساب‌ها» روی لایهٔ صفحه، بالای همهٔ کارت‌ها — زیر دکمه برای ردیف بالا و برای ردیف آخر زیر دکمه اگر جا هست، وگرنه رو به بالا
 * (جای دقیق در آزمون JVM `OverflowMenuPlacement`)؛ لمس «حذف» به خود منو می‌رسد (پیش‌تر کارت بعدی روی منو بود). تیره و روشن؛ تصویرها در
 * `build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class AccountsOverflowMenuScreenshotTest {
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

    private fun show(theme: String?): AccountsViewModel {
        val vm = AccountActionsTestStore(theme = theme).viewModel()
        compose.setContent {
            val state by vm.state.collectAsState()
            AccountsScreen(
                state = state, onBack = {}, onTab = vm::selectTab, onSearch = vm::search, onToggle = vm::toggle, onMenu = vm::toggleMenu,
                onCloseMenu = vm::closeMenu,
                actions = AccountActions(onDelete = vm::delete, onDialogConfirm = vm::dialogConfirm, onDialogDismiss = vm::dialogDismiss),
            )
        }
        compose.waitForIdle()
        return vm
    }

    private fun suffix(theme: String?) = if (theme == "light") "light" else "dark"

    private fun menuCase(theme: String?, last: Boolean) {
        val vm = show(theme)
        vm.selectTab("expense")
        compose.waitForIdle()
        val parents = vm.state.value.parents
        assertTrue(parents.size > 6)
        val target = if (last) parents.last().item else parents.first().item
        if (last) compose.onNode(hasScrollToKeyAction()).performScrollToKey("add")
        compose.waitForIdle()
        vm.toggleMenu(target.key)
        compose.waitForIdle()
        val button = compose.onNodeWithTag(ACCOUNT_MENU_BUTTON_TAG + target.key, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val edit = compose.onNodeWithText("ویرایش").getUnclippedBoundsInRoot()
        val delete = compose.onNodeWithText("حذف").getUnclippedBoundsInRoot()
        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        val above = delete.bottom <= button.top
        if (last) {
            // ردیف آخر: زیر دکمه فقط اگر تا پایین صفحه (منهای حاشیهٔ ۸dp) جا هست؛ وگرنه رو به بالا (قاعدهٔ OverflowMenuPlacement، آزمون JVM
            // RouteNavigatorTest). در هر حال منو دکمه را نمی‌پوشاند.
            val menuHeight = delete.bottom - edit.top
            val roomBelow = screen.bottom - 8.dp - (button.bottom + 4.dp)
            if (menuHeight > roomBelow) assertTrue("no room below ⇒ menu above the button", above)
            assertTrue("menu does not cover the button", above || edit.top >= button.bottom)
        } else {
            assertTrue("menu below the button", edit.top >= button.bottom)
        }
        assertTrue("menu fully on screen", delete.bottom <= screen.bottom && edit.top >= screen.top)
        capture("accounts-menu-${if (last) "last" else "first"}-${suffix(theme)}.png")
        // لمس «حذف» به منو می‌رسد (نه به کارت زیرین) ⇒ پنجرهٔ حذف.
        val x = (delete.left + delete.right) / 2
        val y = (delete.top + delete.bottom) / 2
        compose.onRoot().performTouchInput { click(androidx.compose.ui.geometry.Offset(x.toPx(), y.toPx())) }
        compose.waitForIdle()
        assertEquals(null, vm.state.value.menuKey)
        assertNotNull(vm.state.value.dialog)
    }

    private fun Dp.toPx(): Float = value * compose.activity.resources.displayMetrics.density

    @Test fun firstRowMenuDark() = menuCase(null, last = false)

    @Test fun firstRowMenuLight() = menuCase("light", last = false)

    @Test fun lastRowMenuNearTheBottomDark() = menuCase(null, last = true)

    @Test fun lastRowMenuNearTheBottomLight() = menuCase("light", last = true)

    @Test
    fun tappingOutsideClosesTheMenu() {
        val vm = show(null)
        vm.selectTab("expense")
        compose.waitForIdle()
        vm.toggleMenu(vm.state.value.parents.first().item.key)
        compose.waitForIdle()
        compose.onRoot().performTouchInput { click(androidx.compose.ui.geometry.Offset(width / 2f, height - 20f)) }
        compose.waitForIdle()
        assertEquals(null, vm.state.value.menuKey)
    }
}
