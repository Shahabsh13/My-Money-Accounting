package com.maymoney.app.payambank

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BankSmsJsonMapper
import com.maymoney.app.data.mapper.BankSmsPageMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.domain.model.BankSmsPageSource
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.repository.BankSmsPageRepository
import com.maymoney.app.domain.usecase.payambank.BankSmsPageRules
import com.maymoney.app.domain.usecase.payambank.GetBankSmsPageUseCase
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد صندوق «پیامبانک هوشمند» (۵l-1) در برابر مرجع WebView (`payambank/payambank-reference.json`: `zq` + 105/238/240
 * در Chromium ۳۹۳×۸۷۳، امروز ۱۴۰۵/۰۹/۲۰): پنج پیامک (برداشت ثبت‌نشده با متن چندخطی، واریز ثبت‌شده با حساب منطبق یکتا،
 * «بانک شتاب» بی‌تاریخ و بی‌مانده، `balance: null` با تاریخ کامل، نوع ناشناخته `transfer`)، فیلترها و جست‌وجو؛ نمای خالی.
 */
class BankSmsPageRulesTest {
    private val fixture: JsonObject = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/payambank/payambank-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject
    private val today = fixture["today"]!!.jsonPrimitive.content
    private val accounts: List<BankSmsBankAccount> = fixture["accounts"]!!.jsonArray
        .mapIndexed { i, o -> BankSmsPageMapper.account(AccountJsonMapper.fromJson(o.jsonObject, i)) }

    private fun inbox(view: String): List<BankSmsRecord> = fixture[view]!!.jsonObject["inbox"]!!.jsonArray
        .mapIndexed { i, o -> BankSmsPageMapper.record(BankSmsJsonMapper.fromJson(o.jsonObject, i)) }
    private fun source(view: String) = BankSmsPageSource(inbox(view), accounts, today)
    private fun ref(view: String): JsonObject = fixture[view]!!.jsonObject["view"]!!.jsonObject
    private fun currency(view: String) =
        if (fixture[view]!!.jsonObject["currency"]!!.jsonPrimitive.content == "toman") "تومان" else "ریال"
    private fun JsonObject.str(key: String): String? = this[key].let { if (it == null || it is JsonNull) null else it.jsonPrimitive.content }
    private fun fa(n: Int) = BankSmsPageRules.ot(n.toString())

