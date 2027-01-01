package com.maymoney.app.ui.feature.permissions

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import com.maymoney.app.domain.model.SmsReceiveLogEntry
import com.maymoney.app.domain.model.SmsReceivePath
import com.maymoney.app.domain.model.SmsReceiveResult
import com.maymoney.app.domain.usecase.settings.GetPermissionsPageUseCase
import com.maymoney.app.domain.usecase.payambank.SmsReceiveLogRules
import com.maymoney.app.settings.SettingsTestData
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.settings.SettingsUiTestData
import java.io.File
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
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
 * B233: ردیف بازشوی «گزارش دریافت پیامک» زیر راهنمای پیامک کارت «پیامک‌ها» («مدیریت دسترسی‌ها»)، هم‌سبک همان کارت‌ها، تیره و روشن:
 * بسته، باز با رویدادها (اعلان/دیر/تکراری) و خالی. تصویرها `permissions-sms-log-*.png` در `build/home-screenshots`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class SmsReceiveLogScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val tehran = ZoneId.of("Asia/Tehran")
    private val t0 = 1798821960000L // ۱۴۰۵/۱۰/۱۱ ساعت ۲۰:۱۶ تهران

    private val sample = listOf(
        SmsReceiveLogEntry(t0, SmsReceivePath.RECEIVER, false, true, true, SmsReceiveResult.NOTIFIED, "بانک ملت", SmsReceiveLogRules.REASON_QUICK_THEN_FULL),
        SmsReceiveLogEntry(t0 - 3_600_000, SmsReceivePath.APP_OPEN_SCAN, false, true, true, SmsReceiveResult.NOTIFIED, "بانک ملی ایران"),
        SmsReceiveLogEntry(t0 - 3_660_000, SmsReceivePath.RECEIVER, true, true, true, SmsReceiveResult.TIMEOUT, "بانک ملی ایران", SmsReceiveLogRules.REASON_QUICK_KEPT),
        SmsReceiveLogEntry(t0 - 7_200_000, SmsReceivePath.RECEIVER, true, false, false, SmsReceiveResult.IGNORED, null, "پیامک بانکی نیست"),
    )

    private fun viewModel(theme: String?, entries: List<SmsReceiveLogEntry>): PermissionsViewModel {
        val (repo, _) = SettingsTestData.uiRepository(emptyMap())
        val stored = SettingsUiTestData.Stored(if (theme != null) mutableMapOf("hesabno:theme" to theme) else mutableMapOf())
        val device = SettingsTestData.Device(PermissionsUiTestData.all)
        return PermissionsViewModel(GetPermissionsPageUseCase(repo, device), stored, smsLog = { entries }, zone = { tehran })
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
    }

    private fun show(vm: PermissionsViewModel) {
        compose.setContent {
            val state by vm.state.collectAsState()
            PermissionsScreen(state = state, onBack = {}, onToggleSmsLog = vm::toggleSmsLog)
        }
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performScrollToNode(hasTestTag(SMS_RECEIVE_LOG_TAG))
        compose.waitForIdle()
    }

    private fun logCase(theme: String?) {
        val suffix = if (theme == "light") "light" else "dark"
        val vm = viewModel(theme, sample)
        show(vm)
        compose.onNodeWithText(SmsReceiveLogRules.TITLE).assertIsDisplayed()
        compose.onNodeWithText("(۴)").assertExists()
        assertFalse(vm.state.value.smsLog!!.open)
        compose.onNodeWithText("دیر شد").assertDoesNotExist()
        capture("permissions-sms-log-closed-$suffix.png")
        compose.onNodeWithTag(SMS_RECEIVE_LOG_TAG).performClickOnHeader()
        assertTrue(vm.state.value.smsLog!!.open)
        compose.onNode(hasScrollAction()).performScrollToNode(androidx.compose.ui.test.hasText("دیر شد"))
        compose.onNodeWithText("۱۴۰۵/۱۰/۱۱ · ۲۰:۱۶:۰۰").assertExists()
        compose.onNodeWithText("دیر شد").assertIsDisplayed()
        compose.onNodeWithText("گیرندهٔ پیامک · برنامه بسته بود · بانک ملی ایران · مبلغ خوانده شد · " + SmsReceiveLogRules.REASON_QUICK_KEPT).assertExists()
        capture("permissions-sms-log-open-$suffix.png")
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.performClickOnHeader() {
        compose.onNodeWithText(SmsReceiveLogRules.TITLE).performClick()
        compose.waitForIdle()
    }

    @Test fun logDark() = logCase(null)

    @Test fun logLight() = logCase("light")

    @Test
    fun emptyLogShowsTheHintAndNoLogMeansNoRow() {
        val vm = viewModel(null, emptyList())
        show(vm)
        compose.onNodeWithText(SmsReceiveLogRules.TITLE).performClick()
        compose.waitForIdle()
        compose.onNodeWithText(SmsReceiveLogRules.EMPTY).assertExists()
        capture("permissions-sms-log-empty-dark.png")
        val (repo, _) = SettingsTestData.uiRepository(emptyMap())
        val plain = PermissionsViewModel(GetPermissionsPageUseCase(repo, SettingsTestData.Device(PermissionsUiTestData.all)), SettingsUiTestData.Stored(mutableMapOf()))
        assertNull(plain.state.value.smsLog)
    }
}
