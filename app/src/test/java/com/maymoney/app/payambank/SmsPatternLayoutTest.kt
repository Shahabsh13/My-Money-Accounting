package com.maymoney.app.payambank

import com.maymoney.app.data.mapper.SmsPatternJsonMapper
import com.maymoney.app.domain.model.SmsField
import com.maymoney.app.domain.usecase.payambank.BankSmsParser
import com.maymoney.app.domain.usecase.payambank.SmsPatternLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * N31: «تشخیص خودکار» بخش‌های پیامک و ساخت الگو از جای آن‌ها ([SmsPatternLayout]) با قالب مهر ایران (`B.QMEHRIRAN`): سطر شمارهٔ حساب،
 * سطر مبلغ علامت‌دار، سطر تاریخ-ساعت و سطر «مانده:».
 */
class SmsPatternLayoutTest {
    private val mehr = "300415873209\n1,250,000-\n1405/10/10-21:47\nمانده:6,018,440"
    private val mehrName = "بانک قرض‌الحسنه مهر ایران"

    private fun slice(text: String, field: SmsField, spans: Map<SmsField, com.maymoney.app.domain.model.SmsFieldSpan>) =
        spans[field]?.let { text.substring(it.start, it.end) }

    @Test
    fun detectsEveryPartOfTheMehrFormat() {
        val d = SmsPatternLayout.detect(mehr, "B.QMEHRIRAN")
        assertEquals(mehrName, d.bankName)
        assertTrue(d.bankFromSender)
        assertEquals("B.QMEHRIRAN", d.sender)
        assertEquals("expense", d.type)
        assertEquals("1,250,000", d.amount)
        assertEquals("6,018,440", d.balance)
        assertEquals("300415873209", d.account)
        assertEquals("1405/10/10-21:47", d.date)
        assertEquals("1,250,000", slice(mehr, SmsField.AMOUNT, d.spans))
        assertEquals("-", slice(mehr, SmsField.TYPE, d.spans))
        assertEquals("6,018,440", slice(mehr, SmsField.BALANCE, d.spans))
        assertEquals("300415873209", slice(mehr, SmsField.ACCOUNT, d.spans))
        assertEquals("1405/10/10-21:47", slice(mehr, SmsField.DATE, d.spans))
        assertTrue(d.found.containsAll(listOf(SmsField.SENDER, SmsField.AMOUNT, SmsField.TYPE, SmsField.BALANCE, SmsField.ACCOUNT, SmsField.DATE)))
    }

    @Test
    fun senderComesFromTheInboxWhenNotGiven() {
        val d = SmsPatternLayout.detect(mehr, null, inboxSender = { if (it == mehr) "B.QMEHRIRAN" else null })
        assertEquals("B.QMEHRIRAN", d.sender)
        assertTrue(d.senderFromInbox)
        assertEquals(mehrName, d.bankName)
        // Persian digits are detected the same way.
        val fa = SmsPatternLayout.detect("۳۰۰۴۱۵۸۷۳۲۰۹\n۱٬۲۵۰٬۰۰۰-\n۱۴۰۵/۱۰/۱۰-۲۱:۴۷\nمانده:۶٬۰۱۸٬۴۴۰", "B.QMEHRIRAN")
        assertEquals("expense", fa.type)
        assertEquals("1,250,000", SmsPatternLayout.sameLength(fa.amount))
    }

    @Test
    fun patternFromTheMehrSampleReadsFutureSmsOfTheSameFormat() {
        val d = SmsPatternLayout.detect(mehr, "B.QMEHRIRAN")
        val p = SmsPatternLayout.build(d, "pat-1")
        assertNotNull(p)
        p!!
        assertEquals(mehrName, p.bankName)
        assertEquals("auto", p.typeRule)
        assertTrue(p.extraJson!!.contains(SmsPatternLayout.LAYOUT_KEY))
        // the sample itself
        val own = SmsPatternLayout.parse(mehr, p)!!
        assertEquals(1_250_000L, own.amount)
        assertEquals("expense", own.type)
        assertEquals(6_018_440L, own.balance)
        assertEquals("300415873209", own.accountNumber)
        // a later income sms of the same format (other amounts, other date), through the normal analyzer with the sender
        val next = "300415873209\n+4,300,000\n1405/10/12-08:05\nمانده:10,318,440"
        val r = BankSmsParser.analyze(next, listOf(p), "B.QMEHRIRAN")!!
        assertEquals("pat-1", r.matchedPatternId)
        assertEquals(4_300_000L, r.amount)
        assertEquals("income", r.type)
        assertEquals(10_318_440L, r.balance)
        assertEquals("300415873209", r.accountNumber)
        // backup round trip keeps the layout
        val back = SmsPatternJsonMapper.fromJson(SmsPatternJsonMapper.toJson(listOf(p))).single()
        assertEquals(p, back)
        assertEquals(4_300_000L, SmsPatternLayout.parse(next, back)!!.amount)
    }

    @Test
    fun editedFieldsMovesThePatternAndKeywordTypeFormats() {
        val text = "کارت*5021\nبرداشت:3,000,000\n1405/10/11-09:12\nمانده:12,450,000"
        val d = SmsPatternLayout.detect(text, null)
        assertEquals("3,000,000", d.amount)
        assertEquals("expense", d.type)
        assertEquals("*5021", d.account)
        assertEquals("12,450,000", d.balance)
        // no bank in the text: the user picks one; an unchosen bank cannot be saved
        assertNull(SmsPatternLayout.build(d, "pat-2"))
        val p = SmsPatternLayout.build(d.copy(bankName = "بانک سامان"), "pat-2")!!
        val income = SmsPatternLayout.parse("کارت*5021\nواریز:7,000,000\n1405/10/12-10:00\nمانده:19,450,000", p)!!
        assertEquals("income", income.type)
        assertEquals(7_000_000L, income.amount)
        assertEquals(19_450_000L, income.balance)
        assertEquals("*5021", income.cardNumber)
        // the user corrects the amount field to the balance number: the pattern follows the edited position
        val swapped = SmsPatternLayout.build(d.copy(bankName = "بانک سامان", amount = "12,450,000", balance = "", type = "expense"), "pat-3")!!
        assertEquals(12_450_000L, SmsPatternLayout.parse(text, swapped)!!.amount)
        // a value that is not in the text cannot become a pattern
        assertNull(SmsPatternLayout.build(d.copy(bankName = "بانک سامان", amount = "999"), "pat-4"))
    }

    @Test
    fun fixedTypeWhenTheUserOverridesTheSign() {
        val d = SmsPatternLayout.detect(mehr, "B.QMEHRIRAN").copy(type = "income", description = "قسط وام")
        val p = SmsPatternLayout.build(d, "pat-5")!!
        val r = SmsPatternLayout.parse(mehr, p)!!
        assertEquals("income", r.type)
        assertEquals("قسط وام", r.description)
    }

    @Test
    fun patternsWithoutLayoutKeepTheOldReader() {
        val legacy = com.maymoney.app.domain.model.SmsPattern(
            id = "pat-old", bankName = "بانک ملت", bankKeyword = "ملت", typeRule = "auto", incomeKeywords = "واریز", expenseKeywords = "برداشت",
            amountPrefix = "مبلغ", sampleSms = null, createdAt = "امروز",
        )
        assertNull(SmsPatternLayout.parse("بانک ملت\nبرداشت\nمبلغ: 4000 ریال", legacy))
        val r = BankSmsParser.parseCustom("بانک ملت\nبرداشت\nمبلغ: 4000 ریال", legacy)!!
        assertEquals(4000L, r.amount)
        assertEquals("expense", r.type)
    }
}