    private fun checkView(view: String) {
        val page = BankSmsPageRules.view(source(view))
        val r = ref(view)
        assertEquals("پیامبانک هوشمند", r.str("h1"))
        assertFalse(r["subtitleVisible"]!!.jsonPrimitive.content.toBoolean())
        assertEquals(if (page.pendingCount > 0) fa(page.pendingCount) + " پیامک آماده ثبت" else null, r.str("badge"))
        val tabs = r["tabs"]!!.jsonArray.map { it.jsonObject }
        assertEquals("صندوق پیامک‌ها" + (if (page.pendingCount > 0) fa(page.pendingCount) else ""), tabs[0].str("t"))
        assertEquals(listOf("پردازش و تست پیامک", "الگوهای پیامک"), tabs.drop(1).map { it.str("t") })
        assertEquals(BankSmsFilter.values().map { it.label }, r["filters"]!!.jsonArray.map { it.jsonObject.str("t") })
        val tools = r["tools"]!!.jsonArray.map { it.jsonObject.str("title") }
        assertEquals(listOf("خواندن خودکار پیامک‌های بانکی از گوشی") + (if (page.totalCount > 0) listOf("خالی کردن صندوق") else emptyList()), tools)
        assertEquals("جستجو", r.str("search"))
        val arts = r["articles"]!!.jsonArray.map { it.jsonObject }
        assertEquals(arts.size, page.cards.size)
        page.cards.zip(arts).forEach { (c, a) ->
            assertEquals(a.str("bank"), c.bankName)
            assertEquals(a.str("received"), c.receivedLabel.replace(Regex("\\s+"), " ").trim())
            val toggles = a["toggles"]!!.jsonArray.map { it.jsonObject }
            assertEquals(listOf("واریز", "پرداخت"), toggles.map { it.str("t") })
            assertEquals((toggles[0].str("active") == "true"), c.incomeSelected)
            assertEquals((toggles[1].str("active") == "true"), c.expenseSelected)
            if (c.neutral) {
                // اصلاح ۳: WebView نوع ناشناخته را قرمز با «-» نشان می‌دهد؛ Native خنثی و بی‌علامت.
                assertEquals(a.str("amount"), "-" + c.amountText + currency(view))
                assertTrue(a.str("amountCls")!!.endsWith("text-rose-400"))
            } else {
                assertEquals(a.str("amount"), c.amountText + currency(view))
                assertTrue(a.str("amountCls")!!.endsWith(if (c.isIncome) "text-emerald-400" else "text-rose-400"))
            }
            if (a.str("balance") == "مانده:") {
                assertNull(c.balanceText) // اصلاح ۵: WebView «مانده:» خالی؛ Native بدون سطر مانده.
            } else {
                assertEquals(a.str("balance"), c.balanceText?.trim())
            }
            assertEquals(a.str("raw"), c.rawText)
            assertEquals(a.str("status"), c.statusLabel)
            // تصمیم ۱۰: مرجع WebView (`_0`) با سرفصل‌های هم‌نام هیچ نشان نمی‌دهد (سند)؛ Native تطابق `bankName` را ترجیح می‌دهد.
            assertEquals(a.str("account"), BankSmsPageRules.webViewMatchAccount(c.bankName, source(view).accounts)?.name)
            assertEquals(BankSmsPageRules.matchAccount(c.bankName, source(view).accounts)?.name, c.accountName)
            assertEquals(a.str("action"), c.actionLabel)
            assertEquals(c.registered, a.str("cls")!!.contains("opacity-80"))
        }
        if (page.cards.isEmpty()) {
            assertEquals(
                listOf(
                    "هیچ پیامکی در این دسته‌بندی یافت نشد",
                    "می‌توانید پیامک بانکی خود را در تب «پردازش و تست پیامک» وارد کنید یا از دکمه زیر برای درج پیامک‌های تستی استفاده نمایید.",
                    "بارگذاری پیامک‌های تستی شتاب",
                ),
                r["empty"]!!.jsonArray.map { it.jsonPrimitive.content },
            )
        }
    }

    @Test fun inboxMatchesWebViewReference() = checkView("sms")

    @Test fun emptyInboxMatchesWebViewReference() = checkView("sms-empty")

    @Test fun filtersMatchWebViewReference() {
        val filtered = fixture["sms"]!!.jsonObject["filtered"]!!.jsonObject
        BankSmsFilter.values().forEach { f ->
            val banks = BankSmsPageRules.view(source("sms"), filter = f).cards.map { it.bankName }
            assertEquals(f.label, filtered[f.label]!!.jsonArray.map { it.jsonPrimitive.content }, banks)
        }
    }

    @Test fun searchMatchesWebViewReference() {
        val searched = fixture["sms"]!!.jsonObject["searched"]!!.jsonObject
        searched.forEach { (q, expected) ->
            val banks = BankSmsPageRules.view(source("sms"), query = q).cards.map { it.bankName }
            assertEquals(q, expected.jsonArray.map { it.jsonPrimitive.content }, banks)
        }
        assertTrue(BankSmsPageRules.view(source("sms"), query = "zzz").cards.isEmpty())
    }

    @Test fun referenceExercisesTheQuirks() {
        val cards = BankSmsPageRules.view(source("sms")).cards
        // WebView: «بانک ملت» با دو سرفصل («ملت» و bankName «بانک ملت») و «بانک سامان» با دو سرفصل منطبق نیستند؛ «شتاب» هرگز.
        val accounts = source("sms").accounts
        assertEquals(listOf(null, "بانک ملی", null, null, null), cards.map { BankSmsPageRules.webViewMatchAccount(it.bankName, accounts)?.name })
        // تصمیم صاحب پروژه (سؤال ۱۰): «بانک ملت» ← «ملت جاری» (تنها bankName برابر)؛ دو «سامان» هر دو bankName دارند ⇒ هیچ.
        assertEquals(listOf("ملت جاری", "بانک ملی", null, null, null), cards.map { it.accountName })
        // balance: null صریح — WebView «مانده:» خالی (مرجع)، Native بدون سطر مانده (اصلاح ۵).
        assertEquals("مانده:", ref("sms")["articles"]!!.jsonArray[3].jsonObject.str("balance"))
        assertNull(cards[3].balanceText)
        assertNull(cards[2].balanceText)
        assertFalse(cards[4].incomeSelected || cards[4].expenseSelected) // type: transfer
        // WebView «-۵۰۰،۰۰۰» قرمز (مرجع)؛ Native خنثی بی‌علامت (اصلاح ۳).
        assertEquals("-۵۰۰،۰۰۰ریال", ref("sms")["articles"]!!.jsonArray[4].jsonObject.str("amount"))
        assertTrue(cards[4].neutral)
        assertEquals("۵۰۰،۰۰۰", cards[4].amountText)
        assertFalse(cards.take(4).any { it.neutral })
        assertEquals(3, BankSmsPageRules.view(source("sms")).pendingCount)
    }

