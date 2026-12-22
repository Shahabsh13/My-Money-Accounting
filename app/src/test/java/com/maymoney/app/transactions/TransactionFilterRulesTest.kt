package com.maymoney.app.transactions

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.TransactionListRepositoryImpl
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionAdvancedFilter
import com.maymoney.app.domain.model.TransactionFilterFields
import com.maymoney.app.domain.usecase.transactions.TransactionFilterRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «فیلتر تراکنش» فهرست تراکنش‌ها (فاز C، C-1c) در برابر **کد واقعی `067-inline.js`**: فیکسچر `js-transaction-filter-fixtures.json`
 * (`tools/js/native-transaction-filter-fixtures.cjs`) برای هر حالت شمارش `he`، مرز مبلغ و اسناد گذرندهٔ `ke` را دارد؛ `native` همان
 * کد روی دادهٔ نرمال‌شده است (B45: تاریخ‌ها مثل `Qr`؛ قاعدهٔ مالک: مبلغ ناموجود = ۰). کادر مبلغ (`Ot`) با
 * [Numbers.parseAmountInput] و گزینه‌های پروژه/عضو `F9` هم سنجیده می‌شوند. ستون‌های فیلتر از SQL واقعی ([JdbcTransactionDao]).
 */
class TransactionFilterRulesTest {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/transactions/js-transaction-filter-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    private val items: List<Transaction> by lazy {
        fixture["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
    }

    private fun fields(t: Transaction) = TransactionFilterFields(
        position = t.position, type = t.type, method = t.method, hasCheck = t.check != null, account = t.account,
        destinationAccount = t.destinationAccount, category = t.category, date = t.date, amount = t.amount, title = t.title,
        description = t.description, project = t.project, familyMember = t.familyMember, attachment = t.attachment,
        tags = TransactionExtraFields.tags(t.extraJson),
    )

    private fun filter(o: JsonObject): TransactionAdvancedFilter {
        val types = o["types"]!!.jsonObject
        val methods = o["methods"]!!.jsonObject
        val s = { k: String -> o[k]!!.jsonPrimitive.content }
        return TransactionAdvancedFilter(
            income = types["income"]!!.jsonPrimitive.boolean,
            expense = types["expense"]!!.jsonPrimitive.boolean,
            transfer = types["transfer"]!!.jsonPrimitive.boolean,
            cash = methods["cash"]!!.jsonPrimitive.boolean,
            bank = methods["bank"]!!.jsonPrimitive.boolean,
            check = methods["check"]!!.jsonPrimitive.boolean,
            startDate = s("startDate"), endDate = s("endDate"), receivedFrom = s("receivedFrom"), paidTo = s("paidTo"),
            minAmount = s("minAmount"), maxAmount = s("maxAmount"), description = s("description"), project = s("project"),
            member = s("member"), event = s("event"), hasAttachmentOnly = o["hasAttachmentOnly"]!!.jsonPrimitive.boolean,
        )
    }

    private fun ids(list: List<Transaction>) = list.map { it.id!!.text }

    @Test
    fun defaultsAreTheWebViewYb() {
        assertEquals(TransactionAdvancedFilter.DEFAULT, filter(fixture["defaults"]!!.jsonObject))
        assertEquals(0, TransactionFilterRules.activeCount(TransactionAdvancedFilter.DEFAULT))
    }

    @Test
    fun countBoundsAndMatchesFollowTheRealFilterCode() {
        val cases = fixture["cases"]!!.jsonArray
        assertTrue(cases.size >= 20)
        var differs = 0
        for (element in cases) {
            val c = element.jsonObject
            val name = c["name"]!!.jsonPrimitive.content
            val f = filter(c["filter"]!!.jsonObject)
            assertEquals("count $name", c["count"]!!.jsonPrimitive.int, TransactionFilterRules.activeCount(f))
            assertEquals("min $name", c["min"]!!.jsonPrimitive.double, TransactionFilterRules.amountBound(f.minAmount), 0.0)
            val expected = c["native"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals("matches $name", expected, ids(items.filter { TransactionFilterRules.matches(fields(it), f) }))
            if (c["webView"]!!.jsonArray.map { it.jsonPrimitive.content } != expected) differs++
        }
        // B45 (سه حالت تاریخ) و مبلغ ناموجود (min، بازه، ترکیبی) تنها تفاوت‌های عمدی‌اند.
        assertEquals(6, differs)
    }

    @Test
    fun b45DatesAreComparedNormalisedLikeTheListSort() {
        val persian = fields(items.first { it.id!!.text == "7" }) // ۱۴۰۵/۰۹/۰۸
        val dashed = fields(items.first { it.id!!.text == "8" }) // 1405-09-13
        val short = fields(items.first { it.id!!.text == "9" }) // 1405/9/5
        val from10 = TransactionAdvancedFilter(startDate = "1405/09/10")
        // WebView: «۱۴۰۵…» > «1405…» (رشتهٔ خام) ⇒ می‌گذشت؛ «1405-09-13» < «1405/09/10» ⇒ رد می‌شد.
        assertFalse(TransactionFilterRules.matches(persian, from10))
        assertTrue(TransactionFilterRules.matches(dashed, from10))
        assertFalse(TransactionFilterRules.matches(short, from10))
        assertTrue(TransactionFilterRules.matches(short, TransactionAdvancedFilter(startDate = "1405/09/01", endDate = "1405/09/05")))
        val undated = fields(items.first { it.id!!.text == "11" })
        assertTrue(TransactionFilterRules.matches(undated, TransactionAdvancedFilter(startDate = "1405/09/10", endDate = "1405/09/12")))
    }

    @Test
    fun missingAmountCountsAsZero() {
        val missing = fields(items.first { it.id!!.text == "10" })
        assertEquals(null, missing.amount)
        assertFalse(TransactionFilterRules.matches(missing, TransactionAdvancedFilter(minAmount = "۱")))
        assertTrue(TransactionFilterRules.matches(missing, TransactionAdvancedFilter(maxAmount = "۱")))
    }

    @Test
    fun amountInputIsOtAndItsBound() {
        for (element in fixture["amounts"]!!.jsonArray) {
            val a = element.jsonObject
            val raw = a["raw"]!!.jsonPrimitive.content
            val shown = a["shown"]!!.jsonPrimitive.content
            assertEquals("Ot $raw", shown, Numbers.parseAmountInput(raw, null))
            assertEquals("bound $raw", a["bound"]!!.jsonPrimitive.double, TransactionFilterRules.amountBound(shown), 0.0)
        }
    }

    @Test
    fun projectAndMemberOptionsFollowF9() {
        val o = fixture["options"]!!.jsonObject
        val options = TransactionFilterRules.options(items.map(::fields))
        assertEquals(o["projects"]!!.jsonArray.map { it.jsonPrimitive.content }, options.projects)
        assertEquals(o["members"]!!.jsonArray.map { it.jsonPrimitive.content }, options.members)
    }

    @Test
    fun roomFilterColumnsEqualTheDocuments() = runBlocking {
        val fromSql = TransactionListRepositoryImpl(JdbcTransactionDao(items)).getFilterFields()
        assertEquals(items.map(::fields), fromSql)
        assertEquals(listOf("Travel", "تعطیلات"), fromSql.first { it.title == "سفر کیش" }.tags)
        assertNotEquals(emptyList<String>(), fromSql.filter { it.hasCheck }.map { it.position })
    }
}
