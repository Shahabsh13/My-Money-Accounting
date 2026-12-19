package com.maymoney.app.reports

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.StatementDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * بند 9-6: مرجع `/reports/family-trial-reference.json` (ساختهٔ `docs/references/item9/reference-family-trial.cjs` با اجرای واقعی
 * WebView، امروز ۱۴۰۵/۰۹/۱۹، دادهٔ ساختگی): لایهٔ 109 «اعضای خانواده و پروژه‌ها»، «ترازنامه آزمایشی» (`tq`) و fixture `b36`.
 * اسناد و حساب‌ها همان مرجع 9-1 ([AdvancedReportsTestData])، وام‌ها و اقساط همان مرجع 9-5 ([BalancesStatementTestData]).
 */
object FamilyTrialTestData {
    const val TODAY = "1405/09/19"

    val fixture: JsonObject by lazy {
        val text = javaClass.getResourceAsStream("/reports/family-trial-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    val family: JsonObject get() = fixture["family"]!!.jsonObject
    val trial: JsonObject get() = fixture["trial"]!!.jsonObject
    val b36: JsonObject get() = fixture["b36"]!!.jsonObject

    val projects: List<String?> get() = fixture["stored"]!!.jsonObject["projects"]!!.jsonArray.map { it.jsonPrimitive.content }
    val familyMembers: List<String?> get() = fixture["stored"]!!.jsonObject["familyMembers"]!!.jsonArray.map { it.jsonPrimitive.content }

    val docs: List<StatementDocument> get() = BalancesStatementTestData.statementDocs

    val refund: (String) -> String? = AdvancedReportsTestData.refundSource(AdvancedReportsTestData.transactions)

    /** fixture B36: حساب‌ها و اسناد مرجع به‌علاوهٔ «همکاران» / «مهدی» و انتقال ۴۰۰٬۰۰۰. */
    val b36Accounts: List<Account> by lazy {
        val base = AdvancedReportsTestData.accounts
        base + b36["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, base.size + i) }
    }

    val b36Docs: List<StatementDocument> by lazy {
        val n = AdvancedReportsTestData.transactions.size
        docs + (b36["documents"] as JsonArray).mapIndexed { i, o -> StatementDocumentMapper.fromTransaction(TransactionJsonMapper.fromJson(o.jsonObject, n + i)) }
    }

    fun s(o: JsonObject, k: String): String = o[k]!!.jsonPrimitive.content

    fun list(o: JsonObject, k: String): List<JsonObject> = o[k]!!.jsonArray.map { it.jsonObject }

    fun cells(o: JsonObject, k: String): List<List<String>> = o[k]!!.jsonArray.map { r -> r.jsonArray.map { it.jsonPrimitive.content } }

    /** «۵۸٬۸۶۸٬۰۰۰» / «‎−۶٬۶۰۱٬۰۰۰ ریال» / «-۳،۰۸۰،۰۰۰» / «۰». */
    fun money(text: String): Long {
        val digits = ReportCalendar.latin(text.replace(Regex("[^۰-۹0-9]"), "")).ifEmpty { "0" }.toLong()
        val t = text.replace("\u200e", "").trim()
        return if (t.startsWith("-") || t.startsWith("−")) -digits else digits
    }
}
