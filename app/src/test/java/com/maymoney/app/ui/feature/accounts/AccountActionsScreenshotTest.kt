package com.maymoney.app.ui.feature.accounts

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر لایه‌های نوشتن «سرفصل حساب‌ها» (فاز C، C-3) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با همان نام‌های مرجع WebView
 * (`tools/reference-capture/screens/accounts-actions.cjs`): فرم تفضیلی تازه، حلقهٔ نام خالی، ویرایش سرگروه، حساب شخص، فرم بانکی
 * تازه/نامعتبر/پرشده، «انتخاب بانک»، پنجرهٔ «حذف «X»؟»، پرسش 004 و پیام قفل؛ تیره و روشن. تصویرها در `app/build/home-screenshots`
 * (artifact `native-screenshots`). داده: `accounts/accounts-page-reference.json` با [AccountActionsTestStore].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class AccountActionsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun capture(name: String): Bitmap {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Float, yDp: Float, expected: Long) {
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= 3 })
    }

    private fun suffix(theme: String?) = if (theme == "light") "light" else "dark"

    private fun show(theme: String?): AccountsViewModel {
        val vm = AccountActionsTestStore(theme = theme).viewModel()
        compose.setContent {
            val state by vm.state.collectAsState()
            AccountsScreen(
                state = state, onBack = {}, onTab = vm::selectTab, onSearch = vm::search, onToggle = vm::toggle, onMenu = vm::toggleMenu,
                onCloseMenu = vm::closeMenu,
                actions = AccountActions(onFormSubmit = vm::submit, onDialogConfirm = vm::dialogConfirm, onDialogDismiss = vm::dialogDismiss),
            )
        }
        compose.waitForIdle()
        return vm
    }

    private fun keyOf(vm: AccountsViewModel, name: String): Int {
        val s = vm.state.value
        return (s.pinned + s.flat + s.parents.flatMap { listOf(it.item) + it.children }).first { it.name == name }.key
    }

    private fun detailForm(theme: String?, invalid: Boolean) {
        val vm = show(theme)
        vm.toggle(keyOf(vm, "اغذیه"))
        vm.add(keyOf(vm, "اغذیه"))
        if (invalid) vm.submit()
        compose.waitForIdle()
        compose.onNodeWithText("تعریف تفضیلی جدید").assertExists()
        compose.onNodeWithText("کد: 50107").assertDoesNotExist() // B197: کد حساب هیچ‌جا دیده نمی‌شود
        compose.onNodeWithText("50107", substring = true).assertDoesNotExist()
        val bitmap = capture(if (invalid) "account-form-invalid-${suffix(theme)}.png" else "account-form-detail-${suffix(theme)}.png")
        assertPixel(bitmap, 5f, 300f, if (theme == "light") 0xFFEEF3F6 else 0xFF181B20)
    }

    @Test fun detailFormDark() = detailForm(null, false)

    @Test fun detailFormLight() = detailForm("light", false)

    @Test fun invalidFormDark() = detailForm(null, true)

    @Test fun invalidFormLight() = detailForm("light", true)

    private fun editForm(theme: String?) {
        val vm = show(theme)
        vm.edit(keyOf(vm, "تست بی‌فرزند"))
        compose.waitForIdle()
        compose.onNodeWithText("ویرایش حساب").assertExists()
        compose.onNodeWithText("نام سرفصل اصلی / گروه").assertExists()
        capture("account-form-edit-${suffix(theme)}.png")
    }

    @Test fun editFormDark() = editForm(null)

    @Test fun editFormLight() = editForm("light")

    private fun personForm(theme: String?) {
        val vm = show(theme)
        vm.selectTab("person")
        vm.add(null)
        compose.waitForIdle()
        compose.onNodeWithText("تعریف حساب جدید").assertExists()
        capture("account-form-person-${suffix(theme)}.png")
    }

    @Test fun personFormDark() = personForm(null)

    @Test fun personFormLight() = personForm("light")

    private fun bankForm(theme: String?, step: String) {
        val vm = show(theme)
        vm.selectTab("bank")
        vm.add(null)
        when (step) {
            "invalid" -> vm.submit()
            "picker" -> vm.openBankPicker()
            "filled" -> {
                vm.selectBank("بانک ملت")
                vm.setAccountNumber("0099123456")
                vm.setTitle("حقوق")
                vm.openKeypad()
                "2500000".forEach { vm.keypadDigits(it.toString()) }
                vm.keypadConfirm()
            }
        }
        compose.waitForIdle()
        if (step == "picker") compose.onNodeWithText("انتخاب بانک").assertExists() else compose.onNodeWithText("تعریف حساب بانکی جدید").assertExists()
        if (step == "invalid") compose.onNodeWithText("لطفاً بانک مورد نظر را انتخاب کنید.").assertExists()
        if (step == "filled") compose.onNodeWithText("2,500,000").assertExists()
        capture("account-bank-$step-${suffix(theme)}.png")
    }

    @Test fun bankNewDark() = bankForm(null, "new")

    @Test fun bankNewLight() = bankForm("light", "new")

    @Test fun bankInvalidDark() = bankForm(null, "invalid")

    @Test fun bankInvalidLight() = bankForm("light", "invalid")

    @Test fun bankPickerDark() = bankForm(null, "picker")

    @Test fun bankPickerLight() = bankForm("light", "picker")

    @Test fun bankFilledDark() = bankForm(null, "filled")

    @Test fun bankFilledLight() = bankForm("light", "filled")

    private fun deleteFlow(theme: String?, step: String) {
        val vm = show(theme)
        if (step == "locked") {
            vm.toggle(keyOf(vm, "اغذیه"))
            vm.delete(keyOf(vm, "خرید روزانه و سوپرمارکت"))
        } else {
            vm.selectTab("person")
            vm.delete(keyOf(vm, "علی رضایی"))
        }
        if (step != "dialog") vm.dialogConfirm()
        compose.waitForIdle()
        when (step) {
            "dialog" -> compose.onNodeWithText("تأیید و حذف").assertExists()
            "confirm" -> compose.onNodeWithText("آیا از حذف این حساب یا سرفصل اطمینان دارید؟").assertExists()
            else -> compose.onNodeWithText("باشه").assertExists()
        }
        capture("account-delete-$step-${suffix(theme)}.png")
    }

    @Test fun deleteDialogDark() = deleteFlow(null, "dialog")

    @Test fun deleteDialogLight() = deleteFlow("light", "dialog")

    @Test fun deleteConfirmDark() = deleteFlow(null, "confirm")

    @Test fun deleteConfirmLight() = deleteFlow("light", "confirm")

    @Test fun deleteLockedDark() = deleteFlow(null, "locked")

    @Test fun deleteLockedLight() = deleteFlow("light", "locked")
}
