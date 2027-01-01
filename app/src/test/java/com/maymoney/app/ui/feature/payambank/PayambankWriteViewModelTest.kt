package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.data.mapper.BankSmsJsonMapper
import com.maymoney.app.domain.model.BankSmsRegistration
import com.maymoney.app.domain.usecase.payambank.BankSmsWriteRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * نوشتن‌های «پیامبانک هوشمند» از ViewModel (فاز C، C-4b): هر نوشتن فقط از [com.maymoney.app.domain.usecase.payambank.EditBankSmsUseCase]
 * (پایگاه پیش‌نمایش؛ این‌جا مخزن درون‌حافظه) و هرگز `StoredValueRepository` تنظیمات؛ متن پیام‌ها همان WebView؛ B86–B89.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PayambankWriteViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun typeStatusDeleteTouchOnlyTheTappedMessage() {
        val f = PayambankWriteTestData.viewModel()
        f.vm.setType(0, "income")
        assertEquals("income", f.inbox.items[0].type)
        assertEquals(BankSmsWriteRules.TOAST_INCOME, f.vm.state.value.toast!!.text)
        assertEquals("+", f.vm.state.value.view!!.cards[0].amountText.take(1))
        f.vm.toggleStatus(0)
        assertEquals(true, f.inbox.items[0].isRegistered)
        assertEquals(false, f.inbox.items[2].isRegistered)
        f.vm.toggleStatus(2) // شناسهٔ عددی ۳
        assertEquals(true, f.inbox.items[2].isRegistered)
        f.vm.delete(2)
        assertEquals(4, f.inbox.items.size)
        assertEquals(listOf(0, 1, 2, 3), f.inbox.items.map { it.position })
        assertEquals(0, f.stored.writes)
        assertEquals(4, f.inbox.writes)
    }

    @Test
    fun clearNeedsTheConfirmAndSamplesReallyLoad() {
        val f = PayambankWriteTestData.viewModel()
        f.vm.requestClear()
        assertTrue(f.vm.state.value.clearConfirm)
        f.vm.dismissClear()
        assertEquals(5, f.inbox.items.size)
        f.vm.requestClear()
        f.vm.confirmClear()
        assertFalse(f.vm.state.value.clearConfirm)
        assertTrue(f.inbox.items.isEmpty())
        assertEquals(BankSmsWriteRules.TOAST_CLEARED, f.vm.state.value.toast!!.text)
        // B87
        f.vm.loadSamples()
        assertEquals(listOf("sms-sample-1", "sms-sample-2", "sms-sample-3"), f.inbox.items.map { it.id!!.text })
        assertEquals("۲", f.vm.state.value.pendingText)
    }

    @Test
    fun registerOpensTheFormAndMarksOnlyAfterASave() {
        val f = PayambankWriteTestData.viewModel()
        var opened: BankSmsRegistration.Open? = null
        f.vm.register(0) { opened = it }
        // قاعدهٔ ۱۰: «ملت» (نام) و «ملت جاری» (bankName) ⇒ همان که bankName برابر دارد.
        assertEquals("ملت جاری", opened!!.template.from)
        assertEquals("expense", opened!!.type)
        assertEquals("1450000", opened!!.template.amount)
        assertEquals(BankSmsWriteRules.registerToast("بانک ملت"), f.vm.state.value.toast!!.text)
        // B86: closing without saving forgets the SMS; a later save does not mark it.
        f.vm.formClosed(saved = false)
        f.vm.formClosed(saved = true)
        assertEquals(false, f.inbox.items[0].isRegistered)
        f.vm.register(0) { opened = it }
        f.vm.formClosed(saved = true)
        assertEquals(true, f.inbox.items[0].isRegistered)
        assertEquals(false, f.inbox.items[4].isRegistered)
        // دو «سامان» با bankName برابر ⇒ هیچ.
        opened = null
        f.vm.register(4) { opened = it }
        assertNull(opened)
        assertEquals(BankSmsWriteRules.TOAST_NO_ACCOUNT, f.vm.state.value.toast!!.text)
    }

    @Test
    fun analyzerParsesAddsAndCreatesPatterns() {
        val f = PayambankWriteTestData.viewModel()
        // N31: زبانهٔ «پردازش و تست پیامک» برداشته شد؛ همان پردازشگر در برگهٔ «افزودن پیامک دستی».
        f.vm.setManualOpen(true)
        assertTrue(f.vm.state.value.manualOpen)
        f.vm.setAnalyzerText("بانک صادرات ایران\nخرید پایانه فروشگاهی\nمبلغ: ۴۵۰,۰۰۰ ریال\nمانده: ۵,۲۰۰,۰۰۰ ریال")
        val r = f.vm.state.value.analyzer.result!!
        assertEquals("بانک صادرات ایران", r.bankName)
        assertEquals("۴۵۰,۰۰۰", r.amountText)
        assertEquals("۵,۲۰۰,۰۰۰", r.balanceText)
        assertEquals("صادرات", r.accountName)
        assertTrue(r.expenseSelected)
        f.vm.setAnalysisType("income")
        assertTrue(f.vm.state.value.analyzer.result!!.incomeSelected)
        f.vm.addAnalysis()
        assertEquals(PayambankTab.INBOX, f.vm.state.value.tab)
        assertFalse("«افزودن به صندوق» closes the sheet", f.vm.state.value.manualOpen)
        assertEquals(6, f.inbox.items.size)
        assertEquals("income", f.inbox.items[0].type)
        val json = BankSmsJsonMapper.toJson(f.inbox.items[0])
        assertEquals("\"امروز\"", json["receivedAt"].toString())
        f.vm.addAnalysis()
        assertEquals(BankSmsWriteRules.TOAST_DUPLICATE, f.vm.state.value.toast!!.text)
        // registering from the analyzer marks the copy already in the inbox (same `k.id`).
        var opened: BankSmsRegistration.Open? = null
        f.vm.registerAnalysis { opened = it }
        assertEquals("صادرات", opened!!.template.from)
        f.vm.formClosed(saved = true)
        assertEquals(true, f.inbox.items[0].isRegistered)
        // unknown text ⇒ amber box ⇒ pattern form with the text
        f.vm.setAnalyzerText("بلوبانک\nانتقال کارت به کارت\nمبلغ: ۶,۵۰۰,۰۰۰ ریال")
        assertNull(f.vm.state.value.analyzer.result)
        assertTrue(f.vm.state.value.analyzer.unknown)
        f.vm.patternFromAnalyzer()
        assertEquals(PayambankTab.PATTERNS, f.vm.state.value.tab)
        assertFalse(f.vm.state.value.manualOpen)
        assertTrue(f.vm.state.value.patternForm.open)
        assertTrue(f.vm.state.value.patternForm.draft.sampleSms.startsWith("بلوبانک"))
        // N31: the new form detects the parts of the same text at once.
        assertEquals("۶,۵۰۰,۰۰۰", f.vm.state.value.patternForm.fields!!.amount)
        f.vm.paste(null)
        assertEquals(PayambankViewModel.PASTE_UNAVAILABLE, f.vm.state.value.analyzer.status)
        f.vm.paste("  ")
        assertEquals(PayambankViewModel.PASTE_EMPTY, f.vm.state.value.analyzer.status)
    }

    @Test
    fun patternFormSavesAndDeletes() {
        val f = PayambankWriteTestData.viewModel(withPatterns = true)
        assertEquals(listOf("بانک گردشگری", "بانک سینا"), f.vm.state.value.patterns.map { it.bankName })
        assertEquals("پیش‌فرض", f.vm.state.value.patterns[1].income)
        assertNotNull(f.vm.state.value.patterns[0].logo)
        f.vm.selectTab(PayambankTab.PATTERNS)
        f.vm.setPatternFormOpen(true)
        f.vm.submitPattern()
        assertTrue(f.vm.state.value.patternForm.keywordError)
        assertEquals(BankSmsWriteRules.TOAST_PATTERN_MISSING, f.vm.state.value.toast!!.text)
        assertEquals(0, f.patterns.writes)
        f.vm.setBankPicker(true)
        assertTrue(f.vm.state.value.patternForm.pickerOpen)
        f.vm.setBankSearch("ملت")
        assertEquals(listOf("بانک ملت"), f.vm.state.value.patternForm.banks.map { it.name })
        f.vm.chooseBank("بانک ملت", "ملت")
        assertFalse(f.vm.state.value.patternForm.pickerOpen)
        assertEquals("ملت", f.vm.state.value.patternForm.draft.bankKeyword)
        assertFalse(f.vm.state.value.patternForm.keywordError)
        f.vm.updateDraft { it.copy(sampleSms = "بانک ملت\nبرداشت\nمبلغ: 4000 ریال") }
        f.vm.submitPattern()
        assertEquals(3, f.patterns.items.size)
        assertEquals("pat-1766400000000", f.patterns.items[0].id)
        assertEquals("ملت", f.patterns.items[0].bankKeyword)
        assertEquals(BankSmsWriteRules.patternSavedToast("بانک ملت"), f.vm.state.value.toast!!.text)
        assertFalse(f.vm.state.value.patternForm.open)
        assertEquals(6, f.inbox.items.size)
        assertEquals("pat-1766400000000", BankSmsJsonMapper.toJson(f.inbox.items[0])["matchedPatternId"].toString().trim('"'))
        f.vm.deletePattern(0)
        assertEquals(2, f.patterns.items.size)
        assertEquals(BankSmsWriteRules.TOAST_PATTERN_DELETED, f.vm.state.value.toast!!.text)
        assertEquals(0, f.stored.writes)
    }

    /** N31: فرم تازه — چسباندن ⇒ بخش‌های تشخیص‌داده‌شده ⇒ اصلاح ⇒ الگوی ساخته از جای بخش‌ها (قالب مهر ایران). */
    @Test
    fun newPatternFormDetectsEditsAndSavesALayoutPattern() {
        val f = PayambankWriteTestData.viewModel(withPatterns = true)
        f.vm.selectTab(PayambankTab.PATTERNS)
        f.vm.setPatternFormOpen(true)
        f.vm.pastePattern(null)
        assertEquals(PayambankViewModel.PASTE_UNAVAILABLE, f.vm.state.value.toast!!.text)
        assertNull(f.vm.state.value.patternForm.fields)
        val mehr = "300415873209\n1,250,000-\n1405/10/10-21:47\nمانده:6,018,440"
        f.vm.pastePattern(mehr)
        val d = f.vm.state.value.patternForm.fields!!
        assertEquals("۱,۲۵۰,۰۰۰", d.amount)
        assertEquals("۶,۰۱۸,۴۴۰", d.balance)
        assertEquals("۳۰۰۴۱۵۸۷۳۲۰۹", d.account)
        assertEquals("expense", d.type)
        assertEquals("", d.bankName)
        // no sender and no bank name in the text ⇒ the user types the sender and picks the bank
        f.vm.setPatternField(com.maymoney.app.domain.model.SmsField.SENDER, "B.QMEHRIRAN")
        f.vm.chooseBank("بانک قرض‌الحسنه مهر ایران", "مهر ایران")
        f.vm.setPatternDescription("قسط وام")
        f.vm.submitPattern()
        assertEquals(BankSmsWriteRules.patternSavedToast("بانک قرض‌الحسنه مهر ایران"), f.vm.state.value.toast!!.text)
        val saved = f.patterns.items[0]
        assertEquals("pat-1766400000000", saved.id)
        assertTrue(saved.extraJson!!.contains("smsLayout"))
        assertFalse(f.vm.state.value.patternForm.open)
        assertNull(f.vm.state.value.patternForm.fields)
        // the sample itself went to the inbox through the new pattern (same sender)
        assertEquals("pat-1766400000000", BankSmsJsonMapper.toJson(f.inbox.items[0])["matchedPatternId"].toString().trim('"'))
        assertEquals("قسط وام", f.inbox.items[0].description)
    }

    @Test
    fun readOnlyWithoutTheUseCase() {
        val f = PayambankTestData.viewModel()
        var opened = false
        f.vm.register(0) { opened = true }
        f.vm.requestClear()
        f.vm.setType(0, "income")
        assertFalse(opened)
        assertFalse(f.vm.state.value.clearConfirm)
        assertEquals(0, f.stored.writes)
    }
}
