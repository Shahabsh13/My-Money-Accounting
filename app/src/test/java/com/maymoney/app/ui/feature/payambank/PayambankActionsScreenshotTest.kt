package com.maymoney.app.ui.feature.payambank

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertFalse
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performTouchInput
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * نماهای نوشتنی «پیامبانک هوشمند» (فاز C، C-4b) روی JVM (Robolectric، ۳۹۳×۸۷۳dp)، هم‌نام با مرجع‌های WebView
 * `docs/references/phaseC/payambank-*` (`tools/reference-capture/screens/payambank-actions.cjs`): پنجرهٔ تأیید «پاک‌سازی»، برگهٔ
 * «افزودن پیامک دستی» N31 (خالی، خوانده‌شده، ناشناخته ⇒ فرم تازهٔ الگو)، زبانهٔ «الگوهای پیامک»، فرم الگو (عادی و نامعتبر) و برگهٔ «انتخاب
 * بانک». تصویرها در `app/build/home-screenshots` (artifact `native-screenshots`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class PayambankActionsScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun capture(name: String): Bitmap {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
        return bitmap
    }

    private fun show(f: PayambankWriteTestData.Fixture) {
        val vm = f.vm
        compose.setContent {
            val state by vm.state.collectAsState()
            PayambankScreen(
                state = state,
                onBack = {},
                actions = PayambankActions(
                    onTab = vm::selectTab, onType = vm::setType, onStatus = vm::toggleStatus, onDelete = vm::delete,
                    onClear = vm::requestClear, onConfirmClear = vm::confirmClear, onDismissClear = vm::dismissClear,
                    onAnalyzerText = vm::setAnalyzerText, onClearAnalyzer = vm::clearAnalyzer, onAnalysisType = vm::setAnalysisType,
                    onPatternFromAnalyzer = vm::patternFromAnalyzer, onPatternForm = vm::setPatternFormOpen, onDraft = vm::updateDraft,
                    onBankPicker = vm::setBankPicker, onBankSearch = vm::setBankSearch, onChooseBank = vm::chooseBank,
                    onSubmitPattern = vm::submitPattern, onManual = vm::setManualOpen, onPatternText = vm::setPatternText,
                    onPatternField = vm::setPatternField, onPatternType = vm::setPatternType, onPatternDescription = vm::setPatternDescription,
                    onAddAnalysis = vm::addAnalysis,
                ),
            )
        }
        compose.waitForIdle()
    }

    private fun tap(text: String) {
        compose.onAllNodesWithText(text).let { it[0] }.performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun clearConfirm(theme: String?, suffix: String) {
        val f = PayambankWriteTestData.viewModel(theme)
        show(f)
        f.vm.requestClear()
        compose.onNodeWithText("آیا از پاک‌سازی تمام پیامک‌های صندوق پیامبانک اطمینان دارید؟").assertExists()
        val bitmap = capture("payambank-clear-confirm-$suffix.png")
        // B224: کارت وسط‌صفحه روی پردهٔ نیمه‌شفاف (نه صفحهٔ تمام‌سفید/تیره): کارت کوچک‌تر از صفحه و سربرگ زیر پرده دیده می‌شود.
        val density = compose.activity.resources.displayMetrics.density
        val card = compose.onNodeWithTag("payambank-clear-confirm").fetchSemanticsNode().boundsInRoot
        assertTrue(card.width <= 361f * density && card.height < 320f * density)
        assertTrue(card.top > 200f * density && card.bottom < (873f - 200f) * density)
        compose.onNodeWithText("حذف همهٔ پیامک‌ها").assertExists()
        val corner = bitmap.getPixel((5 * density).toInt(), (5 * density).toInt())
        assertTrue(Integer.toHexString(corner), corner != 0xFFFFFFFF.toInt())
        tap("انصراف")
        assertEquals(5, f.inbox.items.size)
    }

    @Test fun clearConfirmDark() = clearConfirm(null, "dark")

    @Test fun clearConfirmLight() = clearConfirm("light", "light")

    /** N31: برگهٔ «افزودن پیامک دستی» (به‌جای زبانهٔ «پردازش و تست پیامک»): خالی، خوانده‌شده و ناشناخته. */
    private fun analyzer(theme: String?, suffix: String) {
        val f = PayambankWriteTestData.viewModel(theme)
        show(f)
        compose.onAllNodesWithText("پردازش و تست پیامک").assertCountEquals(0)
        tap("افزودن پیامک دستی")
        compose.onNodeWithText("متن پیامک بانکی را بچسبانید؛ بقیه خودکار خوانده می‌شود.").assertExists()
        capture("payambank-manual-$suffix.png")
        f.vm.setAnalyzerText("بانک صادرات ایران\nخرید پایانه فروشگاهی\nمبلغ: ۴۵۰,۰۰۰ ریال\nمانده: ۵,۲۰۰,۰۰۰ ریال")
        compose.onNodeWithText("مانده پس از تراکنش:").assertExists()
        capture("payambank-manual-parsed-$suffix.png")
        f.vm.setAnalyzerText("بلوبانک\nانتقال کارت به کارت\nمبلغ: ۶,۵۰۰,۰۰۰ ریال")
        compose.onNodeWithText("این پیامک با الگوهای فعلی شناسایی نشد").assertExists()
        capture("payambank-manual-unknown-$suffix.png")
        assertEquals(0, f.inbox.writes)
        tap("ساخت الگو از این پیامک")
        compose.onNodeWithText("بخش‌های تشخیص‌داده‌شده").assertExists()
        capture("payambank-pattern-filled-$suffix.png")
    }

    @Test fun analyzerDark() = analyzer(null, "dark")

    @Test fun analyzerLight() = analyzer("light", "light")

    private fun patterns(theme: String?, suffix: String) {
        val f = PayambankWriteTestData.viewModel(theme, withPatterns = true)
        show(f)
        tap("الگوهای پیامک")
        compose.onNodeWithText("یادگیری الگوهای پیامک بانکی").assertExists()
        capture("payambank-patterns-$suffix.png")
        // B225: دکمهٔ «ارسال الگوی جدید» کامل (یک سطر، بی سرریز) و درون کارت؛ عنوان بلند کنار آن جا می‌گیرد/می‌شکند.
        val density = compose.activity.resources.displayMetrics.density
        val button = compose.onNodeWithTag("payambank-new-pattern").fetchSemanticsNode().boundsInRoot
        val title = compose.onNodeWithTag("payambank-patterns-title").fetchSemanticsNode().boundsInRoot
        assertTrue("button ${button.width / density}", button.width > 100f * density)
        assertTrue(button.left >= 15f * density && button.right <= (393f - 15f) * density)
        assertTrue("title and button overlap", title.right <= button.left + 0.5f || button.right <= title.left + 0.5f)
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("ارسال الگوی جدید", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(1, layouts[0].lineCount)
        assertFalse(layouts[0].hasVisualOverflow)
        // B227: در زبانهٔ الگوها هم فقط سربرگ ثابت است؛ زبانه‌ها و محتوا پیمایش می‌شوند.
        val header0 = compose.onNodeWithTag(PAYAMBANK_HEADER_TAG).fetchSemanticsNode().boundsInRoot
        val tab0 = compose.onNodeWithTag("payambank-patterns-title").fetchSemanticsNode().boundsInRoot.top
        compose.onNodeWithTag(PAYAMBANK_PATTERNS_SCROLL_TAG).performTouchInput { swipeUp() }
        compose.waitForIdle()
        capture("payambank-patterns-scrolled-$suffix.png")
        assertEquals(header0.top, compose.onNodeWithTag(PAYAMBANK_HEADER_TAG).fetchSemanticsNode().boundsInRoot.top, 0.5f)
        val range = compose.onNodeWithTag(PAYAMBANK_PATTERNS_SCROLL_TAG).fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange]
        if (range.maxValue() > 0f) assertTrue(compose.onNodeWithTag("payambank-patterns-title").fetchSemanticsNode().boundsInRoot.top < tab0 - 1f)
        compose.onNodeWithTag(PAYAMBANK_PATTERNS_SCROLL_TAG).performTouchInput { swipeDown() }
        compose.waitForIdle()
        tap("ارسال الگوی جدید")
        compose.onNodeWithText("متن پیامک را بچسبانید").assertExists()
        capture("payambank-pattern-form-$suffix.png")
        tap("ثبت و فعال‌سازی الگو")
        assertTrue(f.vm.state.value.patternForm.keywordError)
        f.vm.consumeToast()
        capture("payambank-pattern-invalid-$suffix.png")
        f.vm.setPatternText("300415873209\n1,250,000-\n1405/10/10-21:47\nمانده:6,018,440")
        compose.onNodeWithText("بخش‌های تشخیص‌داده‌شده").assertExists()
        capture("payambank-pattern-mehr-$suffix.png")
        tap("بانک را انتخاب کنید")
        compose.onNodeWithText("بازگشت — انتخاب بانک").assertExists()
        capture("payambank-pattern-banks-$suffix.png")
        assertEquals(0, f.patterns.writes)
    }

    @Test fun patternsDark() = patterns(null, "dark")

    @Test fun patternsLight() = patterns("light", "light")

    /** N31: کارت‌های «بانک‌های شناخته‌شده» (آخرین پیامک، «افزودن شماره»، «ساخت الگو از این نمونه»؛ بی پیامک ⇒ متن کم‌رنگ). */
    private fun bankCards(theme: String?, suffix: String) {
        val events = mutableListOf<String>()
        val mehr = SmsBankSettingsUi(
            bankKey = "مهر", name = "بانک قرض‌الحسنه مهر ایران", logo = null, senders = "B.QMEHRIRAN",
            learned = listOf(SmsLearnedRowUi("3209", "…۳۲۰۹", "مهر ایران شهاب")), ignoredSuffixes = emptyList(), ignored = false,
            accountsText = "۱ حساب", canAddSender = true, latestSender = "B.QMEHRIRAN", latestLabel = "۱۴۰۵/۱۰/۱۰ · ۲۱:۴۷",
            latestBody = "300415873209\n1,250,000-\n1405/10/10-21:47\nمانده:6,018,440",
        )
        val resalat = SmsBankSettingsUi(
            bankKey = "رسالت", name = "بانک قرض‌الحسنه رسالت", logo = null, senders = "RESALAT، RQBank، +98200030، ResalatBank",
            learned = emptyList(), ignoredSuffixes = emptyList(), ignored = false, accountsText = "۱ حساب", canAddSender = true,
        )
        val melli = SmsBankSettingsUi(
            bankKey = "ملی", name = "بانک ملی ایران", logo = null, senders = "BMI", learned = emptyList(), ignoredSuffixes = emptyList(),
            ignored = false, accountsText = "۱ حساب", canAddSender = true, latestSender = "BMI", latestLabel = "۱۴۰۵/۱۰/۱۱ · ۰۹:۰۵",
            latestBody = "بانک ملی ایران\nبرداشت: 1,200,000\nمانده: 5,000,000", latestRecognized = true,
        )
        compose.setContent {
            PayambankScreen(
                state = PayambankUiState(loaded = true, themeRaw = theme, tab = PayambankTab.PATTERNS, bankSettings = listOf(mehr, melli, resalat)),
                onBack = {},
                actions = PayambankActions(
                    onAddSender = { k, n -> events += "sender:$k:$n" },
                    onPatternFromLatest = { events += "latest:$it" },
                ),
            )
        }
        compose.waitForIdle()
        // B226: «آخرین پیامک پیدا‌شده» به‌طور پیش‌فرض بسته (فقط سربرگ با تاریخ و فلش)؛ کارت‌ها کوتاه‌ترند.
        compose.onAllNodesWithText("هنوز پیامکی از این بانک پیدا نشده").assertCountEquals(0)
        compose.onAllNodesWithText("300415873209", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("آخرین پیامک پیدا‌شده").assertCountEquals(3)
        // N31 (اصلاح ۲۰۲۷-۰۱-۰۱): «ساخت الگو از این نمونه» فقط برای نمونهٔ شناخته‌نشده (مهر)، نه ملی (شناخته‌شده) و نه رسالت (بی نمونه).
        compose.onAllNodesWithText("ساخت الگو از این نمونه").assertCountEquals(1)
        compose.onAllNodesWithText("افزودن شماره").assertCountEquals(3)
        capture("payambank-n31-banks-$suffix.png")
        compose.onNodeWithTag("sms-bank-latest-مهر").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("sms-bank-latest-رسالت").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText("300415873209", substring = true).assertExists()
        compose.onNodeWithText("هنوز پیامکی از این بانک پیدا نشده").assertExists()
        tap("افزودن شماره")
        compose.onNodeWithText("پیامک‌های این شماره هم به همین بانک نسبت داده می‌شود.").assertExists()
        capture("payambank-n31-banks-expanded-$suffix.png")
        tap("ساخت الگو از این نمونه")
        assertEquals(listOf("latest:مهر"), events)
    }

    @Test fun bankCardsDark() = bankCards(null, "dark")

    @Test fun bankCardsLight() = bankCards("light", "light")
}
