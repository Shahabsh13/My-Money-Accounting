package com.maymoney.app.payambank

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.SmsAmountChoice
import com.maymoney.app.domain.usecase.payambank.BankSmsParser
import com.maymoney.app.domain.usecase.payambank.SmsBankCatalog
import com.maymoney.app.domain.usecase.payambank.SmsCaptureRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/**
 * قاعده‌های خالص «دریافت پیامک بانکی با برنامهٔ بسته» ([SmsCaptureRules]؛ رفتار تازهٔ تأییدشدهٔ مالک ۲۰۲۶-۱۲-۳۰): **B176** صافی فقط
 * بانک‌های حساب‌دار کاربر، **B177** به خاطر سپردن بانک ⇒ حساب (و چهار رقم آخر)، **B178** قالب اعلان (رقم فارسی و «,» مثل
 * `Numbers.formatMoney`) و فرم پیش‌پر، **B179** تشخیص پیامک نامفهوم و آموزش نمونه.
 */
class SmsCaptureRulesTest {
    private val tehran = ZoneId.of("Asia/Tehran")
    private val blu1 = BankSmsBankAccount("بلوبانک - ۱۲۳۴۵۶", "bank", "بلوبانک", id = "11", active = true, cardNumber = "6219861012341234")
    private val blu2 = BankSmsBankAccount("بلوبانک (پس‌انداز)", "bank", "بلوبانک", id = "13", active = true, accountNumber = "0109876543")
    private val melliShort = BankSmsBankAccount("ملی - ۹۹۸۸", "bank", "ملی", id = "21", active = true)
    private val closed = BankSmsBankAccount("ملت قدیمی", "bank", "بانک ملت", id = "31", active = false)
    private val cash = BankSmsBankAccount("صندوق", "cash", null, id = "41")

