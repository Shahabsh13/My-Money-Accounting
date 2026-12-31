package com.maymoney.app.payambank

import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.SmsAccountMatch
import com.maymoney.app.domain.model.SmsIgnoreState
import com.maymoney.app.domain.model.SmsLearnedAccount
import com.maymoney.app.domain.usecase.payambank.BankSmsParser
import com.maymoney.app.domain.usecase.payambank.SmsAccountLearning
import com.maymoney.app.domain.usecase.payambank.SmsCaptureRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** N29: پسوند حساب/کارت پیامک در قالب‌های بانک‌ها، تطبیق با آموخته‌ها/شمارهٔ حساب، و نادیده گرفتن. */
class SmsAccountLearningTest {
    private fun suffix(text: String): String? = SmsAccountLearning.suffix(text, BankSmsParser.parse(text))

    @Test
    fun suffixAcrossBankFormats() {
        assertEquals("45004", suffix("بانك ملي ايران\nبرداشت:500,000-\nحساب:45004\nمانده:23,488,359\n0705-20:46"))
        assertEquals("1234", suffix("بانک ملی ایران\nواریز: ۶٬۲۰۰٬۰۰۰ ریال\nحساب: ۱۲۳۴\nمانده: ۸۴٬۰۰۰٬۰۰۰ ریال\nشناسه پیگیری: ۸۷۶۵۴۳۲۱"))
        assertEquals("394556", suffix("حساب1848394556\nواریز31,500,000\nمانده31,894,014\n05/06/28-13:57"))
        assertEquals("186043", suffix("*بانک تجارت*\nحساب: 0177002186043\nبرداشت: 60,000 ریال\nمانده: 24,502,460 ریال\n1405/07/11\n14:15"))
        assertEquals("8080", suffix("بانک رسالت\nواریز مبلغ: ۷٬۷۰۰٬۰۰۰ ریال\nسپرده: ۸۰۸۰\nموجودی: ۱۱۰٬۰۰۰٬۰۰۰ ریال"))
        assertEquals("110204", suffix("*بانک شهر*\nسود\nواريز به:700814110204\nمبلغ:377,743ريال\nموجودي:89,371,480ريال\n1405/07/1 00:41:16"))
        assertEquals("968603", suffix("30101540968603\nمبلغ:397,500-\nمانده:81,294,045\n07/06\n14:49"))
        assertEquals("322544", suffix("300362322544\n400,000-\n1405/7/1-16:31\nمانده:2,279,556"))
        assertEquals("115456", suffix("بانک خاورمیانه\n838/000115456\n-208,000,000\n07/08\n15:58\nمانده 536,365"))
        assertEquals("421981", suffix("232.800.1442198.1\n-80,000\n06/16_19:45\nمانده: 31,516,369"))
        // کارت پوشانده‌شده ⇒ آخرین گروه رقم.
        assertEquals("1234", suffix("بانک سامان\nبرداشت مبلغ: ۳٬۰۰۰٬۰۰۰ ریال\nکارت: 6219****1234\nمانده: ۷۰٬۰۰۰٬۰۰۰ ریال"))
    }

    @Test
    fun noSuffixWhenTheSmsShowsNoNumber() {
        assertNull(suffix("بانک ملت\nواریز: ۲٬۵۰۰٬۰۰۰ ریال\nکارت: ****\nموجودی: ۴۵٬۰۰۰٬۰۰۰ ریال\nپیگیری: ۹۸۷۶۵۴۳۲"))
        assertNull(suffix("بلو\nبرداشت پول\nکاربر عزیز، 20,000,000 ریال از حساب شما پرید.\nموجودی: 77,436,726 ریال\n۱۰:۴۷\n۱۴۰۵.۰۷.۰۶"))
        assertNull(suffix("پست بانک\nاز پرداخت شما متشکریم.\nشماره تسهیلات:\n-140,053,000\n1405/04/22\n14:52\nمانده: 13,372,884 ریال"))
        assertNull(SmsAccountLearning.suffixOf("12"))
        assertNull(SmsAccountLearning.suffixOf("****"))
    }

    @Test
    fun chipLabelUsesPersianDigits() {
        assertEquals("کدوم حساب؟ (…۴۵۰۰۴)", SmsAccountLearning.chipLabel("45004"))
        assertEquals("کدوم حساب؟", SmsAccountLearning.chipLabel(null))
    }

