package com.maymoney.app.payambank

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BankSmsJsonMapper
import com.maymoney.app.data.mapper.BankSmsPageMapper
import com.maymoney.app.data.mapper.SmsPatternJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.DeviceSms
import com.maymoney.app.domain.usecase.payambank.BankSmsIngestRules
import com.maymoney.app.domain.usecase.payambank.BankSmsWriteRules
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/**
 * «پیامک گوشی» ([BankSmsIngestRules]) در برابر **کد واقعی WebView** (`i$`، `__hesabnoBuildSmsNotification`/`__hesabnoSendSmsNotification`،
 * `__hesabnoSyncDeviceBankSms`، `__hesabnoOnNativeSmsFetched`/`Received`، `__hesabnoOpenSmsFromNotification` و `__hesabnoOpenAddFromSms`
 * از `067-inline.js` با 005c؛ `js-device-sms-fixtures.json` از `tools/js/native-device-sms-fixtures.cjs`). صافی `isLikelyBankSms`
 * برگردان Java است و این‌جا با نمونه‌ها آزموده می‌شود. اصلاح فقط Native: B174 (ردیف دوم فرم اعلان بی حساب منطبق خالی).
 */
class BankSmsIngestRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/payambank/js-device-sms-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val zone = ZoneId.of("Asia/Tehran")
    private val now by lazy { fixture["now"]!!.jsonPrimitive.longOrNull!! }

    private fun smsList(e: JsonElement?): List<BankSms> =
        (e as? JsonArray).orEmpty().mapIndexed { i, o -> BankSmsJsonMapper.fromJson(o.jsonObject, i) }
    private fun normalized(list: List<BankSms>): List<JsonObject> = list.map { BankSmsJsonMapper.toJson(it) }
    private fun str(o: JsonObject, key: String): String? = o[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content
    private fun items(e: JsonElement): List<DeviceSms?> = e.jsonArray.map { item ->
        (item as? JsonObject)?.let { o ->
            val body = o["body"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.takeIf { it.isString }?.content
            DeviceSms(str(o, "id"), str(o, "address"), body, o["date"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.longOrNull)
        }
    }

    @Test
    fun ingestMatchesIDollarOnEveryFixture() {
        for (c in fixture["ingest"]!!.jsonArray.map { it.jsonObject }) {
            val name = str(c, "name")!!
            val result = c["result"]!!.jsonObject
            val itemsJson = c["items"]?.takeUnless { it is JsonNull } ?: str(c, "raw")?.let { raw ->
                runCatching { LegacyJson.parseToJsonElement(raw) }.getOrNull()
            }
            val list = itemsJson?.let(::items).orEmpty() // «bad-json»: WebView `JSON.parse` می‌شکند ⇒ ۰ (Native فهرست خالی)
            val patterns = c["patterns"]!!.jsonArray.mapIndexed { i, p -> SmsPatternJsonMapper.fromJson(p.jsonObject, i) }
            val native = BankSmsIngestRules.ingest(smsList(c["inbox"]), list, BankSmsWriteRules.visiblePatterns(patterns), zone) { "<generated>" }
            assertEquals(name, result["count"]!!.jsonPrimitive.int, native.added.size)
            val jsInbox = result["inbox"]?.takeUnless { it is JsonNull }
            if (jsInbox == null) {
                assertNull(name, native.inbox)
            } else {
                assertEquals(name, normalized(smsList(jsInbox)), normalized(native.inbox!!))
            }
            // اعلان‌ها: `HnNotificationCenter.add` و `showNotificationWithTarget` برای نخستین پنج پیامک تازه (notify ⇒ نه با `false`).
            val center = result["center"]!!.jsonArray.map { it.jsonObject }
            val expected = if (c["notify"]!!.jsonPrimitive.boolean) native.added.take(BankSmsIngestRules.NOTIFY_MAX) else emptyList()
            assertEquals(name, center.map { listOf(str(it, "title"), str(it, "body"), str(it, "target")) }, expected.map {
                listOf(BankSmsIngestRules.NOTICE_TITLE, BankSmsIngestRules.noticeBody(it), BankSmsIngestRules.noticeTarget(it.id!!.text))
            })
            assertEquals(name, center.size, result["native"]!!.jsonArray.size)
        }
    }

    @Test
    fun noticeTextsAndBlankBankMatchBuildSmsNotification() {
        val cases = fixture["notifications"]!!.jsonObject["cases"]!!.jsonArray.associate { str(it.jsonObject, "name")!! to it.jsonObject }
        val blank = cases.getValue("blank-bank")["info"]!!.jsonObject
        val sms = BankSms(0, null, null, "income", 10, "  ", null, null, null, null, null, false, null, null)
        assertEquals(str(blank, "title"), BankSmsIngestRules.NOTICE_TITLE)
        assertEquals(str(blank, "body"), BankSmsIngestRules.noticeBody(sms))
        assertEquals(str(blank, "target"), BankSmsIngestRules.noticeTarget("native-sms-51"))
        assertEquals(JsonNull, cases.getValue("no-amount")["info"])
        // `_firedSmsNotifs`: دومین فرستادن همان شناسه نه صندوق دارد نه اعلان سیستمی.
        val n = fixture["notifications"]!!.jsonObject
        assertEquals(1, n["center"]!!.jsonArray.size)
        assertEquals(1, n["native"]!!.jsonArray.size)
    }

    @Test
    fun fetchToastsMatchSyncDeviceBankSms() {
        val sync = fixture["sync"]!!.jsonArray.associate { str(it.jsonObject, "name")!! to it.jsonObject }
        fun toast(name: String, set: Map<String, JsonObject> = sync) = set.getValue(name)["toasts"]!!.jsonArray.single().jsonPrimitive.content
        assertEquals(toast("new"), BankSmsIngestRules.syncToast(1))
        assertEquals(toast("already"), BankSmsIngestRules.syncToast(0))
        assertEquals(toast("empty-granted"), BankSmsIngestRules.TOAST_NONE_ON_PHONE)
        assertEquals(toast("empty-no-permission"), BankSmsIngestRules.TOAST_ASK_PERMISSION)
        val fetched = fixture["fetched"]!!.jsonArray.associate { str(it.jsonObject, "name")!! to it.jsonObject }
        assertEquals(toast("new", fetched), BankSmsIngestRules.permissionFetchedToast(1))
        assertEquals(toast("empty", fetched), BankSmsIngestRules.permissionFetchedToast(0))
        assertEquals("۱۲ پیامک بانکی جدید از گوشی دریافت شد ✓", BankSmsIngestRules.syncToast(12))
    }

    @Test
    fun receivedSmsGetsTimestampIdAndIsDeduplicatedByText() {
        val received = fixture["received"]!!.jsonObject
        val stored = smsList(fixture["stored"])
        val body = str(received["inbox"]!!.jsonArray[0].jsonObject, "rawText")!!
        val items = listOf(
            DeviceSms(BankSmsIngestRules.receivedId(now), "+98700717", body, now),
            DeviceSms(BankSmsIngestRules.receivedId(now + 1000), "+98700717", body, now + 1000),
        )
        var inbox = stored
        val added = mutableListOf<BankSms>()
        for (item in items) { // دو فراخوانی جدا مثل `__hesabnoOnNativeSmsReceived`
            val r = BankSmsIngestRules.ingest(inbox, listOf(item), emptyList(), zone) { "<generated>" }
            r.inbox?.let { inbox = it }
            added += r.added
        }
        assertEquals(normalized(smsList(received["inbox"])), normalized(inbox))
        assertEquals(received["center"]!!.jsonArray.size, added.size)
    }

    @Test
    fun receivedAtIsTheFaIrLocaleDate() {
        assertEquals("۱۴۰۴/۱۰/۹", BankSmsIngestRules.receivedAt(now, zone))
        assertEquals("۱۴۰۴/۱۰/۷", BankSmsIngestRules.receivedAt(now - 2 * 86_400_000L, zone))
        assertEquals("۱۴۰۵/۱/۱", BankSmsIngestRules.receivedAt(1774038600000L, zone)) // 2026-03-21 00:00 تهران = نوروز ۱۴۰۵
        assertEquals("۱۴۰۴/۱۲/۲۹", BankSmsIngestRules.receivedAt(1774038600000L - 1, zone))
    }

    @Test
    fun notificationOpenMatchesOpenSmsFromNotificationExceptB174() {
        val accounts = fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> BankSmsPageMapper.account(AccountJsonMapper.fromJson(o.jsonObject, i)) }
        val cases = fixture["open"]!!.jsonArray.map { it.jsonObject }
        val records = smsList(fixture["openInbox"]).map { BankSmsPageMapper.record(it) }
        for (c in cases.filter { str(it, "target")?.startsWith("<") != true }) {
            val target = str(c, "target")!!
            val record = BankSmsIngestRules.findForNotification(records, target)
            if (!c["ok"]!!.jsonPrimitive.boolean) {
                assertNull(target, record)
                continue
            }
            val opened = c["opened"]!!.jsonObject
            val tpl = opened["tpl"]!!.jsonObject
            assertEquals(target, c["pending"]!!.jsonPrimitive.content, record!!.key)
            val form = BankSmsIngestRules.notificationForm(record, accounts)
            assertEquals(target, str(opened, "type"), form.type)
            assertEquals(target, BankSmsWriteRules.prefillAmount(str(tpl, "amount")), form.template.amount)
            val jsFrom = str(tpl, "from")!!
            val unique = accounts.any { it.name == jsFrom }
            // B174: WebView puts the SMS bank name («بلوبانک»، «بانک صادرات» with two accounts) in the account row; Native leaves it empty.
            assertEquals(target, if (unique) jsFrom else "", form.template.from)
            assertEquals("", form.toast)
        }
        // `!tid`: نخستین ثبت‌نشده.
        assertEquals("71", BankSmsIngestRules.findForNotification(records, "")!!.key)
        assertEquals("native-sms-70", BankSmsIngestRules.findForNotification(records.map { it.copy(registered = true) }, "")!!.key)
    }

    @Test
    fun isLikelyBankSmsPortsTheJavaFilter() {
        assertTrue(BankSmsIngestRules.isLikelyBankSms("بانک ملت مبلغ ۱۰۰ ریال"))
        assertTrue(BankSmsIngestRules.isLikelyBankSms("خرید 12000 از فروشگاه"))
        assertTrue(BankSmsIngestRules.isLikelyBankSms("کارت ٣٤ بلو موجودی"))
        assertFalse(BankSmsIngestRules.isLikelyBankSms(null))
        assertFalse(BankSmsIngestRules.isLikelyBankSms("بانک ۱۲۳"))   // کمتر از ۱۰ نویسه
        assertFalse(BankSmsIngestRules.isLikelyBankSms("کد ورود شما 123456 است"))  // بی واژهٔ بانکی
        assertFalse(BankSmsIngestRules.isLikelyBankSms("واریز حقوق این ماه انجام شد")) // بی رقم
        assertEquals("native-sms-15", BankSmsIngestRules.inboxId("15", 99L))
        assertEquals("native-sms-99", BankSmsIngestRules.inboxId(null, 99L))
    }
}
