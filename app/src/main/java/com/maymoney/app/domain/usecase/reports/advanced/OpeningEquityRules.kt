package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.Loan

/**
 * «سرمایه اولیه (تراز افتتاحیه)» — سرمایهٔ افتتاحیهٔ خودکار (B157)، یک قاعده برای هر جایی که نشان داده یا به کار برده می‌شود:
 * ردیف ۳۰۰۲ «ترازنامه آزمایشی» ([TrialBalanceRules.report]) و کارت «سرمایه» «گزارش مانده ها» ([BalancesRules.groups]).
 *
 * - **Native ([openingEquity]):** رقم ترازکنندهٔ مانده‌های اولیهٔ همهٔ سرفصل‌های **دائم**: بانک + صندوق + دارایی + **اشخاص**
 *   (با علامت؛ منفی = بستانکار) − بدهی − سرمایه − وام‌های `alreadySpent` («تسهیلات اول دوره» که ردیف بدهی خودشان را دارند).
 *   مثبت ⇒ «سرمایه اولیه» بستانکار، منفی ⇒ «کسری سرمایه اولیه». سرفصل‌های موقت (هزینه/درآمد) مانده‌ی افتتاحیه ندارند
 *   (بستن سال آن‌ها را ۰ می‌کند) و گروه ناشناخته جزو دائم‌ها نیست (`FiscalYearPageRules`/`FiscalCloseRules` همین شش گروه دائم).
 *   همهٔ سرفصل‌ها (فعال و غیرفعال) شمرده می‌شوند، چون مانده‌ی اولیهٔ سرفصل غیرفعال هم وجود دارد و ترازنامه ردیفش را می‌کشد.
 * - **WebView ترازنامه (`tq`، [webViewTrialBalance]):** همان، ولی هزینه را بدهکار و درآمد را بستانکار هم می‌شمارد.
 * - **WebView کارت سرمایه (`C` در `tU`، [webViewBalancesCard]):** فقط وقتی جمع سرفصل‌های سرمایه ۰ است:
 *   `max(0, اولیهٔ بانک/صندوق/دارایی − اولیهٔ بدهی − وام‌های alreadySpent)` روی سرفصل‌های فعال — **اشخاص را جا می‌اندازد** و زیر ۰
 *   را ۰ می‌کند؛ پس با ترازنامه نمی‌خواند (کسری سرمایه با اشخاص بستانکار رقمی مثبت می‌شود).
 */
object OpeningEquityRules {
    /** گروه‌های دائم با ماهیت بدهکار (مانده‌ی اولیهٔ مثبت = بدهکار). */
    val DEBIT_PERMANENT_GROUPS: Set<String> = setOf("bank", "cash", "asset", "person")

    /** گروه‌های دائم با ماهیت بستانکار (مانده‌ی اولیهٔ مثبت = بستانکار). */
    val CREDIT_PERMANENT_GROUPS: Set<String> = setOf("liability", "equity")

    private fun spentLoans(loans: List<Loan>): Long = loans.filter { it.alreadySpent == true }.sumOf { it.amount ?: 0L }

    /** سرمایهٔ افتتاحیهٔ Native (B157). */
    fun openingEquity(accounts: List<Account>, loans: List<Loan>): Long = accounts.sumOf { a ->
        val b = a.initialBalance ?: 0L
        when (a.group) { in DEBIT_PERMANENT_GROUPS -> b; in CREDIT_PERMANENT_GROUPS -> -b; else -> 0L }
    } - spentLoans(loans)

    /** `openingNet` ترازنامهٔ WebView (`tq`؛ فقط مستند). */
    fun webViewTrialBalance(accounts: List<Account>, loans: List<Loan>): Long = accounts.sumOf { a ->
        val b = a.initialBalance ?: 0L
        when (a.group) { "bank", "cash", "asset", "person", "expense" -> b; "liability", "income", "equity" -> -b; else -> 0L }
    } - spentLoans(loans)

    /** جایگزین کارت «سرمایه» WebView وقتی جمع سرفصل‌های سرمایه ۰ است (`De` در `C`؛ فقط مستند، بی اشخاص). */
    fun webViewBalancesCard(accounts: List<Account>, loans: List<Loan>): Long {
        val liquid = accounts.filter { it.active == true && (it.group == "bank" || it.group == "cash" || it.group == "asset") }.sumOf { it.initialBalance ?: 0L }
        val owed = accounts.filter { it.active == true && it.group == "liability" }.sumOf { it.initialBalance ?: 0L } + spentLoans(loans)
        return maxOf(0L, liquid - owed)
    }
}
