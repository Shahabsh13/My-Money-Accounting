package com.maymoney.app.ui.feature.recurring

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.usecase.recurring.RecurringWriteRules
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * لایه‌های نوشتن صفحهٔ دوره‌ای (فاز C، C-7) روی JVM (Robolectric، ۳۹۳×۸۷۳dp)، هم‌نام با مرجع‌های WebView
 * `docs/references/phaseC/recurring-*`/`shortcut-*` (`tools/reference-capture/screens/recurring-actions.cjs`، امروز ۱۴۰۵/۰۹/۲۰،
 * fixture `recurring/recurring-actions.json`): فرم تازه، «ثبت» خالی، الگوی «پس‌انداز منظم»، پایین فرم، فرم ویرایش، صفحه پس از «ثبت
 * نوبت جاری»، فرم میانبر تازه/خالی/ویرایش و «حذف میانبر؟». تصویرها در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class RecurringActionsScreenshotTest {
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

    private fun show(vm: RecurringViewModel) {
        compose.setContent {
            val state by vm.state.collectAsState()
            RecurringScreen(
                state = state,
                onBack = {},
                onTab = vm::selectTab,
                onFilter = vm::selectFilter,
                onAction = { action, position ->
                    when (action) {
                        RecurringAction.ADD_RULE -> vm.openNewRule()
                        RecurringAction.EDIT_RULE -> vm.openEditRule(position)
                        RecurringAction.TOGGLE_RULE -> vm.toggleRule(position)
                        RecurringAction.DELETE_RULE -> vm.deleteRule(position)
                        RecurringAction.REGISTER -> vm.registerRule(position)
                        RecurringAction.ADD_SHORTCUT -> vm.openNewShortcut()
                        RecurringAction.EDIT_SHORTCUT -> vm.openEditShortcut(position)
                        RecurringAction.TOGGLE_SHORTCUT -> vm.toggleShortcut(position)
                        RecurringAction.MOVE_UP -> vm.moveShortcut(position, -1)
                        RecurringAction.MOVE_DOWN -> vm.moveShortcut(position, 1)
                        RecurringAction.DELETE_SHORTCUT -> vm.askDeleteShortcut(position)
                    }
                },
                dialogs = RecurringDialogActions.of(vm),
            )
        }
        compose.waitForIdle()
    }

    private fun click(text: String) = compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)

    private fun suffix(theme: String?) = if (theme == "light") "light" else "dark"

    private fun formViews(theme: String?) {
        val f = RecurringActionsTestStore.viewModel(theme)
        show(f.vm)
        click("تعریف جدید")
        compose.onNodeWithText("تعریف تراکنش دوره‌ای جدید").assertExists()
        compose.onNodeWithText("(امروز) جمعه ۲۰ آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("کد 1101").assertDoesNotExist() // B197
        capture("recurring-form-new-${suffix(theme)}.png")
        click("ثبت و فعال‌سازی تراکنش دوره‌ای")
        capture("recurring-form-invalid-${suffix(theme)}.png")
        assertEquals(0, f.store.writes)
        click(RecurringWriteRules.TEMPLATES[5].name)
        compose.onNodeWithText("به حساب مقصد").assertExists()
        compose.onNodeWithText("فاصله تکرار (ضریب)").assertExists()
        capture("recurring-form-transfer-${suffix(theme)}.png")
        f.vm.closeForm()
        click("تعریف جدید")
        // مثل مرجع (`form.scrollTop = scrollHeight`): تا ته فرم.
        compose.onNode(hasScrollAction() and hasAnyDescendant(hasText("حداکثر دفعات اجرا")))
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
        compose.onNodeWithText("توضیحات و یادداشت (اختیاری)").assertExists()
        capture("recurring-form-bottom-${suffix(theme)}.png")
        f.vm.closeForm()
        f.vm.openEditRule(f.vm.state.value.cards[0].card.position)
        compose.onNodeWithText("ویرایش تراکنش دوره‌ای").assertExists()
        capture("recurring-form-edit-${suffix(theme)}.png")
        f.vm.closeForm()
        compose.waitForIdle()
        compose.onAllNodesWithText("ثبت نوبت جاری")[0].performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, f.store.documents.size)
        f.vm.consumeToast()
        capture("recurring-after-register-${suffix(theme)}.png")
    }

    private fun shortcutViews(theme: String?) {
        val f = RecurringActionsTestStore.viewModel(theme)
        f.vm.selectTab(RecurringTab.SHORTCUTS)
        show(f.vm)
        click("میانبر جدید")
        compose.onNodeWithText("قالب آماده برای ثبت سریع تراکنش").assertExists()
        capture("shortcut-form-new-${suffix(theme)}.png")
        click("ذخیره میانبر")
        compose.onNodeWithText("الزامی است").assertExists()
        // B229: فقط «پرداخت به/دریافت از» الزامی است؛ «از حساب/به حساب» اختیاری.
        compose.onAllNodesWithText("انتخاب الزامی است").assertCountEquals(1)
        capture("shortcut-form-invalid-${suffix(theme)}.png")
        click("انصراف")
        f.vm.openEditShortcut(1)
        compose.onNodeWithText("ویرایش میانبر").assertExists()
        compose.onNodeWithText("حقوق ماه").assertExists()
        capture("shortcut-form-edit-${suffix(theme)}.png")
        f.vm.closeShortcutForm()
        f.vm.askDeleteShortcut(0)
        compose.onNodeWithText("حذف میانبر؟").assertExists()
        capture("shortcut-delete-${suffix(theme)}.png")
        click("حذف")
        assertNull(f.vm.state.value.shortcutDelete)
        assertEquals(5, f.store.shortcutList.size)
    }

    @Test fun recurringFormDark() = formViews(null)

    @Test fun recurringFormLight() = formViews("light")

    @Test fun shortcutFormDark() = shortcutViews(null)

    @Test fun shortcutFormLight() = shortcutViews("light")
}

private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.assertCountEquals(n: Int) {
    assertEquals(n, fetchSemanticsNodes().size)
}
