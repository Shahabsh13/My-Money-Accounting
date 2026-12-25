package com.maymoney.app.ui.feature.loans

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.data.mapper.LoanWriteMapper
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LoanDocumentDraft
import com.maymoney.app.domain.model.LoanPageTab
import com.maymoney.app.domain.usecase.loans.LoanWriteRules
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * پنجره‌های نوشتن صفحهٔ وام‌ها (فاز C، C-5) روی JVM (Robolectric، ۳۹۳×۸۷۳dp)، هم‌نام با مرجع‌های WebView
 * `docs/references/phaseC/loan-*` (`tools/reference-capture/screens/loans-actions.cjs`، امروز ۱۴۰۵/۰۹/۱۹، بی‌حساب مثل seed مرجع):
 * «پرداخت و تسویه قسط»، «لغو وضعیت پرداخت قسط»، «ثبت دریافت وجه قرعه‌کشی»، «حذف قرض از علی» و هشدار قفل 194. تصویرها در
 * `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class LoanActionsScreenshotTest {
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
                        LoanUnwiredAction.PAY -> vm.openPay(position)
                        LoanUnwiredAction.CANCEL_PAYMENT -> vm.openCancel(position)
                        LoanUnwiredAction.LOTTERY_RECEIVED -> vm.openLottery(position)
                        LoanUnwiredAction.DELETE -> vm.openDelete(position)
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
        compose.onAllNodesWithText(text)[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun vm(store: LoanActionsTestStore, theme: String?) = LoanActionsTestStore.viewModel(store, theme, pickerAccounts = emptyList())

    private fun pay(theme: String?, suffix: String) {
        val store = LoanActionsTestStore()
        val vm = vm(store, theme)
        show(vm)
        vm.openSchedule(LegacyId("1", true))
        compose.waitForIdle()
        tap("پرداخت")
        compose.onNodeWithText("پرداخت و تسویه قسط").assertExists()
        // ردیف زمان‌بندی زیر پنجره هم «قسط ۶ از ۱۲» دارد: پنجره یک گره بیشتر می‌افزاید.
        assertTrue(compose.onAllNodesWithText("قسط ۶ از ۱۲").fetchSemanticsNodes().size >= 2)
        compose.onNodeWithText("انتخاب حساب بانکی / صندوق...").assertExists()
        capture("loan-pay-$suffix.png")
        assertEquals(0, store.applied)
    }

    @Test fun payDark() = pay(null, "dark")

    @Test fun payLight() = pay("light", "light")

    private fun cancel(theme: String?, suffix: String) {
        val store = LoanActionsTestStore()
        val vm = vm(store, theme)
        show(vm)
        vm.openSchedule(LegacyId("1", true))
        vm.openCancel(vm.state.value.rows.first { it.row.paid }.row.position)
        compose.onNodeWithText("لغو وضعیت پرداخت قسط").assertExists()
        capture("loan-cancel-$suffix.png")
        tap("انصراف")
        assertNull(vm.state.value.confirm)
        assertEquals(0, store.applied)
    }

    @Test fun cancelDark() = cancel(null, "dark")

    @Test fun cancelLight() = cancel("light", "light")

    private fun lottery(theme: String?, suffix: String) {
        val store = LoanActionsTestStore()
        val vm = vm(store, theme)
        show(vm)
        vm.selectTab(LoanPageTab.PURCHASES)
        compose.waitForIdle()
        tap("ثبت دریافت وجه قرعه")
        compose.onNodeWithText("ثبت دریافت وجه قرعه‌کشی").assertExists()
        compose.onNodeWithText("انتخاب حساب واریز...").assertExists()
        capture("loan-lottery-$suffix.png")
        assertEquals(0, store.applied)
    }

    @Test fun lotteryDark() = lottery(null, "dark")

    @Test fun lotteryLight() = lottery("light", "light")

    private fun delete(theme: String?, suffix: String) {
        val store = LoanActionsTestStore()
        val vm = vm(store, theme)
        show(vm)
        vm.openDelete(vm.state.value.cards.first { it.card.name == "قرض از علی" }.card.position)
        compose.onNodeWithText("حذف قرض از علی").assertExists()
        capture("loan-delete-$suffix.png")
        tap("انصراف")
        assertEquals(0, store.applied)
    }

    @Test fun deleteDark() = delete(null, "dark")

    @Test fun deleteLight() = delete("light", "light")

    private fun locked(theme: String?, suffix: String) {
        val store = LoanActionsTestStore(
            mutableListOf(
                LoanWriteMapper.transaction(
                    LoanDocumentDraft(LegacyId("9001", true), LegacyId("1", true), 10_000_000, "expense", "بانک ملی", "پرداخت قسط وام", "1405/02/08",
                        "پرداخت قسط ۱ از ۱۲ وام مسکن", LegacyId("1", true), LegacyId("1000", true)), 0,
                ),
            ),
        )
        val vm = vm(store, theme)
        show(vm)
        vm.openDelete(vm.state.value.cards.first { it.card.name == "وام مسکن" }.card.position)
        compose.onNodeWithText(LoanWriteRules.DELETE_LOCKED).assertExists()
        capture("loan-locked-$suffix.png")
        tap("باشه")
        assertNull(vm.state.value.alert)
        assertEquals(0, store.applied)
    }

    @Test fun lockedDark() = locked(null, "dark")

    @Test fun lockedLight() = locked("light", "light")
}
