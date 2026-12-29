package com.maymoney.app.ui.feature.fiscal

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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.fiscal.FiscalYearsWriteTestStore
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.transactions.TransactionToast
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
 * پنجره‌های نوشتنی «سال مالی و دوره‌ها» (فاز C، C-9 بخش‌های ۱ و ۲) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با ViewModel/use case/مخزن واقعی روی
 * جدول‌های درون‌حافظه ([FiscalYearsWriteTestStore]، دادهٔ مرجع بند ۶)؛ پیام کوتاه سراسری همان [TransactionToast] میزبان پیش‌نمایش
 * (۸۸dp بالای لبهٔ پایین). مرجع‌ها: `docs/references/phaseC/fiscal-{new-period,new-period-error,new-created,auto-confirm,
 * auto-confirm-checked,auto-done,reopen-confirm,reopen-done,manual-step1…4}-{dark,light}` (`tools/reference-capture/screens/fiscal-actions.cjs`)؛
 * حالت‌های فقط Native بی مرجع: `fiscal-reopen-blocked` (B129) و `fiscal-all-closed` (B132). تصویرها در
 * `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class FiscalActionsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val mainYears: String by lazy {
        LegacyJson.parseToJsonElement(
            javaClass.getResourceAsStream("/fiscal/fiscal-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject["scenarios"]!!.jsonObject["main"]!!.jsonObject["fiscalYears"].toString()
    }

    private fun save(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }

    private fun store(name: String) = FiscalYearsWriteTestStore(mainYears, "fy-1405", theme = if (name == "light") "light" else null)

    private fun show(st: FiscalYearsWriteTestStore, events: MutableList<String> = mutableListOf()) {
        val vm = st.vm
        compose.setContent {
            val state by vm.state.collectAsState()
            Box(Modifier.fillMaxSize()) {
                FiscalYearsScreen(
                    state = state,
                    onBack = {},
                    onSelect = vm::selectPeriod,
                    onCloseDetail = vm::closeDetail,
                    onUnwired = { events += it.name },
                    dialogs = FiscalDialogActions(
                        onNewPeriod = vm::openNewPeriod,
                        onTitle = vm::setNewPeriodTitle,
                        onNotes = vm::setNewPeriodNotes,
                        onOpenRange = vm::openRange,
                        onSubmitNewPeriod = vm::submitNewPeriod,
                        onCloseNewPeriod = vm::closeNewPeriod,
                        onRangeCancel = vm::rangeCancel,
                        onRangeConfirm = vm::rangeConfirm,
                        onAutoClose = vm::openAutoClose,
                        onAutoConfirmed = vm::setAutoConfirmed,
                        onCloseAutoClose = vm::closeAutoClose,
                        onReopen = vm::openReopen,
                        onCloseReopen = vm::closeReopen,
                        onAutoConfirm = vm::confirmAutoClose,
                        onReopenConfirm = vm::confirmReopen,
                        onManual = vm::openManual,
                        onCloseManual = vm::closeManual,
                        onManualPrevious = vm::manualPrevious,
                        onManualNext = vm::manualNext,
                        onManualClosingDate = vm::setManualClosingDate,
                        onManualNotes = vm::setManualNotes,
                        onManualDestination = vm::setManualDestination,
                        onManualTitle = vm::setManualTitle,
                        onManualRange = vm::openManualRange,
                        onManualSubmit = vm::submitManual,
                    ),
                )
                // نوار پیام در مرجع (۳۰۰ms پس از لمس، با زمان گرفتن عکس) حدود ۰٫۴۲ مانده است.
                state.toast?.let { TransactionToast(it, {}, {}, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp), progress = 0.42f) }
            }
        }
        compose.waitForIdle()
    }

    private fun click(text: String) {
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun plus() {
        compose.onNodeWithContentDescription("تعریف دوره مالی جدید").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun newPeriod(name: String) {
        val st = store(name)
        val events = mutableListOf<String>()
        show(st, events)
        plus()
        val form = st.vm.state.value.newPeriod!!
        assertEquals("سال مالی 1406", form.title)
        assertEquals(listOf("1406/01/01", "1406/12/29"), listOf(form.startDate, form.endDate))
        compose.onNodeWithText("تعریف دوره مالی جدید").assertExists()
        compose.onNodeWithText("1406/12/29").assertExists()
        assertEquals(listOf("NEW_PERIOD"), events)
        save("fiscal-new-period-$name")
        // «بازهٔ دوره مالی» انتخابگر `ul` را با همان دو تاریخ باز می‌کند؛ «انصراف» آن بی‌تغییر می‌بندد.
        compose.onNodeWithContentDescription("بازهٔ دوره مالی از تا").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertNotNull(st.vm.state.value.picker)
        st.vm.rangeCancel()
        compose.waitForIdle()
        assertNull(st.vm.state.value.picker)
        click("انصراف")
        assertNull(st.vm.state.value.newPeriod)
        assertEquals(0, st.writes)
    }

    @Test fun newPeriodDark() = newPeriod("dark")

    @Test fun newPeriodLight() = newPeriod("light")

    private fun newPeriodError(name: String) {
        val st = store(name)
        show(st)
        plus()
        st.vm.setNewPeriodTitle("")
        compose.waitForIdle()
        click("ثبت دوره مالی")
        assertTrue(st.vm.state.value.newPeriod!!.invalid)
        compose.onNodeWithText("لطفاً عنوان دوره مالی را وارد کنید").assertExists()
        assertEquals(0, st.writes)
        assertEquals(5, st.rows.size)
        save("fiscal-new-period-error-$name")
    }

    @Test fun newPeriodErrorDark() = newPeriodError("dark")

    @Test fun newPeriodErrorLight() = newPeriodError("light")

    private fun newCreated(name: String) {
        val st = store(name)
        show(st)
        plus()
        click("ثبت دوره مالی")
        assertNull(st.vm.state.value.newPeriod)
        assertEquals(6, st.rows.size)
        assertEquals("fy-1767000000000", st.values["hesabno:active_fiscal_year_id"])
        compose.onNodeWithText("دوره مالی جدید «سال مالی 1406» ایجاد شد").assertExists()
        compose.onNodeWithText("۶ دوره ثبت‌شده").assertExists()
        save("fiscal-new-created-$name")
    }

    @Test fun newCreatedDark() = newCreated("dark")

    @Test fun newCreatedLight() = newCreated("light")

    private fun autoConfirm(name: String) {
        val st = store(name)
        val events = mutableListOf<String>()
        show(st, events)
        click("باز کردن/بستن اتوماتیک سال های مالی")
        compose.onNodeWithText("بستن اتوماتیک سال مالی").assertExists()
        // C-9 بخش ۲ (B131/B133/B134): سود Native (WebView «+۱۵۵،۰۲۳،۰۰۰ ریال»).
        compose.onNodeWithText("+۱۵۵,۶۴۳,۰۰۰ ریال").assertExists()
        // بی تیک دکمهٔ نهایی کم‌رنگ است و لمس نمی‌شود.
        compose.onNodeWithText("بستن و ایجاد دوره جدید").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        assertEquals(listOf("AUTO_BAR"), events)
        save("fiscal-auto-confirm-$name")
        click("صحت مانده‌ها و صدور اسناد را تایید می‌کنم.")
        assertTrue(st.vm.state.value.autoClose!!.confirmed)
        save("fiscal-auto-confirm-checked-$name")
        click("انصراف")
        assertNull(st.vm.state.value.autoClose)
        assertEquals(0, st.writes)
    }

    @Test fun autoConfirmDark() = autoConfirm("dark")

    @Test fun autoConfirmLight() = autoConfirm("light")

    /** C-9 بخش ۲: «بستن و ایجاد دوره جدید» ⇒ سال تازه بالای فهرست، پیام سراسری؛ اسناد زنده بایگانی، مانده‌ها فقط با `initialBalance` (B128). */
    private fun autoDone(name: String) {
        val st = store(name)
        val events = mutableListOf<String>()
        show(st, events)
        click("باز کردن/بستن اتوماتیک سال های مالی")
        click("صحت مانده‌ها و صدور اسناد را تایید می‌کنم.")
        click("بستن و ایجاد دوره جدید")
        assertEquals(listOf("AUTO_BAR", "AUTO_CLOSE_CONFIRM"), events)
        assertNull(st.vm.state.value.autoClose)
        assertEquals("fy-1406", st.values["hesabno:active_fiscal_year_id"])
        assertEquals(0, st.tables.transactions.size)
        assertEquals(164_719_000L, st.tables.balancesByName()["ملت"])
        compose.onNodeWithText("سال مالی با موفقیت بسته شد و «سال مالی 1406» ایجاد گردید").assertExists()
        compose.onNodeWithText("۶ دوره ثبت‌شده").assertExists()
        save("fiscal-auto-done-$name")
    }

    @Test fun autoDoneDark() = autoDone("dark")

    @Test fun autoDoneLight() = autoDone("light")

    /** C-9 بخش ۲: پس از بستن ۱۴۰۵، «بازگشایی مجدد سال مالی» همان سال (آخرین سال بسته، سال بعد بی سند) ⇒ پنجرهٔ تأیید ⇒ «تایید بازگشایی». */
    private fun reopen(name: String) {
        val st = store(name)
        val events = mutableListOf<String>()
        show(st, events)
        st.vm.openAutoClose()
        st.vm.setAutoConfirmed(true)
        st.vm.confirmAutoClose()
        compose.waitForIdle()
        st.vm.selectPeriod(2)
        compose.waitForIdle()
        assertNull(st.vm.state.value.detail!!.reopenBlocked)
        click("بازگشایی مجدد سال مالی")
        assertEquals("سال مالی 1405", st.vm.state.value.reopen!!.title)
        compose.onNodeWithText("بازگشایی سال مالی بسته‌شده").assertExists()
        save("fiscal-reopen-confirm-$name")
        click("تایید بازگشایی")
        assertEquals(listOf("REOPEN", "REOPEN_CONFIRM"), events)
        assertNull(st.vm.state.value.reopen)
        assertNull(st.vm.state.value.detail)
        assertEquals("fy-1405", st.values["hesabno:active_fiscal_year_id"])
        assertEquals(39, st.tables.transactions.size)
        compose.onNodeWithText("«سال مالی 1405» مجدداً بازگشایی و به عنوان سال جاری تنظیم شد").assertExists()
        compose.onNodeWithText("۵ دوره ثبت‌شده").assertExists()
        save("fiscal-reopen-done-$name")
    }

    @Test fun reopenDark() = reopen("dark")

    @Test fun reopenLight() = reopen("light")

    /** B129 (حالت فقط Native): ۱۴۰۴ بسته است ولی سال بعدش ۳۹ سند دارد ⇒ دکمهٔ کم‌رنگ بی لمس و پیام نگهبان. */
    private fun reopenBlocked(name: String) {
        val st = store(name)
        val events = mutableListOf<String>()
        show(st, events)
        st.vm.selectPeriod(2)
        compose.waitForIdle()
        val message = "در «سال مالی 1405» ۳۹ سند ثبت شده است؛ برای حفظ اطلاعات، بازگشایی فقط وقتی ممکن است که سال بعد جز سند افتتاحیه سندی نداشته باشد."
        assertEquals(message, st.vm.state.value.detail!!.reopenBlocked)
        compose.onNodeWithText(message).assertExists()
        compose.onNodeWithText("بازگشایی مجدد سال مالی").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        save("fiscal-reopen-blocked-$name")
        st.vm.openReopen()
        assertNull(st.vm.state.value.reopen)
        assertEquals(0, st.writes)
    }

    @Test fun reopenBlockedDark() = reopenBlocked("dark")

    @Test fun reopenBlockedLight() = reopenBlocked("light")

    /** «بستن دستی سال مالی (گام‌به‌گام)»: چهار گام (B137: سربرگ گام واقعی)، سپس «تایید و صدور اسناد». */
    private fun manual(name: String) {
        val st = store(name)
        val events = mutableListOf<String>()
        show(st, events)
        st.vm.selectPeriod(1)
        compose.waitForIdle()
        click("بستن دستی سال مالی (گام‌به‌گام)")
        assertEquals(listOf("MANUAL_CLOSE"), events)
        val m = st.vm.state.value.manual!!
        assertEquals("1405/12/29", m.closingDate)
        assertEquals("بستن دستی سال مالی سال مالی 1405 و صدور اسناد اختتامیه و افتتاحیه", m.notes)
        compose.onNodeWithText("بستن دستی سال مالی · مرحله ۱ از ۴").assertExists()
        compose.onNodeWithText("مرحله قبل").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        save("fiscal-manual-step1-$name")
        click("مرحله بعد")
        compose.onNodeWithText("بستن دستی سال مالی · مرحله ۲ از ۴").assertExists()
        compose.onNodeWithText("+۲۱۱,۴۷۰,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("-۵۵,۸۲۷,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("۱۵۵,۶۴۳,۰۰۰ ریال").assertExists()
        compose.onNodeWithText("سود (زیان) انباشته (استاندارد)").assertExists()
        save("fiscal-manual-step2-$name")
        click("مرحله بعد")
        compose.onNodeWithText("۱۶۴,۷۱۹,۰۰۰ ریال").assertExists()
        save("fiscal-manual-step3-$name")
        click("مرحله بعد")
        compose.onNodeWithText("تایید و صدور اسناد").assertExists()
        assertEquals("سال مالی 1406", st.vm.state.value.manual!!.title)
        save("fiscal-manual-step4-$name")
        click("مرحله قبل")
        assertEquals(3, st.vm.state.value.manual!!.step)
        click("مرحله بعد")
        st.vm.setManualDestination("سرمایه اولیه")
        click("تایید و صدور اسناد")
        assertNull(st.vm.state.value.manual)
        assertEquals("fy-1406", st.values["hesabno:active_fiscal_year_id"])
        assertEquals(-20_000_000L + 155_643_000L, st.tables.balancesByName()["سرمایه اولیه"])
        compose.onNodeWithText("عملیات بستن دستی به پایان رسید و «سال مالی 1406» فعال شد").assertExists()
    }

    @Test fun manualDark() = manual("dark")

    @Test fun manualLight() = manual("light")

    /** B132 (حالت فقط Native): همهٔ دوره‌ها بسته ⇒ نوار پایین پنجرهٔ بستن را باز نمی‌کند، فقط پیام. */
    private fun allClosed(name: String) {
        val years = mainYears.replace("\"isClosed\":false", "\"isClosed\":true").replace("\"status\":\"active\"", "\"status\":\"closed\"")
        val st = FiscalYearsWriteTestStore(years, "fy-1405", theme = if (name == "light") "light" else null)
        show(st)
        click("باز کردن/بستن اتوماتیک سال های مالی")
        assertNull(st.vm.state.value.autoClose)
        compose.onNodeWithText("همهٔ دوره‌های مالی بسته شده‌اند؛ برای ادامه، یک دوره مالی جدید تعریف کنید.").assertExists()
        save("fiscal-all-closed-$name")
        assertEquals(0, st.writes)
    }

    @Test fun allClosedDark() = allClosed("dark")

    @Test fun allClosedLight() = allClosed("light")
}
