package com.maymoney.app.reports

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertTrue
import kotlin.math.abs

/**
 * مرجع بند 9-1 (`/reports/advanced-reports-reference.json`، ساختهٔ `docs/references/item9/reference.cjs` با اجرای واقعی
 * WebView در Chromium موبایل، امروز ۱۴۰۵/۰۹/۱۹): اسناد ذخیره‌شده پس از راه‌اندازی، نماهای «ریز سرفصل»، انتخابگر بازه،
 * حباب ستون روزانه، منو، حالت‌ها و بازه‌های تاریخ پیشرفته. همهٔ داده‌ها ساختگی‌اند.
 */
object AdvancedReportsTestData {
    val fixture: JsonObject by lazy {
        val text = javaClass.getResourceAsStream("/reports/advanced-reports-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    val today: String get() = fixture["today"]!!.jsonPrimitive.content

    private fun transactionsOf(array: JsonArray): List<Transaction> = array.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }

    /** اسناد پیش‌فرض (بدون سند مبلغ خراب ۱۰۹). */
    val transactions: List<Transaction> by lazy { transactionsOf(fixture["stored"]!!.jsonObject["transactions"]!!.jsonArray) }

    /** همان اسناد با سند ۱۰۹ (`amount: "abc"`) در جای اصلی‌اش، پیش از ۱۱۰. */
    val transactionsWithInvalid: List<Transaction> by lazy {
        val base = fixture["stored"]!!.jsonObject["transactions"]!!.jsonArray.toMutableList()
        val invalid = fixture["storedInvalid"]!!.jsonArray.single()
        base.add(base.indexOfFirst { it.jsonObject["id"]!!.jsonPrimitive.content == "110" }, invalid)
        transactionsOf(JsonArray(base))
    }

    /** اسناد مرجع B12 (اسناد پیش‌فرض + سندهای آبان ۲۰۱…۲۰۹). */
    val b12Transactions: List<Transaction> by lazy {
        transactionsOf(fixture["simpleRows"]!!.jsonObject["b12Stored"]!!.jsonObject["transactions"]!!.jsonArray)
    }

    val accounts: List<Account> by lazy {
        fixture["stored"]!!.jsonObject["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
    }

    fun documents(items: List<Transaction>): List<ReportDocument> = items.map {
        ReportDocument(LedgerDocumentMapper.fromTransaction(it), TransactionSortKey(it.position, it.id, it.documentNumber, it.date, it.time))
    }

    /** `REFUND_SOURCE_CATEGORY`: اولین سند هزینهٔ غیربرگشتی با آن شماره (`documentNumber`، وگرنه `id`). */
    fun refundSource(items: List<Transaction>): (String) -> String? = { number ->
        items.firstOrNull { it.isReversal != true && it.type == "expense" && (it.documentNumber?.text ?: it.id?.text) == number }?.category
    }

    fun obj(e: JsonElement?): JsonObject = e!!.jsonObject

    fun strings(e: JsonElement?): List<String> = e!!.jsonArray.map { it.jsonPrimitive.content }

    fun stringOrNull(e: JsonElement?): String? = if (e == null || e is JsonNull) null else (e as JsonPrimitive).content

    private val moneyPattern = Regex("-?[۰-۹،]+ ریال")

    /** «۱،۳۷۰،۰۰۰ ریال» / «-۱۳۰،۰۰۰ ریال» ⇒ Long. */
    fun money(text: String): Long = ReportCalendar.latin(text.replace("ریال", "").replace("،", "").trim()).toLong()

    /** آخرین مبلغ ریالی درون یک متن. */
    fun lastMoney(text: String): Long = money(moneyPattern.findAll(text).last().value)

    /** مبلغ ریالی یک ردیف فهرست (اولین خط با «ریال»). */
    fun rowMoney(lines: List<String>): Long = money(lines.first { moneyPattern.matches(it) })

    /** قالب `Ze` (جداکنندهٔ پیش‌فرض «،») برای مقایسهٔ متن حباب. */
    fun formatMoney(value: Long): String {
        val digits = kotlin.math.abs(value).toString().reversed().chunked(3).joinToString("،").reversed()
        return "${if (value < 0) "-" else ""}${ReportCalendar.fa(digits)} ریال"
    }

    fun percent(text: String): Double = if (text == "0") 0.0 else text.removeSuffix("%").toDouble()

    fun near(message: String, expected: Double, actual: Double, tolerance: Double = 1e-3) =
        assertTrue("$message: expected $expected got $actual", abs(expected - actual) <= tolerance)
}
