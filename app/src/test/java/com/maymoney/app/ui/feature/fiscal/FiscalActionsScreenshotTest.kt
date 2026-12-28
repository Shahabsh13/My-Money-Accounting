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
 * پنجره‌های نوشتنی «سال مالی و دوره‌ها» (فاز C، C-9 بخش ۱) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با ViewModel/use case/مخزن واقعی روی
 * جدول‌های درون‌حافظه ([FiscalYearsWriteTestStore]، دادهٔ مرجع بند ۶)؛ پیام کوتاه سراسری همان [TransactionToast] میزبان پیش‌نمایش
 * (۸۸dp بالای لبهٔ پایین). مرجع‌ها: `docs/references/phaseC/fiscal-{new-period,new-period-error,new-created,auto-confirm,
 * auto-confirm-checked,reopen-confirm}-{dark,light}` (`tools/reference-capture/screens/fiscal-actions.cjs`)؛ تصویرها در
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
        compose.onNodeWithText("+۱۵۵،۰۲۳،۰۰۰ ریال").assertExists()
        // بی تیک دکمهٔ نهایی کم‌رنگ است و لمس نمی‌شود.
        compose.onNodeWithText("بستن و ایجاد دوره جدید").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        assertEquals(listOf("AUTO_BAR"), events)
        save("fiscal-auto-confirm-$name")
        click("صحت مانده‌ها و صدور اسناد را تایید می‌کنم.")
        assertTrue(st.vm.state.value.autoClose!!.confirmed)
        save("fiscal-auto-confirm-checked-$name")
        // دکمهٔ نهایی تا تصمیم مالک (C-9 بخش ۲) فقط نامش را می‌دهد و هیچ نمی‌نویسد.
        click("بستن و ایجاد دوره جدید")
        assertEquals(listOf("AUTO_BAR", "AUTO_CLOSE_CONFIRM"), events)
        click("انصراف")
        assertNull(st.vm.state.value.autoClose)
        assertEquals(0, st.writes)
    }

    @Test fun autoConfirmDark() = autoConfirm("dark")

    @Test fun autoConfirmLight() = autoConfirm("light")

    private fun reopen(name: String) {
        val st = store(name)
        val events = mutableListOf<String>()
        show(st, events)
        st.vm.selectPeriod(2)
        compose.waitForIdle()
        click("بازگشایی مجدد سال مالی")
        assertEquals("سال مالی 1404", st.vm.state.value.reopen!!.title)
        compose.onNodeWithText("بازگشایی سال مالی بسته‌شده").assertExists()
        save("fiscal-reopen-confirm-$name")
        click("تایید بازگشایی")
        assertEquals(listOf("REOPEN", "REOPEN_CONFIRM"), events)
        click("انصراف")
        assertNull(st.vm.state.value.reopen)
        assertNotNull(st.vm.state.value.detail)
        assertEquals(0, st.writes)
    }

    @Test fun reopenDark() = reopen("dark")

    @Test fun reopenLight() = reopen("light")
}
