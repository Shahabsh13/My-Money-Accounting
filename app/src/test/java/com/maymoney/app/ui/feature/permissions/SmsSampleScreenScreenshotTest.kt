package com.maymoney.app.ui.feature.permissions

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.model.PermissionKey
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * صفحه‌های تازهٔ «دریافت پیامک بانکی با برنامهٔ بسته» (رفتار تازهٔ مالک ۲۰۲۶-۱۲-۳۰؛ مرجع WebView ندارند): «آموزش پیامک بانک» (B179) با
 * نمونه و بی نمونه در تم تیره/روشن و راهنمای HyperOS کارت «پیامک‌ها» (B180). تصویرها `sms-sample-*.png`/`permissions-sms-guide-*.png`
 * در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class SmsSampleScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun capture(name: String) {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val sample = SmsSampleUiState(
        loaded = true,
        body = "بلو\nانتقال وجه\nمقدار ۳۵۰٬۰۰۰ از حساب شما کم شد\nموجودی ۱۲,۴۰۰,۰۰۰\nزمان ۱۲:۳۰",
        sender = "BLUBANK",
        choices = listOf("۳۵۰,۰۰۰", "۱۲,۴۰۰,۰۰۰"),
        selectedChoice = 0,
        type = "expense",
        banks = listOf(SmsSampleBankUi("بلو", "بلوبانک"), SmsSampleBankUi("ملی", "بانک ملی ایران")),
        selectedBank = "بلو",
    )

    @Test
    fun sampleScreenDarkAndLight() {
        val events = mutableListOf<String>()
        val state = mutableStateOf(sample)
        compose.setContent {
            SmsSampleScreen(
                state = state.value,
                onBack = { events += "back" },
                onAmount = { events += "amount:$it" },
                onType = { events += "type:$it" },
                onBank = { events += "bank:$it" },
                onSender = { events += "sender:$it" },
                onSave = { events += "save" },
                onDismissSample = { events += "dismiss" },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("آموزش پیامک بانک").assertExists()
        compose.onNodeWithText("مبلغ کدام است؟").assertExists()
        compose.onNodeWithText("۳۵۰,۰۰۰").assertExists()
        capture("sms-sample-dark.png")
        compose.onNodeWithText("۱۲,۴۰۰,۰۰۰").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("واریز").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("بانک ملی ایران").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ذخیره").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("کنار گذاشتن نمونه").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("بازگشت").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("amount:1", "type:income", "bank:ملی", "save", "dismiss", "back"), events)
        compose.runOnUiThread { state.value = sample.copy(themeRaw = "light", message = "مبلغ و نوع تراکنش را انتخاب کنید.") }
        compose.waitForIdle()
        compose.onNodeWithText("مبلغ و نوع تراکنش را انتخاب کنید.").assertExists()
        capture("sms-sample-light.png")
    }

    @Test
    fun senderOnlyScreenHasNoSampleSections() {
        compose.setContent {
            SmsSampleScreen(state = SmsSampleUiState(loaded = true, banks = sample.banks), onBack = {})
        }
        compose.waitForIdle()
        compose.onNodeWithText(SmsSampleTexts.SENDER_ONLY_HINT).assertExists()
        compose.onNodeWithText("مبلغ کدام است؟").assertDoesNotExist()
        compose.onNodeWithText("کنار گذاشتن نمونه").assertDoesNotExist()
        capture("sms-sample-sender-dark.png")
    }

    @Test
    fun permissionsSmsGuideOnlyWhenRequested() {
        val f = PermissionsUiTestData.viewModel()
        val events = mutableListOf<String>()
        val guide = mutableStateOf(false)
        compose.setContent {
            PermissionsScreen(
                state = f.vm.state.value.copy(expanded = null),
                onBack = {},
                smsGuide = guide.value,
                onSmsAppSettings = { events += "settings" },
                onSmsSender = { events += "sender" },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText(SmsGuideText.TITLE).assertDoesNotExist()
        compose.runOnUiThread { guide.value = true }
        compose.waitForIdle()
        compose.onNodeWithText(SmsGuideText.TITLE).assertExists()
        compose.onNodeWithText(SmsGuideText.APP_SETTINGS).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText(SmsGuideText.SENDER).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("settings", "sender"), events)
        assertEquals(true, f.vm.state.value.view?.cards?.any { it.key == PermissionKey.SMS })
        capture("permissions-sms-guide-dark.png")
    }

    @Test
    fun xiaomiFamilyDetection() {
        assertEquals(true, SmsGuideText.isXiaomiFamily("Xiaomi", "POCO"))
        assertEquals(true, SmsGuideText.isXiaomiFamily("unknown", "Redmi"))
        assertEquals(false, SmsGuideText.isXiaomiFamily("samsung", "samsung"))
        assertEquals(false, SmsGuideText.isXiaomiFamily(null, null))
    }
}
