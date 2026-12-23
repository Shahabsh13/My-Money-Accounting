package com.maymoney.app.ui.feature.cheques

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
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.repository.ChequeWriteRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.usecase.cheques.EditChequesUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.transactions.JdbcTransactionDao
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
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
 * پنجره‌های کنش «مدیریت چک‌ها» (فاز C، برش C-4) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مرجع ۵i (`cheques/cheques-reference.json`،
 * امروز ۱۴۰۵/۰۹/۱۹) و همان لمس‌های `tools/reference-capture/screens/cheques-actions.cjs`؛ تصویرها `cheque-*-{dark,light}.png` در
 * `app/build/home-screenshots` (artifact `native-screenshots`) کنار مرجع‌های `docs/references/phaseC/cheque-*`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ChequeActionsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * درایور sqlite-jdbc باید در classloader سندباکس Robolectric ثبت شود؛ وگرنه نخستین `DriverManager.getConnection` (درایوری که
     * ServiceLoader با classloader دیگری ثبت کرده) «No suitable driver» می‌دهد.
     */
    @Before fun setUp() {
        Class.forName("org.sqlite.JDBC")
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After fun tearDown() = Dispatchers.resetMain()

    private object DirectRunner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    /** مثل seed مرجع: هیچ حساب بانکی/صندوقی برای انتخابگر و فرم پرداخت. */
    private object NoAccounts : AccountRepository {
        override suspend fun getAll(): List<Account> = emptyList()
        override suspend fun getBySource(sourceKey: String): List<Account> = emptyList()
        override suspend fun count(): Int = 0
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
    }

    private var stored = ChequesTestData.Stored(mutableMapOf())

    private fun viewModel(theme: String?): ChequesViewModel {
        val values = mutableMapOf("hesabno:currency" to "rial")
        if (theme != null) values["hesabno:theme"] = theme
        stored = ChequesTestData.Stored(values)
        val docs = ChequesTestData.fixture["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
        val edit = EditChequesUseCase(
            ChequeWriteRepositoryImpl(JdbcTransactionDao(docs), DirectRunner, Dispatchers.Unconfined),
            LedgerAccountsSource(NoAccounts),
            clock = { 1_796_977_805_000L },
            timeOfDay = { "11:00:00" },
        )
        return ChequesViewModel(
            ChequesTestData.useCase(ChequesTestData.Repo(), stored),
            stored,
            editCheques = edit,
            pickerAccounts = { emptyList() },
            today = { "1405/09/19" },
        )
    }

    private fun capture(name: String) {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
    }

    private fun show(vm: ChequesViewModel) {
        compose.setContent {
            val state by vm.state.collectAsState()
            ChequesScreen(
                state = state,
                onBack = {},
                onUnwired = vm::onCardAction,
                dialogs = ChequeDialogActions.of(vm),
            )
        }
        compose.waitForIdle()
    }

    private fun shoot(theme: String?, name: String, action: (ChequesViewModel) -> Unit): ChequesViewModel {
        val vm = viewModel(theme)
        action(vm)
        show(vm)
        capture("$name-${theme ?: "dark"}.png")
        return vm
    }

    /** متنی که روی صفحهٔ زیرین هم هست (برچسب وضعیت کارت، بنر قفل کارت): پنجره یک گره بیشتر می‌افزاید. */
    private fun assertShownAtLeast(text: String, count: Int) =
        assertTrue(text, compose.onAllNodesWithText(text).fetchSemanticsNodes().size >= count)

    @Test
    fun passDialogDark() {
        shoot(null, "cheque-pass") { it.onCardAction(ChequeUnwiredAction.CONFIRM, 1) }
        compose.onNodeWithText("تایید پاس‌شدن چک و کسر از حساب").assertExists()
        compose.onNodeWithText("تاریخ واقعی وصول / پاس‌شدن").assertExists()
        compose.onNodeWithText("وصول: ۱۴۰۵/۱۰/۰۱").assertExists()
        compose.onNodeWithText("تایید و کسر از حساب").assertExists()
        assertEquals(0, stored.writes)
    }

    @Test
    fun passDialogLight() {
        shoot("light", "cheque-pass") { it.onCardAction(ChequeUnwiredAction.CONFIRM, 1) }
        compose.onNodeWithText("تایید پاس‌شدن چک و کسر از حساب").assertExists()
        compose.onNodeWithText("تاریخ واقعی وصول / پاس‌شدن").assertExists()
        compose.onNodeWithText("وصول: ۱۴۰۵/۱۰/۰۱").assertExists()
        compose.onNodeWithText("تایید و کسر از حساب").assertExists()
        assertEquals(0, stored.writes)
    }

    @Test
    fun clearPickerDark() {
        shoot(null, "cheque-clear") { it.onCardAction(ChequeUnwiredAction.CONFIRM, 0) }
        compose.onNodeWithText("تایید وصول چک به حساب").assertExists()
        compose.onNodeWithText("تاریخ واقعی وصول / پاس‌شدن").assertExists()
    }

    @Test
    fun clearPickerLight() {
        shoot("light", "cheque-clear") { it.onCardAction(ChequeUnwiredAction.CONFIRM, 0) }
        compose.onNodeWithText("تایید وصول چک به حساب").assertExists()
        compose.onNodeWithText("تاریخ واقعی وصول / پاس‌شدن").assertExists()
    }

    @Test
    fun statusSheetDark() {
        val vm = shoot(null, "cheque-status") { it.onCardAction(ChequeUnwiredAction.CHANGE_STATUS, 2) }
        compose.onNodeWithText("وضعیت چک ۴۴۱۲").assertExists()
        assertEquals("in_progress", vm.state.value.statusSheet?.current)
        assertShownAtLeast("خوابیده در بانک", 2)
    }

    @Test
    fun statusSheetLight() {
        val vm = shoot("light", "cheque-status") { it.onCardAction(ChequeUnwiredAction.CHANGE_STATUS, 2) }
        compose.onNodeWithText("وضعیت چک ۴۴۱۲").assertExists()
        assertEquals("in_progress", vm.state.value.statusSheet?.current)
        assertShownAtLeast("خوابیده در بانک", 2)
    }

    @Test
    fun lockNoticeDark() {
        val vm = shoot(null, "cheque-lock") { it.onCardAction(ChequeUnwiredAction.CHANGE_STATUS, 13) }
        val text = "تغییر وضعیت این چک انجام نشد. پیوست: پرداخت ثبت‌شده با حساب جایگزین «صندوق» (بدون سند جداگانه). ابتدا پیوست را لغو کنید."
        assertEquals(text, vm.state.value.notice?.text)
        assertNull(vm.state.value.statusSheet)
        assertShownAtLeast(text, 1)
    }

    @Test
    fun lockNoticeLight() {
        val vm = shoot("light", "cheque-lock") { it.onCardAction(ChequeUnwiredAction.CHANGE_STATUS, 13) }
        val text = "تغییر وضعیت این چک انجام نشد. پیوست: پرداخت ثبت‌شده با حساب جایگزین «صندوق» (بدون سند جداگانه). ابتدا پیوست را لغو کنید."
        assertEquals(text, vm.state.value.notice?.text)
        assertNull(vm.state.value.statusSheet)
        assertShownAtLeast(text, 1)
    }

    @Test
    fun returnOptionsDark() {
        shoot(null, "cheque-return") { it.onCardAction(ChequeUnwiredAction.SETTLE_REMAINDER, 11) }
        compose.onNodeWithText("پیگیری برگشت چک").assertExists()
        compose.onNodeWithText("معامله / ماندهٔ بدهی لغو شده").assertExists()
        assertEquals(0, stored.writes)
    }

    @Test
    fun returnOptionsLight() {
        shoot("light", "cheque-return") { it.onCardAction(ChequeUnwiredAction.SETTLE_REMAINDER, 11) }
        compose.onNodeWithText("پیگیری برگشت چک").assertExists()
        compose.onNodeWithText("معامله / ماندهٔ بدهی لغو شده").assertExists()
        assertEquals(0, stored.writes)
    }

    @Test
    fun paymentFormDark() {
        shoot(null, "cheque-payment") { it.onCardAction(ChequeUnwiredAction.SETTLE_REMAINDER, 11); it.returnAccount() }
        compose.onNodeWithText("حساب پرداخت‌کننده").assertExists()
        compose.onAllNodesWithText("ثبت پرداخت جایگزین")[0].assertExists()
        compose.onNodeWithText("بازگشت").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ثبت پرداخت جایگزین").assertExists()
    }

    @Test
    fun paymentFormLight() {
        shoot("light", "cheque-payment") { it.onCardAction(ChequeUnwiredAction.SETTLE_REMAINDER, 11); it.returnAccount() }
        compose.onNodeWithText("حساب پرداخت‌کننده").assertExists()
        compose.onAllNodesWithText("ثبت پرداخت جایگزین")[0].assertExists()
        compose.onNodeWithText("بازگشت").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ثبت پرداخت جایگزین").assertExists()
    }

    @Test
    fun cancelResolutionConfirmDark() {
        shoot(null, "cheque-confirm") { it.onCardAction(ChequeUnwiredAction.CANCEL_RESOLUTION, 13) }
        compose.onNodeWithText("بله").assertExists()
        compose.onNodeWithText("انصراف").assertExists()
    }

    @Test
    fun cancelResolutionConfirmLight() {
        shoot("light", "cheque-confirm") { it.onCardAction(ChequeUnwiredAction.CANCEL_RESOLUTION, 13) }
        compose.onNodeWithText("بله").assertExists()
        compose.onNodeWithText("انصراف").assertExists()
    }
}
