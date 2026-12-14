package com.maymoney.app.ui.feature.exported

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.backup.BackupTestData
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * رندر «فایل‌های خروجی و بایگانی گزارش‌ها» (بند ۷-۲) روی JVM با چهار خروجی مصنوعی مرجع در شش نما و دو تم، هم‌نام مرجع‌های
 * `work/ref-item7` (`exported{,-empty,-excel,-table,-html,-clear}-{dark,light}.png`) در `app/build/home-screenshots`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ExportedFilesScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val density get() = compose.activity.resources.displayMetrics.density

    private fun capture(name: String): Bitmap {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, density, name)
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Float, yDp: Float, expected: Long) {
        val pixel = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        assertTrue(
            Integer.toHexString(pixel),
            listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((expected.toInt() shr s) and 0xFF)) <= 2 },
        )
    }

    private fun show(f: BackupTestData.ExportedFixture, events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by f.vm.state.collectAsState()
            ExportedFilesScreen(
                state = state,
                onBack = { events += "back" },
                onOpenBackup = { events += "backup" },
                onTab = f.vm::selectTab,
                onQuery = f.vm::setQuery,
                onOpenViewer = f.vm::openViewer,
                onCloseViewer = f.vm::closeViewer,
                onOpenClear = { events += "clear"; f.vm.openClear() },
                onCloseClear = f.vm::closeClear,
                onUnwired = { events += "unwired:$it" },
            )
        }
        compose.waitForIdle()
    }

    private fun theme(dark: Boolean) = if (dark) null else "light"
    private fun suffix(dark: Boolean) = if (dark) "dark" else "light"

    private fun list(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = BackupTestData.exported(theme(dark))
        show(f, events)
        compose.onNodeWithText("همه (۴)").assertExists()
        compose.onNodeWithText("اکسل (۲)").assertExists()
        compose.onNodeWithText("۴ فایل ذخیره‌شده").assertExists()
        compose.onNodeWithText("پشتیبان JSON").assertExists()
        val bitmap = capture("exported-${suffix(dark)}")
        if (dark) assertPixel(bitmap, 200f, 40f, 0xFF181B20) else assertPixel(bitmap, 200f, 40f, 0xFFEEF3F6)
        compose.onNodeWithContentDescription("پشتیبان‌گیری و بازیابی اطلاعات").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("بازگشت از فایل‌های خروجی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithContentDescription("حذف از بایگانی")[0].performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("backup", "back", "unwired:DELETE"), events)
        assertEquals(0, f.stored.writes)
    }

    @Test fun listDark() = list(true)

    @Test fun listLight() = list(false)

    private fun empty(dark: Boolean) {
        show(BackupTestData.exported(theme(dark), files = emptyList()))
        compose.onNodeWithText("هنوز فایل خروجی ذخیره نشده است").assertExists()
        capture("exported-empty-${suffix(dark)}")
    }

    @Test fun emptyDark() = empty(true)

    @Test fun emptyLight() = empty(false)

    private fun excel(dark: Boolean) {
        show(BackupTestData.exported(theme(dark)))
        compose.onNodeWithText("اکسل (۲)").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("۲ فایل ذخیره‌شده").assertExists()
        capture("exported-excel-${suffix(dark)}")
    }

    @Test fun excelDark() = excel(true)

    @Test fun excelLight() = excel(false)

    private fun table(dark: Boolean) {
        show(BackupTestData.exported(theme(dark)))
        compose.onNodeWithContentDescription("فایل خروجی صورتحساب بانک ملی").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("نام فایل: صورتحساب_بانک ملی_1405-09-22.xlsx").assertExists()
        capture("exported-table-${suffix(dark)}")
    }

    @Test fun tableDark() = table(true)

    @Test fun tableLight() = table(false)

    private fun html(dark: Boolean) {
        show(BackupTestData.exported(theme(dark)))
        compose.onNodeWithContentDescription("فایل خروجی صورتحساب بانک ملی (PDF)").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("گزارش صورتحساب تفکیکی").assertExists()
        capture("exported-html-${suffix(dark)}")
    }

    @Test fun htmlDark() = html(true)

    @Test fun htmlLight() = html(false)

    private fun clear(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = BackupTestData.exported(theme(dark))
        show(f, events)
        compose.onNodeWithContentDescription("پاکسازی تمام فایل‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("پاک‌سازی تمام فایل‌های خروجی؟").assertExists()
        capture("exported-clear-${suffix(dark)}")
        compose.onNodeWithContentDescription("حذف همه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("clear", "unwired:CLEAR_ALL"), events)
        assertEquals(0, f.stored.writes)
    }

    @Test fun clearDark() = clear(true)

    @Test fun clearLight() = clear(false)
}
