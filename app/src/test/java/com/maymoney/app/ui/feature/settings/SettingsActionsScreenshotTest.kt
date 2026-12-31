package com.maymoney.app.ui.feature.settings

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.settings.SettingsWriteTestStore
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * پنجره‌های نوشتنی «تنظیمات پایه» (فاز C، C-8) روی JVM (Robolectric، ۳۹۳×۸۷۳dp)، هم‌نام با مرجع‌های WebView
 * `docs/references/phaseC/settings-*` (`tools/reference-capture/screens/settings-actions.cjs`): قفل خاموش/روشن، تکرار نابرابر/ناقص،
 * «ذخیره» با تکرار نابرابر، PIN آماده با اثر انگشت، «اعلان‌ها» (روشن، خاموش، زبانهٔ «چک وام و قسط»، «۱ هفته»)، «جداسازی ارقام»
 * (پیش‌فرض و اسلش) و صفحه پس از ذخیرهٔ قفل. ViewModel و مخزن نوشتن واقعی روی `stored_values` درون‌حافظه ([SettingsWriteTestStore]).
 * تصویرها در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class SettingsActionsScreenshotTest {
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

    /** `setContent` فقط یک بار در هر آزمون مجاز است؛ هر تم با یک [SettingsWriteTestStore] تازه در همان محتوا (کلید = مخزن). */
    private val current = mutableStateOf<SettingsWriteTestStore?>(null)
    private var contentSet = false

    private fun show(theme: String?, seed: Map<String, String> = emptyMap()): SettingsWriteTestStore {
        val store = SettingsWriteTestStore(seed, theme)
        if (contentSet) {
            compose.runOnUiThread { current.value = store }
        } else {
            current.value = store
            contentSet = true
            compose.setContent {
                current.value?.let { s -> key(s) { Content(s) } }
            }
        }
        compose.waitForIdle()
        return store
    }

    @Composable
    private fun Content(store: SettingsWriteTestStore) {
        val vm = store.vm
        val state by vm.state.collectAsState()
        SettingsScreen(
            state = state,
            onBack = {},
            onAction = vm::onAction,
            securityActions = SecurityDialogActions(
                onLock = vm::securityLock, onPin = vm::securityPin, onConfirm = vm::securityConfirm, onPinEye = vm::securityPinEye,
                onConfirmEye = vm::securityConfirmEye, onBiometric = vm::securityBiometric, onSave = vm::securitySave, onClose = vm::closeDialog,
                onAutoLock = vm::securityAutoLock,
            ),
            notificationsActions = NotificationsDialogActions(
                onTab = vm::notificationsTab, onReminder = vm::reminder, onSave = vm::saveNotifications, onPickDays = vm::pickDays,
                onConfirmDays = vm::confirmDays, onClose = vm::closeDialog,
            ),
            numberFormatActions = NumberFormatDialogActions(onPick = vm::pickNumberFormat, onSave = vm::saveNumberFormat, onClose = vm::closeDialog),
        )
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private val themes = listOf("dark" to null, "light" to "light")

    private fun security(name: String, steps: (SettingsWriteTestStore) -> Unit) {
        for ((suffix, theme) in themes) {
            val store = show(theme)
            tap("قفل امنیتی")
            steps(store)
            store.vm.consumeToast()
            capture("$name-$suffix.png")
        }
    }

    @Test fun securityOff() = security("settings-security-off") { }

    @Test fun securityOn() = security("settings-security-on") { tap("فعال‌سازی قفل ورود") }

    @Test fun securityMismatch() = security("settings-security-mismatch") {
        tap("فعال‌سازی قفل ورود"); it.vm.securityPin("1234"); it.vm.securityConfirm("1235")
        compose.onNodeWithText("✕ رمزها مطابقت ندارند").assertExists()
    }

    @Test fun securityIncomplete() = security("settings-security-incomplete") {
        tap("فعال‌سازی قفل ورود"); it.vm.securityPin("1234"); it.vm.securityConfirm("12")
        compose.onNodeWithText("رمز را کامل وارد کنید").assertExists()
    }

    @Test fun securityInvalid() = security("settings-security-invalid") {
        tap("فعال‌سازی قفل ورود"); it.vm.securityPin("1234"); it.vm.securityConfirm("4321"); tap("ذخیره تنظیمات")
        assertEquals(0, it.upserts)
    }

    @Test fun securityReady() = security("settings-security-ready") {
        tap("فعال‌سازی قفل ورود"); it.vm.securityPin("1234"); it.vm.securityConfirm("1234"); tap("حسگر اثر انگشت (بیومتریک)")
        compose.onNodeWithText("بازگشایی سریع با اسکنر اثر انگشت دستگاه").assertExists()
    }

    /** B212: «قفل خودکار» فقط با قفل روشن؛ پیش‌فرض «فقط با بستن کامل برنامه»؛ انتخاب همان لحظه در `device_preferences` (نه `stored_values`). */
    @Test fun securityAutoLock() = security("settings-security-autolock") {
        compose.onNodeWithText("قفل خودکار").assertDoesNotExist()
        tap("فعال‌سازی قفل ورود")
        compose.onNodeWithText("قفل خودکار").assertExists()
        assertEquals("close", it.vm.state.value.security?.autoLockSelected)
        compose.onNodeWithText("فقط با بستن کامل برنامه").assertExists()
        compose.onNodeWithText("هر بار خروج از برنامه").assertExists()
        tap("بعد از ۵ دقیقه")
        assertEquals("5m", it.prefs["launch_lock_auto"])
        assertEquals("5m", it.vm.state.value.security?.autoLockSelected)
        assertEquals(0, it.upserts)
    }

    @Test
    fun afterSecurity() {
        for ((suffix, theme) in themes) {
            val store = show(theme)
            tap("قفل امنیتی"); tap("فعال‌سازی قفل ورود"); store.vm.securityPin("1234"); store.vm.securityConfirm("1234"); tap("ذخیره تنظیمات")
            assertNull(store.vm.state.value.security)
            assertEquals("true", store.values["hesabno:lock"])
            assertEquals("1234", store.values["hesabno:pin"])
            store.vm.consumeToast()
            compose.onNodeWithText("فعال").assertExists()
            capture("settings-after-security-$suffix.png")
        }
    }

    @Test
    fun notifications() {
        for ((suffix, theme) in themes) {
            show(theme); tap("اعلان‌ها")
            compose.onNodeWithText("21:00").assertExists()
            capture("settings-notifications-$suffix.png")
        }
    }

    @Test
    fun notificationsOff() {
        for ((suffix, theme) in themes) {
            show(theme, mapOf("hesabno:reminder" to "false")); tap("اعلان‌ها")
            capture("settings-notifications-off-$suffix.png")
        }
    }

    @Test
    fun notificationsChecks() {
        for ((suffix, theme) in themes) {
            show(theme); tap("اعلان‌ها"); tap("چک وام و قسط")
            capture("settings-notifications-checks-$suffix.png")
        }
    }

    @Test
    fun checkAlert() {
        for ((suffix, theme) in themes) {
            val store = show(theme); tap("اعلان‌ها"); tap("چک وام و قسط"); tap("۱ هفته قبل از سررسید")
            assertEquals("7", store.vm.state.value.notifications!!.choices.first { it.selected }.value)
            assertNull(store.values["hesabno:checkAlertDays"])
            capture("settings-check-alert-$suffix.png")
        }
    }

    /**
     * B154 (تفاوت عمدی، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴): ردیف و برگهٔ «جداسازی ارقام» (C-8) حذف شدند؛ لمس ردیف وجود ندارد، کنش
     * پنجره‌ای باز نمی‌کند و هیچ چیز ذخیره نمی‌شود. تصویر همان صفحهٔ سه‌ردیفه است (مرجع‌های `settings-numformat-*` منسوخ).
     */
    @Test
    fun numberFormat() {
        for ((suffix, theme) in themes) {
            val store = show(theme)
            compose.onNodeWithText("جداسازی ارقام").assertDoesNotExist()
            store.vm.onAction(SettingsAction.NUMBER_FORMAT)
            compose.waitForIdle()
            assertNull(store.vm.state.value.numberFormat)
            compose.onNodeWithText("۲۵،۰۰۰،۰۰۰ ریال").assertDoesNotExist()
            assertEquals(3, store.vm.state.value.view!!.rows.size)
            capture("settings-numformat-$suffix.png")
        }
    }

    @Test
    fun numberFormatSlash() {
        for ((suffix, theme) in themes) {
            val store = show(theme)
            store.vm.onAction(SettingsAction.NUMBER_FORMAT)
            store.vm.pickNumberFormat("slash")
            store.vm.saveNumberFormat()
            compose.waitForIdle()
            assertNull(store.vm.state.value.numberFormat)
            assertNull(store.values["hesabno:numFormat"])
            assertNull(store.vm.state.value.toast)
            compose.onNodeWithText("۲۵/۰۰۰/۰۰۰ ریال").assertDoesNotExist()
            capture("settings-numformat-slash-$suffix.png")
        }
    }
}
