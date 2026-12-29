package com.maymoney.app.exports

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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.backup.BackupTestData
import com.maymoney.app.ui.feature.exported.ExportedFilesScreen
import com.maymoney.app.ui.feature.exported.ExportedFilesViewModel
import com.maymoney.app.ui.feature.transactions.TransactionToast
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * فاز C (C-9b بخش ۱): کنش‌های بایگانی «فایل‌های خروجی» با ViewModel/use case/مخزن واقعی روی `stored_values` درون‌حافظه، هم‌نام مرجع‌های
 * `docs/references/phaseC/exported-*` (`tools/reference-capture/screens/exported-actions.cjs`): حذف یک قلم، «حذف همه»، «ذخیره» (پس از
 * ذخیرهٔ موفق میزبان) با پیام سراسری، و فهرست/جدول دو رکورد تازهٔ کد واقعی `Y$`/`X$` (fixture `exports/js-export-fixtures.json`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ExportedFilesActionsScreenshotTest {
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

    private fun show(vm: ExportedFilesViewModel) {
        compose.setContent {
            val state by vm.state.collectAsState()
            Box(Modifier.fillMaxSize()) {
                ExportedFilesScreen(
                    state = state,
                    onBack = {},
                    onTab = vm::selectTab,
                    onQuery = vm::setQuery,
                    onOpenViewer = vm::openViewer,
                    onCloseViewer = vm::closeViewer,
                    onOpenClear = vm::openClear,
                    onCloseClear = vm::closeClear,
                    onSave = vm::save,
                    onDelete = vm::delete,
                    onClearAll = vm::clearAll,
                )
                // نوار پیام مرجع (۴۰۰ms پس از لمس) حدود ۰٫۶ مانده است.
                state.toast?.let { TransactionToast(it, {}, {}, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp), progress = 0.6f) }
            }
        }
        compose.waitForIdle()
    }

    private fun theme(dark: Boolean) = if (dark) null else "light"
    private fun suffix(dark: Boolean) = if (dark) "dark" else "light"

    private fun deleteDone(dark: Boolean) {
        val store = ExportedFilesWriteTestStore(theme = theme(dark))
        val vm = store.viewModel()
        show(vm)
        compose.onAllNodesWithContentDescription("حذف از بایگانی")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("فایل «صورتحساب بانک ملی (PDF)» از بایگانی خروجی‌ها حذف شد.").assertExists()
        compose.onNodeWithText("همه (۳)").assertExists()
        assertEquals(3, LegacyJson.parseToJsonElement(store.raw!!).jsonArray.size)
        capture("exported-delete-done-${suffix(dark)}")
    }

    @Test fun deleteDoneDark() = deleteDone(true)

    @Test fun deleteDoneLight() = deleteDone(false)

    private fun clearDone(dark: Boolean) {
        val store = ExportedFilesWriteTestStore(theme = theme(dark))
        val vm = store.viewModel()
        show(vm)
        compose.onNodeWithContentDescription("پاکسازی تمام فایل‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("حذف همه").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("هنوز فایل خروجی ذخیره نشده است").assertExists()
        compose.onNodeWithText("تمام فایل‌های خروجی پاک شدند.").assertExists()
        assertNull(store.raw)
        capture("exported-clear-done-${suffix(dark)}")
    }

    @Test fun clearDoneDark() = clearDone(true)

    @Test fun clearDoneLight() = clearDone(false)

    private fun saveDone(dark: Boolean) {
        val store = ExportedFilesWriteTestStore(theme = theme(dark))
        val vm = store.viewModel()
        show(vm)
        compose.onAllNodesWithText("ذخیره")[0].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals("صورتحساب_بانک ملی_1405-09-22.pdf.html", vm.state.value.saveRequest!!.filename)
        compose.runOnUiThread { vm.saveDone(true) }
        compose.waitForIdle()
        compose.onNodeWithText("فایل «صورتحساب_بانک ملی_1405-09-22.pdf.html» مجدداً دانلود شد.").assertExists()
        capture("exported-save-done-${suffix(dark)}")
    }

    @Test fun saveDoneDark() = saveDone(true)

    @Test fun saveDoneLight() = saveDone(false)

    /** همان بایگانی مرجع `exported-new`: رکوردهای `trial-pdf` و `balances-excel` (شناسهٔ exp-b) کد واقعی، سپس چهار قلم مرجع بند ۷. */
    private fun freshRaw(): String {
        val fx = LegacyJson.parseToJsonElement(
            ExportedFilesActionsScreenshotTest::class.java.getResourceAsStream("/exports/js-export-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
        fun rec(name: String) = fx["scenarios"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == name }["record"]!!.jsonObject
        val balances = JsonObject(LinkedHashMap(rec("balances-excel")).also { it["id"] = JsonPrimitive("exp-b") })
        val old = LegacyJson.parseToJsonElement(BackupTestData.exportedRaw).jsonArray
        return JsonArray(listOf(rec("trial-pdf"), balances) + old).toString()
    }

    private fun fresh(dark: Boolean) {
        val vm = ExportedFilesWriteTestStore(initial = freshRaw(), theme = theme(dark)).viewModel()
        show(vm)
        compose.onNodeWithText("همه (۶)").assertExists()
        compose.onNodeWithText("ترازنامه آزمایشی چهارستونی (PDF)").assertExists()
        capture("exported-new-${suffix(dark)}")
    }

    @Test fun freshDark() = fresh(true)

    @Test fun freshLight() = fresh(false)

    private fun freshTable(dark: Boolean) {
        val vm = ExportedFilesWriteTestStore(initial = freshRaw(), theme = theme(dark)).viewModel()
        show(vm)
        compose.onNodeWithContentDescription("فایل خروجی گزارش مانده حساب‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("نام فایل: مانده_حساب‌ها_1405-09-22.xlsx").assertExists()
        capture("exported-new-balances-table-${suffix(dark)}")
    }

    @Test fun freshTableDark() = freshTable(true)

    @Test fun freshTableLight() = freshTable(false)

    /** C-9b بخش ۲: نمایشگر رکورد PDF کد واقعی `Y$` (مرجع `exported-new-trial-html`). */
    private fun freshTrialHtml(dark: Boolean) {
        val vm = ExportedFilesWriteTestStore(initial = freshRaw(), theme = theme(dark)).viewModel()
        show(vm)
        compose.onNodeWithContentDescription("فایل خروجی ترازنامه آزمایشی چهارستونی (PDF)").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("ترازنامه آزمایشی چهارستونی (گردش و مانده)").assertExists()
        compose.onNodeWithText("گردش عملیات دوره").assertExists()
        compose.onNodeWithText("جمع کل").assertExists()
        capture("exported-new-trial-html-${suffix(dark)}")
    }

    @Test fun freshTrialHtmlDark() = freshTrialHtml(true)

    @Test fun freshTrialHtmlLight() = freshTrialHtml(false)

    /** C-9b بخش ۲: نمایشگر رکورد PDF کد واقعی `K$` (مرجع `exported-new-balances-html`). */
    private fun freshBalancesHtml(dark: Boolean) {
        val fx = LegacyJson.parseToJsonElement(
            ExportedFilesActionsScreenshotTest::class.java.getResourceAsStream("/exports/js-export-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
        val pdf = fx["scenarios"]!!.jsonArray.map { it.jsonObject }.first { it["name"]!!.jsonPrimitive.content == "balances-pdf" }["record"]!!
        val raw = JsonArray(listOf(pdf) + LegacyJson.parseToJsonElement(BackupTestData.exportedRaw).jsonArray).toString()
        val vm = ExportedFilesWriteTestStore(initial = raw, theme = theme(dark)).viewModel()
        show(vm)
        compose.onNodeWithContentDescription("فایل خروجی گزارش مانده حساب‌ها (PDF)").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("گزارش مانده تفکیکی سرفصل حساب‌ها").assertExists()
        compose.onNodeWithText("حقوق & مزایا <ماهانه>").assertExists()
        capture("exported-new-balances-html-${suffix(dark)}")
    }

    @Test fun freshBalancesHtmlDark() = freshBalancesHtml(true)

    @Test fun freshBalancesHtmlLight() = freshBalancesHtml(false)
}
