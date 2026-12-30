package com.maymoney.app.ui.feature.reports

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollTo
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
 * B158 (گزارش گوشی مالک ۲۰۲۶-۱۲-۳۰): برگهٔ «انتخاب حساب یا سرفصل جهت صورتحساب» = انتخابگر مشترک `Mr`، تمام‌صفحه (۸۷۳dp)،
 * با فهرست اسکرول‌شونده و لمس‌های واقعی (ردیف «کل <گروه>»، زبانه، ردیف حساب) که انتخاب را اعمال و برگه را می‌بندند. عکس‌ها هم‌نام
 * مرجع‌های `reports-statement-picker{,-group}-{dark,light}` (`tools/reference-capture/screens/reports-advanced.cjs`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class StatementPickerScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val density get() = compose.activity.resources.displayMetrics.density

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, density, name)
    }

    private fun show(vm: StatementViewModel) {
        compose.setContent {
            val state by vm.state.collectAsState()
            StatementScreen(
                state = state,
                onOpenPicker = vm::openPicker,
                onClosePicker = vm::closePicker,
                onPickerGroup = vm::pickerGroup,
                onPickerSearch = vm::pickerSearch,
                onPickerToggle = vm::pickerToggle,
                onPickerChoose = vm::pickerChoose,
                onPickerSelectGroup = vm::pickerSelectGroup,
                onGroup = vm::selectGroup,
            )
        }
        compose.waitForIdle()
    }

    private fun inPicker(text: String) = compose.onNode(hasText(text, substring = false) and hasAnyAncestor(hasTestTag("statement-picker")))

    private fun suffix(dark: Boolean) = if (dark) "dark" else "light"

    private fun picker(dark: Boolean) {
        val setup = BalancesUiTestData.setup(if (dark) null else "light")
        val vm = setup.statement
        show(vm)
        compose.onNodeWithText("مشاهده و انتخاب از ساختار کامل", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        // تمام‌صفحه: برگه همهٔ ارتفاع پنجره را می‌گیرد (پیش‌تر heightIn(max = 640) و پایین‌چین).
        val bounds = compose.onNodeWithTag("statement-picker").fetchSemanticsNode().boundsInRoot
        assertEquals(873f * density, bounds.height, 2f)
        assertEquals(0f, bounds.top, 1f)
        assertEquals("expense", vm.state.value.picker!!.group)
        capture("reports-statement-picker-${suffix(dark)}")
        // فهرست اسکرول می‌شود: آخرین سرفصل هزینه با اسکرول در دسترس است.
        val last = vm.state.value.picker!!.sheet.parents.last().item.name
        inPicker(last).performScrollTo().assertExists()
        // لمس ردیف «کل هزینه‌ها» ⇒ انتخاب گروهی و بستن برگه.
        compose.onNodeWithTag("statement-picker-group").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertNull(vm.state.value.picker)
        assertEquals("کل هزینه‌ها", vm.state.value.head!!.name)
        // دوباره باز ⇒ ردیف گروه بنفش (انتخاب‌شده).
        vm.openPicker()
        compose.waitForIdle()
        assertTrue(vm.state.value.picker!!.groupSelected)
        capture("reports-statement-picker-group-${suffix(dark)}")
        // زبانهٔ «بانک‌ها» و لمس یک حساب بانکی ⇒ صورتحساب همان حساب.
        inPicker("بانک‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals("bank", vm.state.value.picker!!.group)
        val bank = vm.state.value.picker!!.sheet.flat.first().name
        inPicker(bank).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertNull(vm.state.value.picker)
        assertEquals(bank, vm.state.value.head!!.name)
        assertEquals(0, setup.stored.writes)
    }

    @Test fun pickerDark() = picker(true)

    @Test fun pickerLight() = picker(false)
}
