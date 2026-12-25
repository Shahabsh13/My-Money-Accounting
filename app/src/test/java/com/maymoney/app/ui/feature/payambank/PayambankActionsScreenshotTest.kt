package com.maymoney.app.ui.feature.payambank

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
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
 * `docs/references/phaseC/payambank-*` (`tools/reference-capture/screens/payambank-actions.cjs`): پنجرهٔ تأیید «پاک‌سازی»، زبانهٔ
 * «پردازش و تست پیامک» (خالی، حساب منطبق، بی‌حساب، ناشناخته)، زبانهٔ «الگوهای پیامک»، فرم الگو (عادی و نامعتبر) و برگهٔ «انتخاب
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
                    onSubmitPattern = vm::submitPattern,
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
        capture("payambank-clear-confirm-$suffix.png")
        tap("انصراف")
        assertEquals(5, f.inbox.items.size)
    }

    @Test fun clearConfirmDark() = clearConfirm(null, "dark")

    @Test fun clearConfirmLight() = clearConfirm("light", "light")

    private fun analyzer(theme: String?, suffix: String) {
        val f = PayambankWriteTestData.viewModel(theme)
        show(f)
        tap("پردازش و تست پیامک")
        compose.onNodeWithText("تحلیل و استخراج هوشمند پیامک بانکی").assertExists()
        capture("payambank-analyzer-$suffix.png")
        tap("پوز صادرات")
        compose.onNodeWithText("ثبت مستقیم تراکنش").assertExists()
        capture("payambank-analyzer-match-$suffix.png")
        tap("واریز ملی")
        compose.onNodeWithText("بانک ملی ایران - واریز").assertExists()
        capture("payambank-analyzer-nomatch-$suffix.png")
        tap("بلوبانک سامان")
        compose.onNodeWithText("این پیامک با الگوهای فعلی به طور دقیق شناسایی نشد").assertExists()
        capture("payambank-analyzer-unknown-$suffix.png")
        assertEquals(0, f.inbox.writes)
    }

    @Test fun analyzerDark() = analyzer(null, "dark")

    @Test fun analyzerLight() = analyzer("light", "light")

    private fun patterns(theme: String?, suffix: String) {
        val f = PayambankWriteTestData.viewModel(theme, withPatterns = true)
        show(f)
        tap("الگوهای پیامک")
        compose.onNodeWithText("یادگیری الگوهای پیامک بانکی").assertExists()
        capture("payambank-patterns-$suffix.png")
        tap("ارسال الگوی جدید")
        capture("payambank-pattern-form-$suffix.png")
        tap("ثبت و فعال‌سازی الگو")
        assertTrue(f.vm.state.value.patternForm.keywordError)
        f.vm.consumeToast()
        capture("payambank-pattern-invalid-$suffix.png")
        tap("برای انتخاب بانک اینجا کلیک کنید...")
        compose.onNodeWithText("بازگشت — انتخاب بانک").assertExists()
        capture("payambank-pattern-banks-$suffix.png")
        assertEquals(0, f.patterns.writes)
    }

    @Test fun patternsDark() = patterns(null, "dark")

    @Test fun patternsLight() = patterns("light", "light")
}