    private fun bank(id: String, name: String, bankName: String, card: String? = null, account: String? = null) =
        BankSmsBankAccount(name, "bank", bankName, id = id, active = true, cardNumber = card, accountNumber = account)

    // مالک: سه حساب ملی، یکی مهر، یکی سامان، یکی ملت.
    private val accounts = listOf(
        bank("1", "ملی شهاب", "بانک ملی ایران"), bank("2", "ملی حقوق", "بانک ملی ایران"), bank("3", "ملی همراه", "بانک ملی ایران"),
        bank("4", "مهر", "بانک قرض‌الحسنه مهر ایران"), bank("5", "سامان", "بانک سامان"), bank("6", "ملت", "بانک ملت"),
    )

    private fun match(
        bank: String, suffix: String?, learned: List<SmsLearnedAccount> = emptyList(), ignore: SmsIgnoreState = SmsIgnoreState(),
        list: List<BankSmsBankAccount> = accounts, remembered: (String) -> String? = { null },
    ) = SmsAccountLearning.match(bank, suffix, null, list, learned, ignore, remembered)

    @Test
    fun multiAccountBankIsAmbiguousUntilLearned() {
        val m = match("بانک ملی ایران", "45004")
        assertTrue(m is SmsAccountMatch.Ambiguous)
        m as SmsAccountMatch.Ambiguous
        assertEquals("45004", m.suffix)
        assertEquals(listOf("ملی شهاب", "ملی حقوق", "ملی همراه"), m.candidates.map { it.name })
        val learned = listOf(SmsLearnedAccount(SmsCaptureRules.bankKey("بانک ملی ایران")!!, "45004", "id:2"))
        val r = match("بانک ملی ایران", "45004", learned)
        assertEquals("ملی حقوق", (r as SmsAccountMatch.Resolved).account.name)
        assertTrue(r.learned)
        // پسوند دیگر هنوز می‌پرسد.
        assertTrue(match("بانک ملی ایران", "10000", learned) is SmsAccountMatch.Ambiguous)
    }

    @Test
    fun singleAccountBankAndNumberMatchResolveWithoutAsking() {
        assertEquals("سامان", (match("بانک سامان", "1234") as SmsAccountMatch.Resolved).account.name)
        assertEquals("مهر", (match("بانک قرض‌الحسنه مهر ایران", "322544") as SmsAccountMatch.Resolved).account.name)
        val withNumbers = accounts.map { if (it.id == "3") it.copy(accountNumber = "0102345004") else it }
        assertEquals("ملی همراه", (match("بانک ملی ایران", "45004", list = withNumbers) as SmsAccountMatch.Resolved).account.name)
        // کشاورزی (حسابی ندارد) ⇒ هیچ.
        assertEquals(SmsAccountMatch.None, match("بانک کشاورزی", "8890"))
    }

    @Test
    fun noSuffixUsesTheRememberedBankAccountElseAsks() {
        val key = SmsCaptureRules.bankKey("بانک ملی ایران")!!
        assertTrue(match("بانک ملی ایران", null) is SmsAccountMatch.Ambiguous)
        val r = match("بانک ملی ایران", null, remembered = { if (it == SmsCaptureRules.bankMemoryKey(key)) "id:1" else null })
        assertEquals("ملی شهاب", (r as SmsAccountMatch.Resolved).account.name)
    }

    @Test
    fun ignoredSuffixOrBankHidesTheSms() {
        val key = SmsCaptureRules.bankKey("بانک ملی ایران")!!
        val bySuffix = SmsIgnoreState(suffixes = setOf(SmsAccountLearning.ignoreKey(key, "45004")))
        assertEquals(SmsAccountMatch.Ignored, match("بانک ملی ایران", "45004", ignore = bySuffix))
        assertTrue(match("بانک ملی ایران", "10000", ignore = bySuffix) is SmsAccountMatch.Ambiguous)
        val byBank = SmsIgnoreState(banks = setOf(key))
        assertEquals(SmsAccountMatch.Ignored, match("بانک ملی ایران", null, ignore = byBank))
        assertTrue(SmsAccountLearning.isIgnored(key, "1", byBank))
    }

    @Test
    fun learnReplacesTheSamePair() {
        val a = SmsLearnedAccount("ملی", "45004", "id:1")
        val b = SmsLearnedAccount("ملی", "45004", "id:2")
        val c = SmsLearnedAccount("ملی", "10000", "id:3")
        assertEquals(listOf(b, c), SmsAccountLearning.learn(listOf(a, c), b))
    }
}