    @Test
    fun bankKeysMatchSmsNamesWithAccountBankNamesB176() {
        assertEquals(SmsCaptureRules.bankKey("بلوبانک"), SmsCaptureRules.bankKey("بلو"))
        assertEquals(SmsCaptureRules.bankKey("بانک ملی ایران"), SmsCaptureRules.bankKey("ملی"))
        assertEquals(SmsCaptureRules.bankKey("بانک رفاه کارگران"), SmsCaptureRules.bankKey("رفاه"))
        assertEquals("ویپاد", SmsCaptureRules.bankKey("ویپاد"))
        assertNull(SmsCaptureRules.bankKey("سایر بانک‌ها"))
        assertNull(SmsCaptureRules.bankKey("بانک شتاب"))
        assertNull(SmsCaptureRules.bankKey(""))
        // هر بانک کتابخانهٔ پیامک کلیدی دارد و کلیدها یکتا هستند (هیچ دو بانکی با هم یکی گرفته نمی‌شوند).
        val keys = SmsBankCatalog.banks.map { SmsCaptureRules.bankKey(it.name) }
        assertTrue(keys.all { it != null })
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun onlyActiveBankAccountsOfTheSameBankAreDefinedB176() {
        val accounts = listOf(blu1, blu2, melliShort, closed, cash)
        assertEquals(listOf(blu1, blu2), SmsCaptureRules.definedAccounts(SmsCaptureRules.bankKey("بلوبانک")!!, accounts))
        assertEquals(listOf(melliShort), SmsCaptureRules.definedAccounts(SmsCaptureRules.bankKey("بانک ملی ایران")!!, accounts))
        assertTrue(SmsCaptureRules.definedAccounts(SmsCaptureRules.bankKey("بانک ملت")!!, accounts).isEmpty())
        assertTrue(SmsCaptureRules.definedAccounts(SmsCaptureRules.bankKey("بانک سپه")!!, accounts).isEmpty())
        assertEquals(listOf("blu", "melli"), SmsCaptureRules.sampleBanks(accounts).map { it.catalogId })
    }

    @Test
    fun accountResolutionOrderAndRememberingB177() {
        val key = SmsCaptureRules.bankKey("بلوبانک")!!
        val accounts = listOf(blu1, blu2, melliShort)
        val memory = mutableMapOf<String, String>()
        // دو حساب بلو، بی چهار رقم و بی حافظه ⇒ هیچ (کاربر انتخاب می‌کند).
        assertNull(SmsCaptureRules.resolveAccount(key, null, accounts, memory::get))
        // چهار رقم آخر کارت یا حساب یکی از دو حساب.
        assertEquals(blu1, SmsCaptureRules.resolveAccount(key, "1234", accounts, memory::get))
        assertEquals(blu2, SmsCaptureRules.resolveAccount(key, "6543", accounts, memory::get))
        // انتخاب کاربر برای بانک به خاطر سپرده می‌شود.
        SmsCaptureRules.rememberKeys(key, null).forEach { memory[it] = SmsCaptureRules.ref(blu2.id, blu2.name)!! }
        assertEquals(blu2, SmsCaptureRules.resolveAccount(key, null, accounts, memory::get))
        // چهار رقم کارت منطبق بر حافظهٔ کلی بانک مقدم است؛ حافظهٔ همان چهار رقم بر همه.
        assertEquals(blu1, SmsCaptureRules.resolveAccount(key, "1234", accounts, memory::get))
        memory[SmsCaptureRules.tailMemoryKey(key, "1234")] = "id:13"
        assertEquals(blu2, SmsCaptureRules.resolveAccount(key, "1234", accounts, memory::get))
        // تنها حساب بانک بی حافظه.
        assertEquals(melliShort, SmsCaptureRules.resolveAccount(SmsCaptureRules.bankKey("بانک ملی ایران")!!, null, accounts, memory::get))
        // مرجع حساب حذف/غیرفعال‌شده نادیده گرفته می‌شود.
        assertNull(SmsCaptureRules.findRef("id:31", listOf(closed)))
        assertEquals(listOf("bank:$key", "bank:$key#1234"), SmsCaptureRules.rememberKeys(key, "1234"))
        assertEquals("name:صندوق", SmsCaptureRules.ref(null, "صندوق"))
    }

    @Test
    fun tailUsesTheLastFourDigitsOfCardThenAccount() {
        assertEquals("1234", SmsCaptureRules.tail("6219***1234", null))
        assertEquals("۵۶۷۸".let { BankSmsParser.normalize(it) }, SmsCaptureRules.tail(null, "۰۱۲۳۴۵۶۷۸"))
        assertNull(SmsCaptureRules.tail("****", "12"))
    }

    @Test
    fun noticeTextUsesPersianDigitsAndTheAppSeparatorB178() {
        assertEquals("بلوبانک — برداشت ۱,۲۰۰,۰۰۰ ریال", SmsCaptureRules.noticeTitle("بلوبانک", "expense", 1_200_000))
        assertEquals("ملی — واریز ۶۵,۰۰۰,۰۰۰ ریال", SmsCaptureRules.noticeTitle("بانک ملی ایران", "income", 65_000_000))
        for (v in listOf(0L, 7L, 999L, 1000L, 1_200_000L, 987_654_321_012L)) {
            assertEquals(Numbers.formatMoney(v.toDouble(), "standard"), SmsCaptureRules.money(v))
        }
        assertEquals("حساب: بلوبانک - ۱۲۳۴۵۶", SmsCaptureRules.noticeBody(blu1))
        assertEquals(SmsCaptureRules.NOTICE_BODY_PICK, SmsCaptureRules.noticeBody(null))
        assertEquals("پیامک ملت خوانده نشد", SmsCaptureRules.suspiciousTitle("بانک ملت"))
    }

    @Test
    fun prefilledFormCarriesAccountAmountTypeDateTimeAndDescriptionB178() {
        val record = BankSmsRecord(
            position = 0, key = "native-sms-1767100000000", bankName = "بلوبانک", rawText = "…", type = "expense", amountText = "1200000",
            hasBalance = true, balanceText = "1", description = "بلوبانک - برداشت", receivedAt = "۱۴۰۴/۱۰/۹", registered = false,
        )
        val open = SmsCaptureRules.prefill(record, blu1, tehran)
        assertEquals("expense", open.type)
        assertEquals("1200000", open.template.amount)
        assertEquals("بلوبانک - ۱۲۳۴۵۶", open.template.from)
        assertEquals("", open.template.to)
        assertEquals("بلوبانک - برداشت", open.template.description)
        assertEquals("1404/10/09", open.template.date)
        assertEquals("16:36:40", open.template.time)
        assertEquals("native-sms-1767100000000", open.key)
        // پیامک صندوق گوشی (`_id` کوچک) ساعت ندارد؛ «امروز» تاریخ ندارد؛ بی حساب ردیف دوم خالی؛ واریز.
        val inboxRow = SmsCaptureRules.prefill(record.copy(key = "native-sms-42", receivedAt = "امروز", type = "income"), null, tehran)
        assertNull(inboxRow.template.time)
        assertNull(inboxRow.template.date)
        assertEquals("", inboxRow.template.from)
        assertEquals("income", inboxRow.type)
    }

    @Test
    fun suspiciousDetectionSkipsOtpAndTextWithoutDigitsB179() {
        assertTrue(SmsCaptureRules.looksLikeTransaction("بلو\nمقدار ۳۵۰٬۰۰۰ از حساب شما کم شد"))
        assertFalse(SmsCaptureRules.looksLikeTransaction("رمز یکبار مصرف شما ۱۲۳۴۵۶ است - بانک ملت"))
        assertFalse(SmsCaptureRules.looksLikeTransaction("بانک ملت: به روز رسانی همراه بانک"))
        assertFalse(SmsCaptureRules.looksLikeTransaction("ملت ۱۲"))
    }

    @Test
    fun amountChoicesSkipDatesAndTimes() {
        val text = "بلو\nبرداشت پول\nکاربر عزیز، 20,000,000 ریال از حساب شما پرید.\nموجودی: 77,436,726 ریال\n۱۰:۴۷\n۱۴۰۵.۰۷.۰۶ 1405/07/06"
        assertEquals(listOf(SmsAmountChoice("20000000", 20_000_000), SmsAmountChoice("77436726", 77_436_726)), SmsCaptureRules.amountChoices(text))
    }

    @Test
    fun teachBuildsACustomPatternThatReadsTheSampleB179() {
        val sample = "بلو\nانتقال وجه\nمقدار ۳۵۰٬۰۰۰ از حساب شما کم شد\nزمان ۱۲:۳۰"
        assertNull(BankSmsParser.analyze(sample, emptyList(), "BLUBANK"))
        val choice = SmsCaptureRules.amountChoices(sample).single()
        val pattern = SmsCaptureRules.teach(sample, "بلوبانک", choice, "expense", "pat-1")
        assertNotNull(pattern)
        assertEquals("مقدار", pattern!!.amountPrefix)
        assertEquals("auto", pattern.typeRule)
        assertEquals("بلو", pattern.bankKeyword)
        val parsed = BankSmsParser.analyze(sample, listOf(pattern), "BLUBANK")!!
        assertEquals(350_000L, parsed.amount)
        assertEquals("expense", parsed.type)
        // پیامک‌های قالب قدیم همان بانک هنوز درست خوانده می‌شوند.
        val old = BankSmsParser.analyze("+۴٬۵۰۰٬۲۸۰ ریال — بلو کارت **** موجودی: ۱۲۵٬۰۰۰٬۰۰۰ ریال", listOf(pattern), "BLUBANK")!!
        assertEquals(4_500_280L, old.amount)
        assertEquals("income", old.type)
        // عددی که هیچ واژه‌ای پیش از آن نیست با الگوی ساده خوانده نمی‌شود ⇒ null (پیام «الگوهای پیامک»).
        val bare = "بلو\nتراکنش جدید\n۳۵۰٬۰۰۰ واحد کسر شد"
        assertNull(SmsCaptureRules.teach(bare, "بلوبانک", SmsCaptureRules.amountChoices(bare).single(), "expense", "pat-2"))
    }

    @Test
    fun senderOverridesExtendTheCatalogForIdentify() {
        val text = "مقدار ۳۵۰,۰۰۰ برداشت شد"
        assertNull(BankSmsParser.identify(text, "+98 9000 1111"))
        val banks = SmsBankCatalog.withSenders(mapOf(SmsCaptureRules.normalizeSender("+98 9000 1111") to "blu"))
        assertEquals("blu", BankSmsParser.identify(text, "+98 9000 1111", banks)?.id)
        assertEquals(SmsBankCatalog.banks, SmsBankCatalog.withSenders(emptyMap()))
    }
}
