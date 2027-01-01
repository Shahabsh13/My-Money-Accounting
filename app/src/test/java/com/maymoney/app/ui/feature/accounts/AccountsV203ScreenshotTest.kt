package com.maymoney.app.ui.feature.accounts

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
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
 * نسخهٔ ۲.۰.۳ (۲۰۲۷-۰۱-۰۲) «سرفصل حساب‌ها»، تیره و روشن: **B235** جست‌وجو سرگروه زیرمجموعهٔ منطبق را خودکار باز و ردیف منطبق را
 * برجسته می‌کند (نوار سنجاق‌شده‌ها هنگام جست‌وجو پنهان)؛ **N33** نوار تک‌ردیفی تراشه‌های باریک ۳۶dp بی «×» با «N / ۱۵» و پنجرهٔ کوچک
 * «برداشتن سنجاق» با لمس طولانی. تصویرها در `build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class AccountsV203ScreenshotTest {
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

    private fun show(theme: String?, store: AccountActionsTestStore = AccountActionsTestStore(theme = theme)): AccountsViewModel {
        val vm = store.viewModel()
        compose.setContent {
            val state by vm.state.collectAsState()
            AccountsScreen(
                state = state, onBack = {}, onTab = vm::selectTab, onSearch = vm::search, onToggle = vm::toggle, onMenu = vm::toggleMenu,
                onCloseMenu = vm::closeMenu,
                actions = AccountActions(onPin = vm::pin),
            )
        }
        compose.waitForIdle()
        return vm
    }

    private fun suffix(theme: String?) = if (theme == "light") "light" else "dark"

    private fun searchCase(theme: String?) {
        val vm = show(theme)
        compose.onNodeWithText("سنجاق‌شده‌ها (دسترسی سریع)").assertExists()
        vm.search("شیرینی")
        compose.waitForIdle()
        // B235: بی باز کردن دستی، زیرمجموعهٔ منطبق دیده و برجسته است؛ نوار سنجاق‌شده‌ها پنهان.
        compose.onNodeWithText("نان و شیرینی").assertExists()
        assertTrue(vm.state.value.parents.single().children.single().matched)
        compose.onNodeWithText("سنجاق‌شده‌ها (دسترسی سریع)").assertDoesNotExist()
        capture("accounts-search-autoexpand-${suffix(theme)}.png")
        vm.search("")
        compose.waitForIdle()
        compose.onNodeWithText("نان و شیرینی").assertDoesNotExist()
        compose.onNodeWithText("سنجاق‌شده‌ها (دسترسی سریع)").assertExists()
    }

    private fun pinnedCase(theme: String?) {
        val store = AccountActionsTestStore(theme = theme)
        // چند سنجاق بیشتر تا نوار اسکرولی و محوشدن لبه دیده شود.
        val vm0 = store.viewModel()
        for (name in listOf("میوه و سبزیجات", "گوشت و پروتئین", "نان و شیرینی", "کافه و نوشیدنی")) {
            vm0.toggle(vm0.state.value.parents.first { it.item.name == "اغذیه" }.item.key)
            val key = vm0.state.value.parents.first { it.item.name == "اغذیه" }.children.firstOrNull { it.name == name }?.key
            if (key != null) vm0.pin(key)
            vm0.toggle(vm0.state.value.parents.first { it.item.name == "اغذیه" }.item.key)
        }
        val vm = show(theme, store)
        val pinned = vm.state.value.pinned
        assertTrue("pinned ${pinned.size}", pinned.size >= 4)
        compose.onNodeWithText(vm.state.value.pinnedCountText).assertExists()
        val chip = compose.onNodeWithTag(PINNED_CHIP_TAG + pinned.first().key, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals("N33: تراشهٔ باریک ۳۶dp", 36f, (chip.bottom - chip.top).value, 0.6f)
        // N33: «×» درون تراشه نیست؛ نام کوتاه با «…».
        compose.onNodeWithText("خرید روزانه…").assertExists()
        capture("accounts-pinned-strip-${suffix(theme)}.png")
        // لمس طولانی ⇒ «برداشتن سنجاق».
        compose.onNodeWithTag(PINNED_CHIP_TAG + pinned.first().key, useUnmergedTree = true).performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("برداشتن سنجاق").assertExists()
        capture("accounts-pinned-unpin-${suffix(theme)}.png")
        compose.onNodeWithText("برداشتن سنجاق").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(pinned.size - 1, vm.state.value.pinned.size)
        compose.onNodeWithText("برداشتن سنجاق").assertDoesNotExist()
    }

    @Test fun searchAutoExpandDark() = searchCase(null)

    @Test fun searchAutoExpandLight() = searchCase("light")

    @Test fun pinnedStripDark() = pinnedCase(null)

    @Test fun pinnedStripLight() = pinnedCase("light")
}
