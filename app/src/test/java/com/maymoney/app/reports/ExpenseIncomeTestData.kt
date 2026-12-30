package com.maymoney.app.reports

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.reports.advanced.ExpenseIncomeRules
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.File

/**
 * «گزارش هزینه و درآمد» (بند 9-4): مرجع `/reports/expense-income-reference.json` (ساختهٔ `docs/references/item9/reference-pnl.cjs`
 * با اجرای واقعی WebView، امروز ۱۴۰۵/۰۹/۱۹، دادهٔ ساختگی)، کلیدهای لوگوی رسمی بانک از همان فایل WebView (`066-inline.js`) و
 * فیلدهای `extraJson` حساب.
 */
object ExpenseIncomeTestData {
    val fixture: JsonObject by lazy {
        val text = javaClass.getResourceAsStream("/reports/expense-income-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }

    /** `Object.keys(window.__HESABNO_OFFICIAL_BANK_LOGOS)` به ترتیب فایل (cwd آزمون Gradle = `app/`). */
    val logoKeys: List<String> by lazy {
        val file = listOf("../webview-reference/assets/src/scripts/066-inline.js", "../webview-reference/assets/src/scripts/066-inline.js", "webview-reference/assets/src/scripts/066-inline.js")
            .map(::File).first { it.exists() }
        val script = file.readText()
        LegacyJson.parseToJsonElement(script.substring(script.indexOf('{'), script.lastIndexOf('}') + 1)).jsonObject.keys.toList()
    }

    val extra = ExpenseIncomeRules.AccountText { a, k -> AccountExtraFields.text(a, k) }

    fun report(month: Int, year: Int = 1405, items: List<Transaction> = AdvancedReportsTestData.transactions) = ExpenseIncomeRules.report(
        ExpenseIncomeRules.month(year, month), AdvancedReportsTestData.documents(items), AdvancedReportsTestData.accounts, extra, logoKeys,
        AdvancedReportsTestData.refundSource(items),
    )

    /** اسناد ماه [month] از اسناد پیش‌فرض. */
    fun monthDocs(month: Int, year: Int = 1405) = AdvancedReportsTestData.documents(AdvancedReportsTestData.transactions)
        .filter { ExpenseIncomeRules.inMonth(it.document, ExpenseIncomeRules.month(year, month)) }

    /** تفکیک پیش از تصمیم‌های مالک ۲۰۲۶-۱۲-۱۸ (رفتار WebView در B29/B31). */
    fun webViewDrill(month: Int, expenseSide: Boolean, parent: String?) = ExpenseIncomeRules.webViewDrill(
        monthDocs(month).map { it.document }, AdvancedReportsTestData.accounts, expenseSide, parent,
        AdvancedReportsTestData.refundSource(AdvancedReportsTestData.transactions), extra,
    )

    /** روزهای WebView (B30). */
    fun webViewDays(month: Int, year: Int = 1405) = ExpenseIncomeRules.webViewDays(
        monthDocs(month, year), AdvancedReportsTestData.documents(AdvancedReportsTestData.transactions).map { it.document },
        AdvancedReportsTestData.accounts, AdvancedReportsTestData.refundSource(AdvancedReportsTestData.transactions), extra, logoKeys,
    )
}
