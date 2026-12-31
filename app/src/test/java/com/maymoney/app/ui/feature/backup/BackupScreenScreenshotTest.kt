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
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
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
 * رندر پنجرهٔ «پشتیبان‌گیری و بازیابی داده‌ها» (بند ۷-۲) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با دادهٔ مصنوعی مرجع‌ها در شش نما و دو
 * تم، هم‌نام مرجع‌های موبایل WebView در `work/ref-item7` (`backup{,-empty,-bottom,-connected,-reset,-restore}-{dark,light}.png`)؛
 * تصویرها و جای گره‌ها در `app/build/home-screenshots` (artifact `native-screenshots`). دکمه‌های نوشتنی فقط رویداد «وصل‌نشده» می‌دهند.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class BackupScreenScreenshotTest {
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

    private fun show(
        f: BackupTestData.BackupFixture,
        scroll: ScrollState = ScrollState(0),
        events: MutableList<String> = mutableListOf(),
        edit: (BackupUiState) -> BackupUiState = { it },
    ) {
        compose.setContent {
            val state by f.vm.state.collectAsState()
            BackupScreen(
                state = edit(state),
                onClose = { events += "close" },
                scroll = scroll,
                onOpenExportedFiles = { events += "exported" },
                onTab = f.vm::selectTab,
                onHealthCheck = { events += "health"; f.vm.runHealthCheck() },
                onOpenReset = { events += "reset"; f.vm.openReset() },
                onCloseReset = { events += "closeReset"; f.vm.closeReset() },
                onUnwired = { events += "unwired:$it" },
                // N20: پنل همگام‌سازی گوگل.
                actions = BackupActionCallbacks(
                    onCloudSignIn = { events += "cloud:signIn" },
                    onCloudSync = { events += "cloud:sync" },
                    onCloudSignOut = { events += "cloud:signOut" },
                    onCloudEncrypt = { events += "cloud:encrypt" },
                    onCloudRestore = { events += "cloud:restore" },
                ),
            )
        }
        compose.waitForIdle()
    }

    private fun theme(dark: Boolean) = if (dark) null else "light"
    private fun suffix(dark: Boolean) = if (dark) "dark" else "light"

    private fun main(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = BackupTestData.backup(theme(dark))
        show(f, events = events)
        compose.onNodeWithText("پشتیبان‌گیری و بازیابی داده‌ها").assertExists()
        compose.onNodeWithText("۲۰ آذر ۱۴۰۵، ۱۴:۳۲").assertExists()
        compose.onNodeWithText("۳۹ سند فعال").assertExists()
        // N20: پنل وضعیت همگام‌سازی گوگل به جای انتخابگر فایل درایو.
        compose.onNodeWithText("همگام‌سازی با حساب گوگل").assertExists()
        compose.onNodeWithText("متصل نیست").assertExists()
        val bitmap = capture("backup-${suffix(dark)}")
        if (dark) {
            assertPixel(bitmap, 130f, 30f, 0xFF181B20) // زمینهٔ سربرگ میان دکمه‌ها و عنوان (۲۰۰dp روی متن عنوان می‌افتاد)
            assertPixel(bitmap, 200f, 130f, 0xFF252A32)
        } else {
            assertPixel(bitmap, 130f, 30f, 0xFFEEF3F6)
            assertPixel(bitmap, 200f, 130f, 0xFFE1E8ED)
        }
        compose.onNodeWithText("ورود با گوگل").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("دانلود فایل پشتیبان (JSON)").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("دریافت فایل اکسل").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("فایل‌های خروجی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("بستن پشتیبان‌گیری").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("cloud:signIn", "unwired:DOWNLOAD_JSON", "unwired:DOWNLOAD_EXCEL", "exported", "close"), events)
        assertEquals(0, f.stored.writes)
    }

    @Test fun backupDark() = main(true)

    @Test fun backupLight() = main(false)

    private fun empty(dark: Boolean) {
        show(BackupTestData.backup(theme(dark), lastBackup = null))
        compose.onNodeWithText("تاکنون پشتیبان گرفته نشده است").assertExists()
        capture("backup-empty-${suffix(dark)}")
    }

    @Test fun emptyDark() = empty(true)

    @Test fun emptyLight() = empty(false)

    private fun bottom(dark: Boolean) {
        val scroll = ScrollState(0)
        val f = BackupTestData.backup(theme(dark))
        show(f, scroll)
        compose.onNodeWithContentDescription("اجرای بررسی سلامت داده‌ها").performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnUiThread { runBlocking { scroll.scrollTo(scroll.maxValue) } }
        compose.waitForIdle()
        compose.onNodeWithText("11 بخش سالم است ✓").assertExists()
        assertEquals(1, f.healthChecks())
        capture("backup-bottom-${suffix(dark)}")
    }

    @Test fun bottomDark() = bottom(true)

    @Test fun bottomLight() = bottom(false)

    private fun connected(dark: Boolean) {
        val events = mutableListOf<String>()
        // N20: حساب پیوندشده (وضعیت از CloudSyncUseCase؛ این‌جا مستقیم روی state).
        show(BackupTestData.backup(theme(dark)), events = events) {
            it.copy(
                cloudAvailable = true, cloudEmail = "owner@gmail.com", cloudLastSyncText = "آخرین همگام‌سازی: دیروز، ۲۲:۱۰",
                cloudNote = BackupViewModel.CLOUD_PENDING,
            )
        }
        compose.onNodeWithText("متصل ✓").assertExists()
        compose.onNodeWithText("owner@gmail.com").assertExists()
        compose.onNodeWithText("آخرین همگام‌سازی: دیروز، ۲۲:۱۰").assertExists()
        compose.onNodeWithText(BackupViewModel.CLOUD_PENDING).assertExists()
        capture("backup-connected-${suffix(dark)}")
        compose.onNodeWithText("همگام‌سازی الان").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("خروج از حساب").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("رمزگذاری خاموش").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("cloud:sync", "cloud:signOut", "cloud:encrypt"), events)
    }

    @Test fun connectedDark() = connected(true)

    @Test fun connectedLight() = connected(false)

    private fun reset(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = BackupTestData.backup(theme(dark))
        show(f, events = events)
        compose.onNodeWithContentDescription("ریست برنامه").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("ریست بدون پشتیبان").assertExists()
        capture("backup-reset-${suffix(dark)}")
        compose.onNodeWithText("ریست بدون پشتیبان").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("پشتیبان‌گیری و ریست برنامه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("انصراف").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("reset", "unwired:RESET_WITHOUT_BACKUP", "unwired:BACKUP_AND_RESET", "closeReset"), events)
        assertEquals(0, f.stored.writes)
    }

    @Test fun resetDark() = reset(true)

    @Test fun resetLight() = reset(false)

    private fun restore(dark: Boolean) {
        val events = mutableListOf<String>()
        val f = BackupTestData.backup(theme(dark))
        show(f, events = events)
        compose.onNodeWithText("بازیابی اطلاعات").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("انتخاب فایل پشتیبان از دستگاه").assertExists()
        capture("backup-restore-${suffix(dark)}")
        compose.onNodeWithText("فایل‌های قابل بازیابی").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ورود با گوگل").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("انتخاب فایل پشتیبان از دستگاه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("unwired:PARMIS_TOOL", "cloud:signIn", "unwired:RESTORE_FROM_DEVICE"), events)
    }

    @Test fun restoreDark() = restore(true)

    @Test fun restoreLight() = restore(false)
}
