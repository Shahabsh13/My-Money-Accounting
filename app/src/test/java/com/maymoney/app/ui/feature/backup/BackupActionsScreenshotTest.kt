package com.maymoney.app.ui.feature.backup

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.migration.LegacySnapshot
import com.maymoney.app.data.migration.LegacySnapshotParser
import com.maymoney.app.data.migration.NativeSnapshotWriter
import com.maymoney.app.data.repository.BackupWriteRepositoryImpl
import com.maymoney.app.domain.model.BackupPageSource
import com.maymoney.app.domain.model.BackupRestoreMode
import com.maymoney.app.domain.model.CloudDriveStatus
import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.model.ExportedFileSaveSource
import com.maymoney.app.domain.repository.ExportedFilesWriteRepository
import com.maymoney.app.domain.usecase.backup.BackupWriteRules
import com.maymoney.app.domain.usecase.backup.DataHealthRules
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
 * برش پشتیبان‌گیری (نسخهٔ نصبی): تکه‌های تازهٔ پنجرهٔ «پشتیبان‌گیری و بازیابی داده‌ها» با ViewModel واقعی و تحلیل واقعی
 * [BackupWriteRepositoryImpl.preview] روی همان فایل‌های مرجع (`tools/reference-capture/screens/backup-actions.cjs` ⇒
 * `backup/backup-actions-files.json`)، هم‌نام مرجع‌های WebView در `docs/references/backup/` (تیره/روشن):
 * پنل تحلیل جایگزینی/ادغام و پایین آن با نمونه‌ها، هشدار رد فایل، پنجرهٔ PIN ریست (خالی و خطا) و دکمهٔ 205 (B152).
 * هیچ نوشتنی در این نماها انجام نمی‌شود (نویسندهٔ جعلی هر نوشتن را رد می‌کند).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class BackupActionsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val density get() = compose.activity.resources.displayMetrics.density

    private val resource = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/backup/backup-actions-files.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    private fun file(kind: String): String = resource.getValue("files").jsonObject.getValue(kind).jsonPrimitive.content

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, density, name)
    }

    /** نویسندهٔ فقط‌خواندنی: [values] کلیدهای تکی (`hesabno:lock`/`hesabno:pin`/نقطهٔ بازگشت)؛ هر نوشتن خطا. */
    private class ReadOnlyWriter(private val values: Map<String, String>) : NativeSnapshotWriter {
        override suspend fun clearAll() = error("no writes in the screenshot views")
        override suspend fun writeAll(snapshot: LegacySnapshot) = error("no writes in the screenshot views")
        override suspend fun countAll(): Map<String, Int> = emptyMap()
        override suspend fun readValue(storageKey: String): String? = values[storageKey]
        override suspend fun writeValue(storageKey: String, rawValue: String) = error("no writes in the screenshot views")
    }

    private object NoExports : ExportedFilesWriteRepository {
        override suspend fun prepend(record: ExportedFileDraft) = error("no writes")
        override suspend fun delete(position: Int): Boolean = error("no writes")
        override suspend fun clear() = error("no writes")
        override suspend fun saveSource(position: Int): ExportedFileSaveSource? = null
    }

    private fun viewModel(theme: String?, extra: Map<String, String> = emptyMap()): BackupViewModel {
        val accounts = (resource.getValue("currentAccounts") as JsonArray).toString()
        val storage = mapOf("hesabno:accounts_v5" to accounts, "hesabno:transactions" to "[]") + extra
        val repo = BackupWriteRepositoryImpl(
            read = { LegacySnapshotParser.parse(storage) },
            writer = ReadOnlyWriter(extra),
            transactionRunner = object : TransactionRunner { override suspend fun inTransaction(block: suspend () -> Unit) = block() },
            exported = NoExports,
            defaults = { emptyMap() },
            io = Dispatchers.Unconfined,
        )
        val logos = BackupTestData.logoTable
        return BackupViewModel(
            getPage = { BackupPageSource("۲۰ آذر ۱۴۰۵، ۱۴:۳۲", 39, CloudDriveStatus(false, BackupWriteRules.DRIVE_FILE, "")) },
            checkHealth = { DataHealthRules.check(BackupTestData.healthyProbes) },
            storedValues = BackupTestData.stored(theme),
            today = { BackupTestData.today },
            writes = repo,
            bankLogo = { key -> logos[key]?.let { com.maymoney.app.data.repository.BankLogoRepositoryImpl.decode(it) } },
        )
    }

    private fun show(vm: BackupViewModel, scroll: ScrollState = ScrollState(0), events: MutableList<String> = mutableListOf()) {
        compose.setContent {
            val state by vm.state.collectAsState()
            BackupScreen(
                state = state,
                onClose = {},
                scroll = scroll,
                onTab = vm::selectTab,
                onOpenReset = vm::openReset,
                onCloseReset = vm::closeReset,
                onUnwired = { events += "unwired:$it" },
                actions = BackupActionCallbacks(
                    onMode = vm::setMode,
                    onToggleSamples = vm::toggleSamples,
                    onPinInput = vm::pinInput,
                    onPinCancel = vm::pinCancel,
                    onPinSubmit = vm::pinSubmit,
                    onApply = { events += "apply" },
                    onRestoreSafety = { events += "safety" },
                ),
            )
        }
        compose.waitForIdle()
    }

    private fun suffix(theme: String?) = if (theme == "light") "light" else "dark"

    private fun bottom(scroll: ScrollState) {
        compose.runOnUiThread { runBlocking { scroll.scrollTo(scroll.maxValue) } }
        compose.waitForIdle()
    }

    private fun analysis(theme: String?, kind: String, name: String, samples: Boolean = false) {
        val vm = viewModel(theme)
        val scroll = ScrollState(0)
        val events = mutableListOf<String>()
        show(vm, scroll, events)
        vm.selectTab(BackupTab.RESTORE)
        vm.analyze(file(kind))
        compose.waitForIdle()
        val preview = vm.state.value.preview
        assertNotNull(preview)
        assertEquals(if (kind == "replace") BackupRestoreMode.REPLACE else BackupRestoreMode.MERGE, preview!!.mode)
        assertEquals(listOf("بانک سامان", "تعمیرات منزل"), preview.preview.newAccounts.map { it.name.trim() })
        compose.onNodeWithText("سپر سلامت فایل: ساختار فایل سالم و معتبر است ✓").assertExists()
        // «بازه زمانی اسناد» با برچسب تاریخ لایهٔ 105 مثل مرجع (جمعه، ۱ آبان ۱۴۰۵ تا جمعه، ۱۵ آبان ۱۴۰۵).
        assertEquals("جمعه، ۱ آبان ۱۴۰۵", preview.dateFromLabel)
        assertEquals("جمعه، ۱۵ آبان ۱۴۰۵", preview.dateToLabel)
        if (samples) {
            compose.onNodeWithText("مشاهده نمونه اسناد استخراج‌شده (۲ نمونه)").performSemanticsAction(SemanticsActions.OnClick)
            assertTrue(vm.state.value.preview!!.samplesOpen)
            // B154: جداکنندهٔ هزارگان همیشه «,» (WebView بی تنظیم «،»).
            compose.onNodeWithText("۳,۰۰۰,۰۰۰ (۱۴۰۵/۰۸/۱۵)").assertExists()
        }
        bottom(scroll)
        capture("$name-${suffix(theme)}")
        val confirm = if (kind == "replace") "تأیید و جایگزینی کامل اطلاعات" else "تأیید و ادغام اسناد در برنامه"
        compose.onNodeWithText(confirm).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("apply"), events)
    }

    @Test fun analysisReplaceDark() = analysis(null, "replace", "backup-analysis-replace")

    @Test fun analysisReplaceLight() = analysis("light", "replace", "backup-analysis-replace")

    @Test fun analysisMergeDark() = analysis(null, "merge", "backup-analysis-merge")

    @Test fun analysisMergeLight() = analysis("light", "merge", "backup-analysis-merge")

    @Test fun analysisBottomDark() = analysis(null, "merge", "backup-analysis-bottom", samples = true)

    @Test fun analysisBottomLight() = analysis("light", "merge", "backup-analysis-bottom", samples = true)

    private fun rejected(theme: String?) {
        val vm = viewModel(theme)
        show(vm)
        vm.selectTab(BackupTab.RESTORE)
        vm.analyze(file("invalid"))
        compose.waitForIdle()
        assertNull(vm.state.value.preview)
        assertEquals("نسخهٔ فایل پشتیبان پشتیبانی نمی‌شود (انتظار: نسخه 5.1).", vm.state.value.rejected)
        compose.onNodeWithText("سپر سلامت فایل: فایل انتخابی رد شد").assertExists()
        capture("backup-rejected-${suffix(theme)}")
    }

    @Test fun rejectedDark() = rejected(null)

    @Test fun rejectedLight() = rejected("light")

    private fun pin(theme: String?, error: Boolean) {
        val vm = viewModel(theme, mapOf("hesabno:lock" to "true", "hesabno:pin" to "1234"))
        val events = mutableListOf<String>()
        show(vm, events = events)
        vm.openReset()
        compose.waitForIdle()
        // مثل WebView: «ریست بدون پشتیبان» با قفل فعال پنجرهٔ PIN را روی لایهٔ ریست باز می‌کند.
        vm.requestReset(withBackup = false)
        compose.waitForIdle()
        assertNotNull(vm.state.value.pin)
        compose.onNodeWithText(BackupWriteRules.PIN_TITLE).assertExists()
        if (error) {
            vm.pinInput("9999")
            vm.pinSubmit()
            compose.waitForIdle()
            assertEquals(BackupWriteRules.PIN_WRONG, vm.state.value.pin?.error)
            assertEquals("", vm.state.value.pin?.entered)
        }
        capture((if (error) "backup-pin-error-" else "backup-pin-") + suffix(theme))
        vm.pinCancel()
        compose.waitForIdle()
        assertNull(vm.state.value.pin)
        assertTrue(vm.state.value.resetOpen)
    }

    @Test fun pinDark() = pin(null, false)

    @Test fun pinLight() = pin("light", false)

    @Test fun pinErrorDark() = pin(null, true)

    @Test fun pinErrorLight() = pin("light", true)

    private fun safety(theme: String?) {
        val vm = viewModel(theme, mapOf("hesabno:reset_safety_backup" to "{\"hesabno:accounts_v5\":\"[]\"}"))
        val events = mutableListOf<String>()
        show(vm, events = events)
        assertTrue(vm.state.value.safetyAvailable)
        compose.onNodeWithText(BackupWriteRules.SAFETY_BUTTON).assertExists()
        capture("backup-safety-${suffix(theme)}")
        compose.onNodeWithText(BackupWriteRules.SAFETY_BUTTON).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("safety"), events)
    }

    @Test fun safetyDark() = safety(null)

    @Test fun safetyLight() = safety("light")

    /** بی نقطهٔ بازگشت دکمهٔ 205 نیست (نماهای قدیمی بند ۷ بی تغییر). */
    @Test
    fun noSafetyButtonWithoutASafetyBackup() {
        val vm = viewModel(null)
        show(vm)
        compose.onNodeWithContentDescription("ریست برنامه").assertExists()
        compose.onNodeWithText(BackupWriteRules.SAFETY_BUTTON).assertDoesNotExist()
    }
}
