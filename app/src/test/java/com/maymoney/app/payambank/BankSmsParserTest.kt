package com.maymoney.app.payambank

import com.maymoney.app.data.mapper.SmsPatternJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.usecase.payambank.BankSmsParser
import com.maymoney.app.domain.usecase.payambank.SmsBankCatalog
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * پردازشگر پیامک بانکی Native ([BankSmsParser]) در برابر **کد واقعی WebView**: `js-payambank-write-fixtures.json` با
 * `tools/js/native-payambank-write-fixtures.cjs` از `bank-sms-samples.js`، `005c-bank-sms-library.js` و `T1` (`067-inline.js`) ساخته
 * شده است: همهٔ نمونه‌های کتابخانه، چهار «نمونهٔ آماده» زبانهٔ تحلیل، حالت‌های مرزی (رمز یکبار مصرف، تومان، علامت +/-، اعشار، صفر،
 * مانده پیش از حساب، ارقام عربی، شکل‌های ملت/پاسارگاد، فرستنده) و الگوهای سفارشی.
 */
class BankSmsParserTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/payambank/js-payambank-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    private fun str(o: JsonObject, key: String): String? = o[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content

    @Test
    fun catalogMatchesTheWebViewLibrary() {
        val banks = fixture["banks"]!!.jsonArray.map { it.jsonObject }
        assertEquals(banks.size, SmsBankCatalog.banks.size)
        banks.zip(SmsBankCatalog.banks).forEach { (js, kt) ->
            assertEquals(str(js, "id"), kt.id)
            assertEquals(str(js, "name"), kt.name)
            assertEquals(js["keywords"]!!.jsonArray.map { it.jsonPrimitive.content }, kt.keywords)
            assertEquals(js["senders"]!!.jsonArray.map { it.jsonPrimitive.content }, kt.senders)
        }
        assertEquals(fixture["names"]!!.jsonArray.map { it.jsonPrimitive.content }, SmsBankCatalog.names)
    }

    @Test
    fun normalizeMatchesTheLibrary() {
        fixture["normalize"]!!.jsonArray.map { it.jsonObject }.forEach { c ->
            assertEquals(str(c, "output"), BankSmsParser.normalize(str(c, "input")))
        }
    }

    @Test
    fun everyParseCaseMatchesT1() {
        val cases = fixture["parse"]!!.jsonArray.map { it.jsonObject }
        assertTrue(cases.size > 60)
        cases.forEach { c ->
            val name = str(c, "name")
            val patterns = c["patterns"]!!.jsonArray.map { SmsPatternJsonMapper.fromJson(it.jsonObject) }
            val actual = BankSmsParser.analyze(str(c, "text")!!, patterns, str(c, "sender"))
            val expected = c["result"]?.takeUnless { it is JsonNull }?.jsonObject
            if (expected == null) {
                assertNull(name, actual)
                return@forEach
            }
            requireNotNull(actual) { "$name: Native returned null" }
            assertEquals(name, str(expected, "rawText"), actual.rawText)
            assertEquals(name, str(expected, "bankName"), actual.bankName)
            assertEquals(name, str(expected, "type"), actual.type)
            assertEquals(name, expected["amount"]!!.jsonPrimitive.long, actual.amount)
            assertEquals(name, expected["balance"]?.jsonPrimitive?.long, actual.balance)
            assertEquals(name, str(expected, "accountNumber"), actual.accountNumber)
            assertEquals(name, str(expected, "cardNumber"), actual.cardNumber)
            assertEquals(name, str(expected, "description"), actual.description)
            assertEquals(name, expected["isCustomPattern"]!!.jsonPrimitive.boolean, actual.isCustomPattern)
            assertEquals(name, str(expected, "matchedPatternId"), actual.matchedPatternId)
            assertEquals(name, "امروز", str(expected, "receivedAt"))
            assertEquals(name, false, expected["isRegistered"]!!.jsonPrimitive.boolean)
        }
    }
}
