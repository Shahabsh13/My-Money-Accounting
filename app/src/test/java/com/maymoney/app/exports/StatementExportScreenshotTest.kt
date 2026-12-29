package com.maymoney.app.exports

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.reports.BalancesUiTestData
import com.maymoney.app.ui.feature.reports.StatementScreen
import com.maymoney.app.ui.feature.reports.StatementViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner

/**
 * فاز C (C-9b بخش ۲): دکمه‌های خروجی «گزارش صورتحساب» («کل هزینه‌ها»، دادهٔ ساختگی مرجع بند ۹) با ViewModel/use case/مخزن واقعی روی
 * `stored_values` درون‌حافظه؛ پیام بالای صفحه پس از «خروجی اکسل (Excel)» و «خروجی PDF و اشتراک‌گذاری»، هم‌نام مرجع‌های
 * `docs/references/phaseC/statement-export-{excel,pdf}-*` (`tools/reference-capture/screens/exported-actions.cjs`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class StatementExportScreenshotTest {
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
            StatementScreen(state = state, onExport = vm::exportExcel, onExportPdf = vm::exportPdf)
        }
        compose.waitForIdle()
    }

    private fun export(dark: Boolean, pdf: Boolean) {
        val store = ExportedFilesWriteTestStore(initial = null)
        val setup = BalancesUiTestData.setup(if (dark) null else "light", edit = store.edit)
        setup.statement.selectGroup("group:expense")
        show(setup.statement)
        compose.onNodeWithContentDescription(if (pdf) "خروجی PDF و اشتراک‌گذاری" else "خروجی اکسل (Excel)").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        val label = if (pdf) "PDF" else "اکسل"
        compose.onNodeWithText("خروجی $label صورتحساب «کل هزینه‌ها» در فایل‌های خروجی ذخیره و دانلود شد ✓").assertExists()
        assertNotNull(setup.statement.state.value.download)
        assertEquals(pdf, setup.statement.state.value.clipboard != null)
        assertNotNull(store.raw)
        capture("statement-export-${if (pdf) "pdf" else "excel"}-${if (dark) "dark" else "light"}")
    }

    @Test fun excelDark() = export(true, false)

    @Test fun excelLight() = export(false, false)

    @Test fun pdfDark() = export(true, true)

    @Test fun pdfLight() = export(false, true)
}