    @Test fun otFollowsJs() {
        assertEquals("۱،۴۵۰،۰۰۰", BankSmsPageRules.ot("1450000"))
        assertEquals("۱,۴۵۰,۰۰۰", BankSmsPageRules.ot("۱۴۵۰۰۰۰", ","))
        assertEquals("", BankSmsPageRules.ot("-5"))
        assertEquals("", BankSmsPageRules.ot("undefined"))
        assertEquals("۱۴،۵۰۰،۰۰۵", BankSmsPageRules.ot("1450000.5"))
    }

    /**
     * اصلاح‌های ۱، ۲، ۴ و ۵ (Native): در WebView جست‌وجو با پیامک بی‌`bankName`/`description` خطای `toLowerCase` می‌دهد و کل
     * صفحه می‌شکند، مبلغ گم‌شده در جست‌وجو «undefined» است، `Ot` اعشار را با حذف نقطه ده برابر و منفی را خالی نشان می‌دهد
     * (`otFollowsJs`)، و مانده null «مانده:» خالی است.
     */
    @Test fun fixesForSearchAmountsAndBalance() {
        val bare = BankSmsRecord(0, "b", null, "پیامک بی‌بانک", "expense", null, true, "null", null, null, false)
        val decimal = BankSmsRecord(1, "d", "بانک ملت", "x", "expense", "1450000.5", true, "-250000", "خرید", null, false)
        val negative = BankSmsRecord(2, "n", "بانک ملی", "y", "income", "-200", true, "0", null, null, false)
        val src = BankSmsPageSource(listOf(bare, decimal, negative), accounts, today)
        // ۱: بدون خطا؛ فیلد گم‌شده خالی است.
        assertEquals(listOf("b"), BankSmsPageRules.view(src, query = "بی‌بانک").cards.map { it.key })
        assertEquals(listOf("d"), BankSmsPageRules.view(src, query = "ملت").cards.map { it.key })
        // ۲: «und» فقط در WebView مبلغ گم‌شده را پیدا می‌کند.
        assertTrue(BankSmsPageRules.view(src, query = "und").cards.isEmpty())
        val cards = BankSmsPageRules.view(src).cards
        // ۴: اعشار گرد و منفی با قدرمطلق.
        assertEquals("-۱،۴۵۰،۰۰۱", cards[1].amountText)
        assertEquals("+۲۰۰", cards[2].amountText)
        assertEquals("-", cards[0].amountText) // مبلغ گم‌شده
        // ۵: مانده null بدون سطر؛ ماندهٔ منفی با «-»؛ صفر «۰».
        assertNull(cards[0].balanceText)
        assertEquals("مانده: -۲۵۰،۰۰۰", cards[1].balanceText)
        assertEquals("مانده: ۰", cards[2].balanceText)
        assertEquals("۱۴،۵۰۰،۰۰۵", BankSmsPageRules.ot("1450000.5")) // WebView
        assertEquals("۱،۴۵۰،۰۰۰", BankSmsPageRules.amountDigits("1450000.4"))
        assertEquals("۱،۴۵۰،۰۰۰", BankSmsPageRules.amountDigits("۱٬۴۵۰٬۰۰۰"))
        assertEquals("۱،۵۰۰،۰۰۰،۰۰۰،۰۰۰،۰۰۰،۰۰۰،۰۰۰", BankSmsPageRules.amountDigits("1.5e+21"))
        assertEquals("۱۲", BankSmsPageRules.amountDigits("12 ریال")) // غیرعددی مثل `Ot`
        assertEquals("", BankSmsPageRules.amountDigits(null))
    }

