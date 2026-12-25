package com.maymoney.app.ui.feature.loans

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.LoanPageTab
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
 * فرم افزودن/ویرایش وام (فاز C، C-5b) روی JVM (Robolectric، ۳۹۳×۸۷۳dp)، هم‌نام با مرجع‌های WebView `docs/references/phaseC/loan-form-*`
 * (`tools/reference-capture/screens/loan-form.cjs`، امروز ۱۴۰۵/۰۹/۱۹، بی‌حساب مثل seed مرجع). اسکرول فرم مثل مرجع: بخش نام‌برده
 * ۱۵dp زیر بالای ناحیهٔ اسکرول، یا تا ته. تصویرها در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class LoanFormScreenshotTest {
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

    private fun show(vm: LoansViewModel) {
        compose.setContent {
            val state by vm.state.collectAsState()
            LoansScreen(
                state = state,
                onBack = {},
                onTab = vm::selectTab,
                onFilter = vm::selectFilter,
                onOpenSchedule = vm::openSchedule,
                onCloseSchedule = vm::closeSchedule,
                onScheduleStatus = vm::selectScheduleStatus,
                onScheduleLoan = vm::selectScheduleLoan,
                onAction = { action, position ->
                    when (action) {
                        LoanUnwiredAction.ADD -> vm.openAdd()
                        LoanUnwiredAction.ADD_FIRST -> vm.openAddFirst()
                        LoanUnwiredAction.EDIT -> vm.requestEdit(position)
                        else -> Unit
                    }
                },
                dialogs = LoanDialogActions.of(vm),
            )
        }
        compose.waitForIdle()
    }

    private fun tap(text: String) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().size.let { check(it > 0) { "no node $text" } }
        compose.onAllNodesWithText(text)[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun vm(store: LoanActionsTestStore, theme: String?) = LoanActionsTestStore.viewModel(store, theme, pickerAccounts = emptyList())

    /** ناحیهٔ اسکرول فرم: تا [text] (بالای آن ۱۵dp زیر بالای ناحیه، مثل `scrollTop` مرجع) یا تا ته. */
    private fun scroll(text: String?) {
        val density = compose.activity.resources.displayMetrics.density
        val form = compose.onAllNodes(hasScrollAction() and hasAnyDescendant(hasText("آیکون نمایش:")))[0]
        val top = form.fetchSemanticsNode().boundsInRoot.top
        val delta = if (text == null) 100_000f else compose.onAllNodesWithText(text).fetchSemanticsNodes().first().boundsInRoot.top - top - 15f * density
        form.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, delta) }
        compose.waitForIdle()
    }

    private fun typeAmount(vm: LoansViewModel, field: String, digits: String) {
        vm.formOpenKeypad(field)
        vm.keypadClear()
        vm.keypadDigits(digits)
        vm.keypadConfirm()
        compose.waitForIdle()
    }

    private fun open(theme: String?, purchases: Boolean = false): Pair<LoansViewModel, LoanActionsTestStore> {
        val store = LoanActionsTestStore()
        val vm = vm(store, theme)
        show(vm)
        if (purchases) {
            vm.selectTab(LoanPageTab.PURCHASES)
            compose.waitForIdle()
            tap("ثبت قسط جدید")
        } else {
            tap("ثبت وام جدید")
        }
        return vm to store
    }

    private fun suffix(theme: String?) = if (theme == "light") "light" else "dark"

    private fun fill(vm: LoansViewModel) {
        vm.formName("وام خرید خودرو")
        typeAmount(vm, "principal", "120000000")
        typeAmount(vm, "installment", "11000000")
        tap("بانک در ابتدا کارمزد یا حق‌العمل کسر کرده است")
        typeAmount(vm, "fee", "2000000")
    }

    private fun new(theme: String?) {
        val (_, store) = open(theme)
        compose.onNodeWithText("مشخصات تسهیلات و وام بانکی").assertExists()
        compose.onNodeWithText("ثبت وام و زمان‌بندی اقساط").assertExists()
        capture("loan-form-new-${suffix(theme)}.png")
        scroll(null)
        capture("loan-form-end-${suffix(theme)}.png")
        assertEquals(0, store.applied)
    }

    @Test fun newDark() = new(null)

    @Test fun newLight() = new("light")

    private fun filled(theme: String?) {
        val (vm, store) = open(theme)
        fill(vm)
        compose.onNodeWithText("مابه‌التفاوت بازپرداخت (سود یا کارمزد تعهد):").assertExists()
        scroll("حساب بانکی و وضعیت واریز")
        capture("loan-form-filled-${suffix(theme)}.png")
        scroll(null)
        capture("loan-form-filled-end-${suffix(theme)}.png")
        assertEquals(0, store.applied)
    }

    @Test fun filledDark() = filled(null)

    @Test fun filledLight() = filled("light")

    private fun error(theme: String?) {
        val (_, store) = open(theme)
        tap("ثبت وام و زمان‌بندی اقساط")
        compose.onNodeWithText("لطفاً نام وام یا تسهیلات را وارد کنید.").assertExists()
        capture("loan-form-error-${suffix(theme)}.png")
        assertEquals(0, store.applied)
    }

    @Test fun errorDark() = error(null)

    @Test fun errorLight() = error("light")

    private fun spent(theme: String?) {
        val (_, store) = open(theme)
        tap("مبلغ وام قبلاً خرج شده است (مانده اول دوره تسهیلات)")
        compose.onNodeWithText("توجه حسابداری").assertExists()
        capture("loan-form-spent-${suffix(theme)}.png")
        tap("متوجه شدم، تایید")
        scroll("حساب بانکی و وضعیت واریز")
        capture("loan-form-spent-on-${suffix(theme)}.png")
        assertEquals(0, store.applied)
    }

    @Test fun spentDark() = spent(null)

    @Test fun spentLight() = spent("light")

    private fun purchase(theme: String?) {
        val (vm, store) = open(theme, purchases = true)
        typeAmount(vm, "principal", "60000000")
        typeAmount(vm, "down", "12000000")
        compose.onNodeWithText("مانده قابل تقسیط:").assertExists()
        scroll("پیش‌پرداخت نقدی اولیه")
        capture("loan-form-purchase-${suffix(theme)}.png")
        assertEquals(0, store.applied)
    }

    @Test fun purchaseDark() = purchase(null)

    @Test fun purchaseLight() = purchase("light")

    private fun edit(theme: String?) {
        val store = LoanActionsTestStore()
        val vm = vm(store, theme)
        show(vm)
        vm.requestEdit(vm.state.value.cards.first { it.card.name == "قرض از علی" }.card.position)
        compose.waitForIdle()
        compose.onNodeWithText("ذخیره تغییرات").assertExists()
        capture("loan-form-edit-${suffix(theme)}.png")
        assertEquals(0, store.applied)
    }

    @Test fun editDark() = edit(null)

    @Test fun editLight() = edit("light")

    private fun lottery(theme: String?) {
        val store = LoanActionsTestStore()
        val vm = vm(store, theme)
        show(vm)
        vm.selectTab(LoanPageTab.PURCHASES)
        compose.waitForIdle()
        vm.requestEdit(vm.state.value.cards.first { it.card.name == "صندوق فامیلی" }.card.position)
        compose.waitForIdle()
        tap("کل مبلغ قرعه‌کشی تا کنون دریافت شده است")
        scroll("وضعیت و نوبت قرعه‌کشی")
        capture("loan-form-lottery-${suffix(theme)}.png")
        assertEquals(0, store.applied)
    }

    @Test fun lotteryDark() = lottery(null)

    @Test fun lotteryLight() = lottery("light")
}
