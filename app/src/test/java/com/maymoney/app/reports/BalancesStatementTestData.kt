package com.maymoney.app.reports

import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.StatementDocumentMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.StatementDocument
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * بند 9-5: مرجع `/reports/balances-statement-reference.json` (ساختهٔ `docs/references/item9/reference-balances.cjs` با اجرای واقعی
 * WebView، امروز ۱۴۰۵/۰۹/۱۹، دادهٔ ساختگی): «گزارش مانده ها» (`tU`) و «صورتحساب و گردش» (`mS`)، به‌علاوهٔ وام‌ها و اقساط seed.
 * اسناد و حساب‌ها همان مرجع 9-1 ([AdvancedReportsTestData]).
 */
object BalancesStatementTestData {
    const val TODAY = "1405/09/19"

    val fixture: JsonObject by lazy {
        val text = javaClass.getResourceAsStream("/reports/balances-statement-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    val loans: List<Loan> by lazy { fixture["stored"]!!.jsonObject["loans"]!!.jsonArray.mapIndexed { i, o -> LoanJsonMapper.fromJson(o.jsonObject, i) } }

    val installments: List<Installment> by lazy {
        fixture["stored"]!!.jsonObject["installments"]!!.jsonArray.mapIndexed { i, o -> InstallmentJsonMapper.fromJson(o.jsonObject, i) }
    }

    val statementDocs: List<StatementDocument> by lazy { AdvancedReportsTestData.transactions.map(StatementDocumentMapper::fromTransaction) }

    val ledgerDocs get() = statementDocs.map { it.report.document }
}
