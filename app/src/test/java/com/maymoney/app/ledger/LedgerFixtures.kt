package com.maymoney.app.ledger

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.AccountStatement
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PeriodTotals
import com.maymoney.app.domain.model.Transaction
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

/**
 * fixtureهای تولیدشده با `tools/js/native-ledger-fixtures.cjs` از اجرای کد واقعی JS، و مقایسه‌گرهای «دقیقاً برابر».
 */
object LedgerFixtures {
    class Case(val name: String, val json: JsonObject) {
        val accounts: List<Account> = json["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
        val transactions: List<Transaction> =
            json["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
        val documents: List<LedgerDocument> = transactions.map(LedgerDocumentMapper::fromTransaction)
        val balances: JsonArray = json["balances"]!!.jsonArray
        val statements: JsonArray = json["statements"]!!.jsonArray
        val monthly: JsonArray = json["monthly"]!!.jsonArray
        val periods: JsonArray = json["periods"]!!.jsonArray
    }

    val cases: List<Case> by lazy {
        val text = LedgerFixtures::class.java.getResourceAsStream("/ledger/js-ledger-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["cases"]!!.jsonArray.map { Case(it.jsonObject["name"]!!.jsonPrimitive.content, it.jsonObject) }
    }

    fun id(element: JsonElement?): LegacyId? {
        if (element == null || element is JsonNull) return null
        val p = element.jsonPrimitive
        return LegacyId(p.content, !p.isString)
    }

    private fun long(o: JsonObject, key: String): Long = o[key]!!.jsonPrimitive.content.toLong()
    private fun invalid(o: JsonObject): Boolean = o["invalid"]?.jsonPrimitive?.booleanOrNull == true
    private fun text(o: JsonObject, key: String): String? = o[key]?.let { if (it is JsonNull) null else it.jsonPrimitive.content }

    fun assertBalances(where: String, expected: JsonArray, actual: List<AccountBalance>) {
        assertEquals("$where: row count", expected.size, actual.size)
        expected.forEachIndexed { i, e ->
            val o = e.jsonObject
            val a = actual[i]
            val at = "$where · row $i (${a.name})"
            assertEquals("$at id", id(o["id"]), a.accountId)
            assertEquals("$at transactionCount", long(o, "transactionCount"), a.transactionCount)
            assertEquals("$at invalid", invalid(o), a.invalidAmount)
            if (!invalid(o)) {
                assertEquals("$at balance", long(o, "balance"), a.balance)
                assertEquals("$at initialBalance", long(o, "initialBalance"), a.initialBalance)
                assertEquals("$at totalDebits", long(o, "totalDebits"), a.totalDebits)
                assertEquals("$at totalCredits", long(o, "totalCredits"), a.totalCredits)
                assertEquals("$at entriesCount", long(o, "entriesCount"), a.entriesCount)
            }
        }
    }

    fun assertStatement(where: String, expected: JsonElement, actual: AccountStatement?) {
        if (expected is JsonNull) { assertNull(where, actual); return }
        val o = expected.jsonObject
        requireNotNull(actual) { "$where: statement missing" }
        assertEquals("$where accountId", id(o["accountId"]), actual.accountId)
        assertEquals("$where invalid", invalid(o), actual.invalidAmount)
        if (invalid(o)) {
            assertEquals("$where entry indexes", o["entryIndexes"]!!.jsonArray.map { it.jsonPrimitive.content.toInt() }, actual.entries.map { it.index })
            return
        }
        assertEquals("$where opening", long(o, "openingBalance"), actual.openingBalance)
        assertEquals("$where closing", long(o, "closingBalance"), actual.closingBalance)
        assertEquals("$where initial", long(o, "initialBalance"), actual.initialBalance)
        assertEquals("$where final", long(o, "finalBalance"), actual.finalBalance)
        assertEquals("$where debits", long(o, "totalDebits"), actual.totalDebits)
        assertEquals("$where credits", long(o, "totalCredits"), actual.totalCredits)
        val entries = o["entries"]!!.jsonArray
        assertEquals("$where entry count", entries.size, actual.entries.size)
        entries.forEachIndexed { i, e ->
            val x = e.jsonObject
            val y = actual.entries[i]
            val at = "$where · entry $i"
            assertEquals("$at index", long(x, "index").toInt(), y.index)
            assertEquals("$at id", id(x["id"]), y.id)
            assertEquals("$at date", text(x, "date"), y.date)
            assertEquals("$at type", text(x, "type"), y.type)
            assertEquals("$at description", text(x, "description"), y.description)
            assertEquals("$at amount", x["amount"]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content?.toLong(), y.amount)
            assertEquals("$at delta", long(x, "deltaBalance"), y.deltaBalance)
            assertEquals("$at debits", long(x, "debits"), y.debits)
            assertEquals("$at credits", long(x, "credits"), y.credits)
            assertEquals("$at balance", long(x, "balance"), y.balance)
        }
    }

    fun assertTotals(where: String, expected: JsonObject, actual: PeriodTotals, label: String) {
        assertEquals("$where label", label, actual.label)
        assertEquals("$where count", long(expected, "count"), actual.count)
        assertEquals("$where invalid", invalid(expected), actual.invalidAmount)
        if (!invalid(expected)) {
            assertEquals("$where income", long(expected, "income"), actual.income)
            assertEquals("$where expense", long(expected, "expense"), actual.expense)
            assertEquals("$where fee", long(expected, "fee"), actual.fee)
            assertEquals("$where net", long(expected, "net"), actual.net)
        }
    }

    fun assertMonthly(where: String, expected: JsonArray, actual: List<PeriodTotals>) {
        assertEquals("$where months", expected.map { it.jsonObject["month"]!!.jsonPrimitive.content }, actual.map { it.label })
        expected.forEachIndexed { i, e -> assertTotals("$where · ${actual[i].label}", e.jsonObject, actual[i], actual[i].label) }
    }

    fun statementQuery(o: JsonObject): Triple<LegacyId, String?, String?> {
        val query = o["query"]!!.jsonObject
        val ref = query["ref"]!!.jsonPrimitive
        return Triple(LegacyId(ref.content, !ref.isString), text(o, "from"), text(o, "to"))
    }

    fun sanity(case: Case) = assertTrue(case.name, case.accounts.isNotEmpty() && case.documents.isNotEmpty())

}
