package com.maymoney.app.payambank

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BankSmsJsonMapper
import com.maymoney.app.data.mapper.BankSmsPageMapper
import com.maymoney.app.data.mapper.SmsPatternJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.BankSmsRegistration
import com.maymoney.app.domain.model.ParsedSms
import com.maymoney.app.domain.model.SmsPatternDraft
import com.maymoney.app.domain.usecase.payambank.BankSmsPageRules
import com.maymoney.app.domain.usecase.payambank.BankSmsWriteRules
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * نوشتن‌های «پیامبانک هوشمند» ([BankSmsWriteRules]) در برابر **دست‌گیره‌های واقعی `zq`** (`ne`، `F`، `le`، `Pe`، `xe`، `Ce`، `ge`،
 * `Ae`، `A`) و `ou`/`_0` از `067-inline.js` (`js-payambank-write-fixtures.json`). پیام‌ها و نتیجه برابر WebView‌اند جز اصلاح‌های
 * فقط Native که این‌جا صریح آزموده می‌شوند: B87 (نمونه‌ها واقعاً بارگذاری می‌شوند)، B88 (فقط پیامک لمس‌شده) و B89 (نمونهٔ الگو
 * تکرار نمی‌شود)، و قاعدهٔ ۱۰ مالک برای حساب منطبق.
 */
class BankSmsWriteRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/payambank/js-payambank-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val inbox: List<BankSms> by lazy { smsList(fixture["inbox"]!!) }
    private val accounts by lazy {
        fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> BankSmsPageMapper.account(AccountJsonMapper.fromJson(o.jsonObject, i)) }
    }
    private val ops by lazy { fixture["ops"]!!.jsonArray.associate { it.jsonObject["name"]!!.jsonPrimitive.content to it.jsonObject } }

    private fun smsList(e: JsonElement): List<BankSms> = e.jsonArray.mapIndexed { i, o -> BankSmsJsonMapper.fromJson(o.jsonObject, i) }
    private fun result(name: String): JsonObject = ops.getValue(name)["result"]!!.jsonObject
    private fun toasts(name: String): List<String> = result(name)["toasts"]!!.jsonArray.map { it.jsonPrimitive.content }
    private fun jsInbox(name: String): List<BankSms>? = result(name)["inbox"]?.takeUnless { it is JsonNull }?.let(::smsList)
    private fun str(o: JsonObject, key: String): String? = o[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content

    @Test
    fun typeToggleChangesOnlyTheTappedMessage() {
        val js = jsInbox("type-income")!!
        val native = BankSmsWriteRules.setType(inbox, 0, "income")
        assertEquals(toasts("type-income"), listOf(native.toast))
        assertEquals(js[0].type, native.inbox!![0].type)
        // B88: WebView also flips the duplicate «sms-c» (same rawText); Native only the tapped one.
        assertEquals("income", js[4].type)
        assertEquals("expense", native.inbox!![4].type)
        assertEquals(toasts("type-expense"), listOf(BankSmsWriteRules.setType(inbox, 1, "expense").toast))
        // B88: id-less messages all match `undefined === undefined` in WebView.
        val noId = jsInbox("type-no-id")!!
        assertEquals(listOf("income", "income"), listOf(noId[2].type, noId[3].type))
        val n = BankSmsWriteRules.setType(inbox, 2, "income").inbox!!
        assertEquals(listOf("income", "income"), listOf(n[2].type, n[3].type)) // پیامک ۳ از پیش واریز بود
        assertEquals(inbox.map { it.position }, n.map { it.position })
    }

    @Test
    fun statusToggleMatchesWebViewTextsAndTouchesOneMessage() {
        val reg = BankSmsWriteRules.toggleStatus(inbox, 0, registered = false)
        assertEquals(toasts("status-to-registered"), listOf(reg.toast))
        assertEquals(true, reg.inbox!![0].isRegistered)
        assertEquals(true, jsInbox("status-to-registered")!![4].isRegistered) // B88 WebView
        assertEquals(false, reg.inbox!![4].isRegistered)
        val pending = BankSmsWriteRules.toggleStatus(inbox, 1, registered = true)
        assertEquals(toasts("status-to-pending"), listOf(pending.toast))
        assertEquals(jsInbox("status-to-pending")!![1].isRegistered, pending.inbox!![1].isRegistered)
        val noId = BankSmsWriteRules.toggleStatus(inbox, 2, registered = false).inbox!!
        assertEquals(false, jsInbox("status-no-id")!![3].isRegistered) // WebView flipped the other id-less message too
        assertEquals(true, noId[3].isRegistered)
    }

    @Test
    fun deleteAndClear() {
        val d = BankSmsWriteRules.delete(inbox, 1)
        assertEquals(toasts("delete"), listOf(d.toast))
        assertEquals(jsInbox("delete")!!.map { it.rawText }, d.inbox!!.map { it.rawText })
        assertEquals(listOf(0, 1, 2, 3), d.inbox!!.map { it.position })
        // B88: WebView `le(undefined)` returns at once; Native deletes the tapped id-less message.
        assertNull(jsInbox("delete-no-id"))
        assertTrue(toasts("delete-no-id").isEmpty())
        val n = BankSmsWriteRules.delete(inbox, 2)
        assertEquals(BankSmsWriteRules.TOAST_DELETED, n.toast)
        assertEquals(inbox.size - 1, n.inbox!!.size)
        assertTrue(n.inbox!!.none { it.rawText == "بی‌شناسه ۱" })
        val c = BankSmsWriteRules.clear()
        assertEquals(toasts("clear-yes"), listOf(c.toast))
        assertEquals(jsInbox("clear-yes"), c.inbox)
        assertNull(jsInbox("clear-no"))
        assertEquals(BankSmsWriteRules.CLEAR_CONFIRM, "آیا از پاک‌سازی تمام پیامک‌های صندوق پیامبانک اطمینان دارید؟")
    }

    @Test
    fun samplesEqualOuAndActuallyLoad() {
        val js = smsList(fixture["samples"]!!)
        assertEquals(js.map(BankSmsJsonMapper::toJson), BankSmsWriteRules.samples.map(BankSmsJsonMapper::toJson))
        // B87: an empty inbox gets the three samples; a non-empty one keeps the user's messages behind them.
        val empty = BankSmsWriteRules.loadSamples(emptyList())
        assertEquals(BankSmsWriteRules.TOAST_SAMPLES, empty.toast)
        assertEquals(listOf("sms-sample-1", "sms-sample-2", "sms-sample-3"), empty.inbox!!.map { it.id!!.text })
        val mixed = BankSmsWriteRules.loadSamples(listOf(BankSmsWriteRules.samples[1].copy(position = 0)) + inbox.map { it.copy(position = it.position + 1) })
        assertEquals(listOf("sms-sample-1", "sms-sample-3", "sms-sample-2", "sms-a"), mixed.inbox!!.take(4).map { it.id!!.text })
        assertEquals((0 until 8).toList(), mixed.inbox!!.map { it.position })
        assertNull(BankSmsWriteRules.loadSamples(BankSmsWriteRules.samples).inbox)
    }

    @Test
    fun registerOpensTheFormLikeXe() {
        val records = inbox.map(BankSmsPageMapper::record)
        listOf("register" to 0, "register-income" to 1, "register-name-vs-bankname" to 3).forEach { (name, i) ->
            val opened = result(name)["opened"]!!.jsonArray
            val r = BankSmsWriteRules.register(records[i], accounts) as BankSmsRegistration.Open
            assertEquals(name, opened[0].jsonPrimitive.content, r.type)
            val prefill = opened[1].jsonObject
            assertEquals(name, prefill["amount"]!!.jsonPrimitive.long.toString(), r.template.amount)
            assertEquals(name, str(prefill, "account"), r.template.from)
            assertEquals(name, "", r.template.to)
            assertEquals(name, "", r.template.description)
            assertEquals(name, opened[2].jsonPrimitive.content, r.key)
            assertEquals(name, i, r.position)
            assertEquals(name, toasts(name), listOf(r.toast))
        }
        val tie = BankSmsWriteRules.register(records[2], accounts)
        assertEquals(toasts("register-tie"), listOf((tie as BankSmsRegistration.NoAccount).toast))
        // Owner rule 10: the `_0` answers stay the same except on ties (all ties here have equal bankName ⇒ none).
        fixture["match"]!!.jsonArray.map { it.jsonObject }.forEach { m ->
            assertEquals(str(m, "account"), BankSmsPageRules.webViewMatchAccount(str(m, "bankName"), accounts)?.name)
            assertEquals(str(m, "account"), BankSmsPageRules.matchAccount(str(m, "bankName"), accounts)?.name)
        }
    }

    @Test
    fun prefillAmountFollowsOwnerRule() {
        assertEquals("1450000", BankSmsWriteRules.prefillAmount("1450000"))
        assertEquals("", BankSmsWriteRules.prefillAmount("0"))
        assertEquals("", BankSmsWriteRules.prefillAmount("abc"))
        assertEquals("", BankSmsWriteRules.prefillAmount(null))
        assertEquals("1450001", BankSmsWriteRules.prefillAmount("1450000.5"))
        assertEquals("200", BankSmsWriteRules.prefillAmount("-200"))
    }

    @Test
    fun markRegisteredMarksOnlyThatMessage() {
        val m = BankSmsWriteRules.markRegistered(inbox, 0, "sms-a")!!
        assertEquals(true, m[0].isRegistered)
        assertEquals(false, m[4].isRegistered)
        // moved: found by key
        val moved = BankSmsWriteRules.markRegistered(inbox, 3, "sms-c")!!
        assertEquals(true, moved[4].isRegistered)
        assertNull(BankSmsWriteRules.markRegistered(inbox, 1, "sms-b")) // already registered
        assertNull(BankSmsWriteRules.markRegistered(inbox, 0, "missing"))
    }

    private fun parsed(o: JsonObject) = ParsedSms(
        rawText = str(o, "rawText")!!, bankName = str(o, "bankName")!!, type = str(o, "type")!!, amount = o["amount"]!!.jsonPrimitive.long,
        balance = o["balance"]?.jsonPrimitive?.long, accountNumber = str(o, "accountNumber"), cardNumber = str(o, "cardNumber"),
        description = str(o, "description")!!, isCustomPattern = o["isCustomPattern"]!!.jsonPrimitive.boolean,
        matchedPatternId = str(o, "matchedPatternId"),
    )

    @Test
    fun addParsedLikeCe() {
        val p = parsed(ops.getValue("add-parsed")["parsed"]!!.jsonObject)
        val sms = BankSmsWriteRules.toSms(p, "sms-1766400000000-abc123")
        val added = BankSmsWriteRules.add(inbox, sms)
        assertEquals(toasts("add-parsed"), listOf(added.toast))
        val js = jsInbox("add-parsed")!!
        assertEquals(js.map { it.rawText }, added.inbox!!.map { it.rawText })
        val first = BankSmsJsonMapper.toJson(added.inbox!![0])
        val jsFirst = result("add-parsed")["inbox"]!!.jsonArray[0].jsonObject
        jsFirst.keys.filter { it != "id" }.forEach { k -> assertEquals(k, jsFirst[k], first[k]) }
        assertEquals(jsFirst.keys - "id", first.keys - "id")
        val dup = BankSmsWriteRules.add(inbox, sms.copy(rawText = inbox[0].rawText))
        assertEquals(toasts("add-duplicate"), listOf(dup.toast))
        assertNull(dup.inbox)
    }

    private fun draft(name: String): SmsPatternDraft {
        val f = ops.getValue(name)["form"]!!.jsonObject
        val d = SmsPatternDraft()
        return SmsPatternDraft(
            bankName = str(f, "bankName") ?: "", bankKeyword = str(f, "bankKeyword") ?: "", typeRule = str(f, "typeRule") ?: d.typeRule,
            incomeKeywords = str(f, "incomeKeywords") ?: d.incomeKeywords, expenseKeywords = str(f, "expenseKeywords") ?: d.expenseKeywords,
            amountPrefix = str(f, "amountPrefix") ?: d.amountPrefix, sampleSms = str(f, "sampleSms") ?: "",
        )
    }

    private fun patternsOf(name: String) = ops.getValue(name)["patterns"]!!.jsonArray.map { SmsPatternJsonMapper.fromJson(it.jsonObject) }

    @Test
    fun savePatternLikeGe() {
        val now = fixture["now"]!!.jsonPrimitive.long
        listOf("pattern-save", "pattern-save-sample", "pattern-save-sample-unparsed", "pattern-save-missing").forEach { name ->
            val r = BankSmsWriteRules.savePattern(draft(name), patternsOf(name), inbox, now, "sms-new")
            assertEquals(name, toasts(name), listOf(r.toast))
            val jsPatterns = result(name)["patterns"]?.takeUnless { it is JsonNull }?.jsonArray
            assertEquals(name, jsPatterns?.map { it.jsonObject }, r.patterns?.map(SmsPatternJsonMapper::toJson))
            assertEquals(name, jsInbox(name)?.map { it.rawText to it.type }, r.inbox?.map { it.rawText to it.type })
        }
        // B89: WebView adds the sample again although the inbox already has it; Native does not.
        val dup = BankSmsWriteRules.savePattern(draft("pattern-save-sample-duplicate"), patternsOf("pattern-save-sample-duplicate"), inbox, now, "sms-new")
        assertEquals(inbox.size + 1, jsInbox("pattern-save-sample-duplicate")!!.size)
        assertNull(dup.inbox)
        assertEquals(toasts("pattern-save-sample-duplicate"), listOf(dup.toast))
        assertNotEquals(null, dup.patterns)
        assertTrue(BankSmsWriteRules.keywordInvalid(draft("pattern-save-missing")))
    }

    @Test
    fun deletePatternAndFromUnknown() {
        val r = BankSmsWriteRules.deletePattern(patternsOf("pattern-delete"), 0)!!
        assertEquals(toasts("pattern-delete"), listOf(r.toast))
        assertEquals(result("pattern-delete")["patterns"]!!.jsonArray.map { it.jsonObject }, r.patterns!!.map(SmsPatternJsonMapper::toJson))
        assertEquals(toasts("pattern-from-unknown"), listOf(BankSmsWriteRules.TOAST_PATTERN_FROM_SMS))
        assertEquals("patterns", result("pattern-from-unknown")["tab"]!!.jsonPrimitive.content)
    }

    @Test
    fun legacySamplePatternsStayHidden() {
        val legacy = SmsPatternJsonMapper.fromJson(
            """[{"id":"pat-1","bankName":"بانک آینده","sampleSms":"بانک آینده\nبرداشت از حساب: ۰۲۰۴...\nمبلغ: ۲,۵۰۰,۰۰۰ ریال\nمانده: ۱۲,۴۰۰,۰۰۰ ریال"},{"id":"pat-9","bankName":"x"},5,null]""",
        )
        assertEquals(listOf("pat-9"), BankSmsWriteRules.visiblePatterns(legacy).map { it.id })
        assertEquals(emptyList<Any>(), SmsPatternJsonMapper.fromJson("{}"))
        assertEquals(emptyList<Any>(), SmsPatternJsonMapper.fromJson("bad"))
    }
}
