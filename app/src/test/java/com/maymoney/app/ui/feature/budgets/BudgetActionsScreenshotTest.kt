package com.maymoney.app.ui.feature.budgets

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر لایه‌های نوشتن «بودجه‌بندی هوشمند» (فاز C، C-6) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با همان نام‌های مرجع WebView
 * (`tools/reference-capture/screens/budgets-actions.cjs`): فرم تازه، حلقهٔ خطا (B50: حلقهٔ سقف هم)، پیشنهاد، انتخابگر سرفصل
 * (B51: روی فرم)، ویرایش، ویرایش با حساب، ویرایش سالانه، پنجرهٔ مدل و صفحه پس از مدل؛ تیره و روشن. تصویرها در
 * `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class BudgetActionsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun capture(name: String): Bitmap {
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

    private val shown = mutableStateOf<BudgetsUiState?>(null)
    private val shownActions = mutableStateOf(BudgetActions())

    /** `setContent` فقط یک‌بار در هر آزمون مجاز است؛ وضعیت‌های بعدی از راه [shown] عوض می‌شوند. */
    private fun show(state: BudgetsUiState, actions: BudgetActions = BudgetActions()) {
        val first = shown.value == null
        shownActions.value = actions
        shown.value = state
        if (first) {
            compose.setContent {
                val current by shown
                val currentActions by shownActions
                current?.let { BudgetsScreen(state = it, onBack = {}, actions = currentActions) }
            }
        }
        compose.waitForIdle()
    }

    private val themes = listOf(null to "dark", "light" to "light")

    @Test
    fun newFormInvalidAndSuggestion() {
        for ((theme, suffix) in themes) {
            val f = BudgetActionsTestData.viewModel(theme)
            f.vm.openAdd()
            show(f.vm.state.value)
            compose.onNodeWithText("تعریف بودجه‌بندی جدید").assertExists()
            compose.onNodeWithText("سرفصل‌های پیشنهادی بودجه:").assertExists()
            compose.onNodeWithText("🌐 کل هزینه‌ها (سقف کلی ماهانه)").assertExists()
            compose.onNodeWithText("ثبت و اعمال بودجه‌بندی").assertExists()
            val bitmap = capture("budget-form-new-$suffix.png")
            // زمینهٔ سربرگ فرم (`bg-stone-950/80`) و دکمهٔ آبی ثبت.
            assertPixel(bitmap, 200f, 12f, if (theme == null) 0xFF101214 else 0xFFF1F5F9)
            f.vm.submit()
            show(f.vm.state.value)
            assertTrue(f.vm.state.value.form!!.titleInvalid && f.vm.state.value.form!!.limitInvalid)
            capture("budget-form-invalid-$suffix.png")
            // مرجع `budget-form-suggestion`: فرم تازه (بی «ثبت» پیشین) و لمس «رستوران و فست‌فود».
            f.vm.closeForm()
            f.vm.openAdd()
            f.vm.suggestion(2)
            show(f.vm.state.value)
            assertFalse(f.vm.state.value.form!!.titleInvalid || f.vm.state.value.form!!.limitInvalid)
            capture("budget-form-suggestion-$suffix.png")
        }
    }

    @Test
    fun pickerWithTheAllExpensesOption() {
        for ((theme, suffix) in themes) {
            val f = BudgetActionsTestData.viewModel(theme)
            f.vm.openAdd()
            f.vm.openPicker()
            val events = mutableListOf<String>()
            show(f.vm.state.value, BudgetActions(onPickerSpecial = { events += "special" }, onClosePicker = { events += "close" }))
            compose.onNodeWithText("انتخاب سرفصل هزینه برای بودجه‌بندی").assertExists()
            compose.onNodeWithText("سرفصل مورد نظر جهت تعیین سقف مصرف ماهانه را انتخاب کنید").assertExists()
            compose.onNodeWithText("بودجه‌بندی کلی بر روی مجموع تمامی مصارف و هزینه‌ها").assertExists()
            // `Mr` بودجه بی `onSaveAccount` ⇒ بی دکمه‌های «افزودن … جدید» (`g`).
            assertEquals(0, compose.onAllNodesWithText("افزودن سرفصل جدید به «هزینه‌ها» +").fetchSemanticsNodes().size)
            capture("budget-form-picker-$suffix.png")
            compose.onNodeWithText("بودجه‌بندی کلی بر روی مجموع تمامی مصارف و هزینه‌ها").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(listOf("special"), events)
        }
    }

    @Test
    fun editForms() {
        for ((theme, suffix) in themes) {
            val f = BudgetActionsTestData.viewModel(theme)
            f.vm.openEdit(0)
            show(f.vm.state.value)
            compose.onNodeWithText("ویرایش بودجه‌بندی").assertExists()
            compose.onNodeWithText("ذخیره تغییرات بودجه").assertExists()
            capture("budget-form-edit-$suffix.png")
            f.vm.openEdit(1)
            show(f.vm.state.value)
            compose.onNodeWithText("🍔").assertExists()
            compose.onNodeWithText("۱،۵۰۰،۰۰۰").assertExists()
            capture("budget-form-edit-account-$suffix.png")
            f.vm.openEdit(4)
            show(f.vm.state.value)
            compose.onNodeWithText("سالانه").assertExists()
            assertEquals(0, compose.onAllNodesWithText("ماه شمسی").fetchSemanticsNodes().size)
            capture("budget-form-edit-yearly-$suffix.png")
        }
    }

    @Test
    fun modelDialogAndPageAfterTheModel() {
        for ((theme, suffix) in themes) {
            val f = BudgetActionsTestData.viewModel(theme)
            f.vm.openModel()
            val events = mutableListOf<String>()
            show(f.vm.state.value, BudgetActions(onApplyModel = { events += "apply" }, onCloseModel = { events += "cancel" }))
            compose.onNodeWithText("خوراک، مسکن، قبوض، حمل‌ونقل و خریدهای اساسی").assertExists()
            capture("budget-model-dialog-$suffix.png")
            compose.onNodeWithText("تولید و اعمال خودکار").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("انصراف").performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(listOf("apply", "cancel"), events)

            val empty = BudgetActionsTestData.viewModel(theme, view = "budget-empty")
            empty.vm.openModel()
            empty.vm.applyModel()
            empty.vm.consumeToast()
            show(empty.vm.state.value)
            compose.onNodeWithText("۴ مورد").assertExists()
            compose.onNodeWithText("خوراک و سوپرمارکت (نیازهای ضروری)").assertExists()
            capture("budget-after-model-$suffix.png")
        }
    }
}