    @Test fun mapperReadsUnexpectedValuesLikeJs() {
        val o = LegacyJson.parseToJsonElement(
            """{"id":0,"rawText":"x","amount":"12,000","balance":null,"isRegistered":"yes","bankName":"بانک ملت"}""",
        ).jsonObject
        val r = BankSmsPageMapper.record(BankSmsJsonMapper.fromJson(o, 0))
        assertEquals("x", r.key) // id 0 نادرست است: id || rawText
        assertEquals("12,000", r.amountText)
        assertTrue(r.hasBalance)
        assertEquals("null", r.balanceText)
        assertTrue(r.registered)
        val none = BankSmsPageMapper.record(BankSmsJsonMapper.fromJson(LegacyJson.parseToJsonElement("""{"id":"a"}""").jsonObject, 0))
        assertFalse(none.hasBalance)
        assertNull(none.amountText)
        assertFalse(none.registered)
    }

    @Test fun receivedLabelFollowsScript105() {
        assertEquals("پیامک بانکی", BankSmsPageRules.receivedLabel(null, today))
        assertEquals("امروز ۱۰:۲۵", BankSmsPageRules.receivedLabel("امروز ۱۰:۲۵", today))
        assertEquals("امروز، ۲۰ آذر ۱۴۰۵", BankSmsPageRules.receivedLabel("1405/09/20", today))
        assertEquals("1405/13/01", BankSmsPageRules.receivedLabel("1405/13/01", today))
    }

    private class FakeRepo(private val messages: List<BankSmsRecord>, private val accounts: List<BankSmsBankAccount>) : BankSmsPageRepository {
        var reads = 0
        override suspend fun getMessages(): List<BankSmsRecord> { reads++; return messages }
        override suspend fun getAccounts(): List<BankSmsBankAccount> { reads++; return accounts }
    }

    @Test fun useCaseOnlyReads() = runBlocking {
        val repo = FakeRepo(inbox("sms"), accounts)
        val src = GetBankSmsPageUseCase(repo)(today)
        assertEquals(2, repo.reads)
        assertEquals(5, BankSmsPageRules.view(src).cards.size)
        assertEquals(today, src.today)
    }
    /** B222: کارت «پیام‌بانک» خانه همان شمار صفحه را می‌گیرد (پیامک‌های نادیده‌گرفتهٔ N29 بیرون، هم در صندوق هم در «نیازمند ثبت»). */
    @Test
    fun b222HomeCountsUseTheSmsPageDefinition() = runBlocking {
        fun rec(i: Int, registered: Boolean) =
            BankSmsRecord(i, "k$i", "بانک ملی ایران", "متن $i", "expense", "1000", false, null, null, null, registered)
        val messages = (0 until 48).map { rec(it, registered = it >= 45) } // ۳ ثبت‌شده
        val ignored = messages.take(27).map { it.key }.toSet()
        val matches = messages.associate { r ->
            r.key to if (r.key in ignored) com.maymoney.app.domain.model.SmsAccountMatch.Ignored else com.maymoney.app.domain.model.SmsAccountMatch.None
        }
        val src = BankSmsPageSource(messages, accounts, today, matches)
        val page = BankSmsPageRules.view(src)
        val counts = BankSmsPageRules.counts(src)
        assertEquals(21, page.totalCount)
        assertEquals(page.pendingCount, counts.pending)
        assertEquals(18, counts.pending)
        assertEquals(page.totalCount, counts.inbox)
        assertEquals(3, counts.registered)
        val repo = object : BankSmsPageRepository {
            override suspend fun getMessages() = messages
            override suspend fun getAccounts() = accounts
        }
        val withMatches = com.maymoney.app.domain.usecase.payambank.GetBankSmsCountsUseCase(GetBankSmsPageUseCase(repo)) { _, _ -> matches }
        val viaUseCase = withMatches()
        assertEquals(counts, viaUseCase)
        // بی تطبیق (یا خطای تطبیق) همهٔ پیامک‌ها مثل صفحه شمرده می‌شوند.
        val broken = com.maymoney.app.domain.usecase.payambank.GetBankSmsCountsUseCase(GetBankSmsPageUseCase(repo)) { _, _ -> error("x") }
        val failing = broken()
        assertEquals(com.maymoney.app.domain.model.SmsCounts(48, 45, 3), failing)
    }
}
