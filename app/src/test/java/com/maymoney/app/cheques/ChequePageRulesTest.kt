package com.maymoney.app.cheques

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.data.mapper.ChequeRecordMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.domain.model.ChequePageSource
import com.maymoney.app.domain.model.ChequeRecord
import com.maymoney.app.domain.model.ChequeReplacementPayment
import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeTypeFilter
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.ChequePageRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.cheques.GetChequePageUseCase
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد صفحهٔ «مدیریت چک‌ها» (۵i-1) در برابر مرجع WebView (`cheques/cheques-reference.json`: `B9` + اسکریپت‌های
 * 115/138/140/143/069 و CSS 235 در Chromium، ۱۱ نما با زبانه/فیلتر/جست‌وجو).
 */
class ChequePageRulesTest {
    private val fixture: JsonObject = Json.parseToJsonElement(
        javaClass.getResourceAsStream("/cheques/cheques-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    private fun source(key: String): ChequePageSource {
        val tx = fixture[key]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
        return ChequePageSource(tx.mapNotNull(ChequeRecordMapper::record), tx.mapNotNull(ChequeRecordMapper::replacement))
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it != JsonNull }?.contentOrNull
    private fun JsonObject.bool(key: String): Boolean = (this[key] as? JsonPrimitive)?.booleanOrNull == true

    @Test
    fun everyViewMatchesWebViewReference() {
        val src = source("transactions")
        val views = fixture["views"]!!.jsonObject
        assertEquals(11, views.size)
        for ((name, v) in views) {
            val ref = v.jsonObject
            val type = when (ref.str("type")) { "income" -> ChequeTypeFilter.INCOME; "expense" -> ChequeTypeFilter.EXPENSE; else -> ChequeTypeFilter.ALL }
            val status = when (ref.str("status")) {
                "pending" -> ChequeStatusFilter.PENDING; "cleared" -> ChequeStatusFilter.CLEARED; "bounced" -> ChequeStatusFilter.BOUNCED
                else -> ChequeStatusFilter.ALL
            }
            val native = ChequePageRules.view(src, type, status, ref.str("query")!!)
            // تصمیم ۱ (قاعدهٔ `Cs`): «برگشتی» Native چک‌های `refunded`/`returned` را هم دارد؛ مرجع WebView (فقط `bounced`)
            // به‌عنوان سند با همان فیلتر WebView مقایسه می‌شود و افزوده‌ها در ownerDecision1BouncedFilterFollowsCs قفل‌اند.
            val view = if (status != ChequeStatusFilter.BOUNCED) native else native.copy(
                cards = native.cards.filter { card -> ChequePageRules.webViewBounced(src.records.single { it.position == card.position }) },
            )
            assertEquals(name, ref.str("pendingChip"), "در جریان وصول (" + ChequePageRules.te(view.pendingCount.toString()) + ")")
            assertEquals(name, ref.bool("empty"), view.cards.isEmpty())
            val cards = ref["cards"]!!.jsonArray.map { it.jsonObject }
            assertEquals(name, cards.map { it.str("title") }, view.cards.map { it.title })
            for ((c, card) in cards.zip(view.cards)) {
                val at = "$name/${card.title}"
                assertEquals(at, c.str("statusCard"), card.cardKey?.cssKey)
                val amount = card.amountSign + Numbers.formatMoney(card.amount?.toDouble(), null)
                assertEquals(at, c.str("amount"), amount)
                assertEquals(at, c.str("number"), card.numberText)
                assertEquals(at, c.str("due"), card.dueText)
                assertEquals(at, c.str("accountLabel"), card.accountLabel)
                assertEquals(at, c.str("accountValue"), card.accountValue)
                c.str("bankLogo")?.let { assertEquals(at, it, card.bankLogoKey) }
                assertEquals(at, c.str("sayadi"), card.sayadiText)
                assertEquals(at, c.str("chip"), card.metaChip)
                assertEquals(at, c.str("display"), if (card.pendingConfirmLabel == null) card.displayKey.cssKey else null)
                assertEquals(at, c.bool("displayInBanner"), card.bannerText != null)
                assertEquals(at, c.str("resolution"), card.resolutionText)
                assertEquals(at, c.str("resolutionButton") != null, card.resolutionButton)
                assertEquals(at, c.str("correction"), card.correctionText)
                assertEquals(at, c.str("banner"), card.bannerText)
                assertEquals(at, c.bool("iconIncome"), card.income)
                val buttons = buildList {
                    if (card.bannerText != null) add(ChequePageRules.BANNER_BUTTON)
                    if (card.resolutionButton) add(ChequePageRules.RESOLUTION_BUTTON)
                    if (card.pendingConfirmLabel != null) { add(card.pendingConfirmLabel!!); add(ChequePageRules.BOUNCE_BUTTON) } else add(ChequePageRules.CHANGE_STATUS)
                }
                assertEquals(at, (c["buttons"] as JsonArray).map { it.jsonPrimitive.content }, buttons)
            }
        }
    }

    /** تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۱): «برگشتی» = هر وضعیت برگشت/لغو قاعدهٔ `Cs` (WebView `B9`: فقط `bounced`). */
    @Test
    fun ownerDecision1BouncedFilterFollowsCs() {
        val src = source("transactions")
        val webView = fixture["views"]!!.jsonObject["bounced"]!!.jsonObject["cards"]!!.jsonArray.map { it.jsonObject.str("title") }
        val native = ChequePageRules.view(src, ChequeTypeFilter.ALL, ChequeStatusFilter.BOUNCED, "").cards.map { it.title }
        assertEquals(
            listOf("چک با حساب جایگزین", "چک تسویه جزئی", "چک لغو معامله", "چک قدیمی برگشتی", "چک مسترد شده", "چک اصلاحی قدیمی", "چک برگشتی خرید", "چک برگشتی رضا"),
            native,
        )
        assertEquals(setOf("چک قدیمی برگشتی", "چک مسترد شده"), native.toSet() - webView.toSet())
        assertTrue(webView.all { it in native })
        val income = ChequePageRules.view(src, ChequeTypeFilter.INCOME, ChequeStatusFilter.BOUNCED, "").cards.map { it.title }
        assertEquals(listOf("چک با حساب جایگزین", "چک تسویه جزئی", "چک لغو معامله", "چک قدیمی برگشتی", "چک برگشتی رضا"), income)
        // پیش‌نویس چک لغوشده با وضعیت «در جریان» (`debtCanceled`) فقط در «برگشتی» است، نه «در جریان».
        val canceledPending = src.records.first { it.check.status == "issued" }.let { it.copy(check = it.check.copy(debtCanceled = true)) }
        assertTrue(ChequePageRules.canceled(canceledPending))
        assertFalse(ChequePageRules.pending(canceledPending))
        assertFalse(ChequePageRules.webViewBounced(canceledPending))
    }

    @Test
    fun noteAmountsAreRialWithoutDividingByTen() {
        // رفتار WebView (140) به‌عنوان سند: در حالت تومان مبلغ یادداشت ÷۱۰ و «تومان».
        assertEquals("۴۰۰٬۰۰۰ تومان", ChequePageRules.webViewNoteAmount(4_000_000.0, toman = true))
        assertEquals("۴٬۰۰۰٬۰۰۰ ریال", ChequePageRules.webViewNoteAmount(4_000_000.0, toman = false))
        // Native (تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۱): همیشه مقدار ذخیره‌شده با «ریال».
        val view = ChequePageRules.view(source("transactions"), ChequeTypeFilter.ALL, ChequeStatusFilter.ALL, "")
        val card = view.cards.single { it.title == "چک تسویه جزئی" }
        assertEquals("پرداخت جایگزین: ۴٬۰۰۰٬۰۰۰ از ۱۰٬۰۰۰٬۰۰۰ ریال · مانده: ۶٬۰۰۰٬۰۰۰", card.resolutionText)
    }

    /** WebView با این داده در حلقهٔ بی‌پایان MutationObserver (140) گیر می‌کند؛ Native هر دو یادداشت را نشان می‌دهد. */
    @Test
    fun expenseBouncedWithReplacementShowsBothNotes() {
        val view = ChequePageRules.view(source("freezeTransactions"), ChequeTypeFilter.ALL, ChequeStatusFilter.ALL, "")
        val partial = view.cards.single { it.title == "چک تسویه جزئی" }
        assertEquals("پرداخت جایگزین: ۴٬۰۰۰٬۰۰۰ از ۱۰٬۰۰۰٬۰۰۰ ریال · مانده: ۶٬۰۰۰٬۰۰۰", partial.resolutionText)
        assertEquals("چک برگشتی از جمع هزینه خارج شد", partial.correctionText)
        assertTrue(partial.resolutionButton)
        val canceled = view.cards.single { it.title == "چک لغو معامله" }
        assertEquals("معامله لغو شد؛ چک در سابقهٔ برگشتی باقی است.", canceled.resolutionText)
        assertEquals("معامله لغو شد · تاریخ لغو 1405/09/19 · توافق با فروشنده", canceled.correctionText)
        assertFalse(canceled.resolutionButton)
    }

    @Test
    fun bankLogoKeyNeedsExactBankPrefix() {
        assertEquals("ملی", ChequePageRules.bankLogoKey("بانک ملی"))
        assertEquals("ملت", ChequePageRules.bankLogoKey("از  بانک ملت"))
        assertNull(ChequePageRules.bankLogoKey("ملت"))
        assertNull(ChequePageRules.bankLogoKey("اسناد دریافتنی"))
    }

    @Test
    fun useCaseReadsWithoutWriting() = runBlocking {
        val src = source("transactions")
        val repo = object : ChequePageRepository {
            override suspend fun getChequeRecords(): List<ChequeRecord> = src.records
            override suspend fun getReplacementPayments(): List<ChequeReplacementPayment> = src.replacements
        }
        val stored = object : StoredValueRepository {
            var writes = 0
            override suspend fun get(storageKey: String) = if (storageKey == "hesabno:currency") StoredValue(storageKey, "toman") else null
            override suspend fun getAll() = emptyList<StoredValue>()
            override suspend fun save(value: StoredValue) { writes++ }
        }
        val asked = mutableListOf<String>()
        val logos = object : BankLogoRepository {
            override suspend fun logo(shortName: String): ByteArray? { asked += shortName; return if (shortName == "ملی") byteArrayOf(1) else null }
        }
        val result = GetChequePageUseCase(repo, logos)()
        // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): `hesabno:currency` (اینجا «toman») خوانده نمی‌شود و دست هم نمی‌خورد.
        assertEquals(0, stored.writes)
        assertEquals("toman", stored.get("hesabno:currency")?.rawValue)
        assertEquals(14, result.records.count { it.method == "check" })
        assertEquals(1, result.replacements.size)
        assertEquals(setOf("ملی"), result.bankLogos.keys)
        assertNotNull(result.bankLogos["ملی"])
        assertEquals(listOf("ملی"), asked)
        assertEquals(0, stored.writes)
    }
}
