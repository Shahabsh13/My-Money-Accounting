package com.maymoney.app.ledger

import com.maymoney.app.domain.usecase.ledger.AccountStatementCalculator
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.ledger.LedgerState
import com.maymoney.app.domain.usecase.ledger.LedgerStep
import com.maymoney.app.domain.usecase.ledger.AccountContext
import com.maymoney.app.domain.usecase.ledger.JsText
import com.maymoney.app.domain.usecase.ledger.LedgerTotalsCalculator
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * آزمون تفاضلی Kotlin ⇄ JS: پیاده‌سازی مرجع خالص Kotlin روی همان داده باید دقیقاً همان اعدادی را بدهد که
 * `ledger.balancesForAll`، `reporting.statement`، `reporting.monthly` و `reports.splitTransaction` در Node دادند.
 */
class LedgerJsDifferentialTest {
    @Test
    fun balancesEqualJsBalancesForAll() {
        for (case in LedgerFixtures.cases) {
            LedgerFixtures.sanity(case)
            LedgerFixtures.assertBalances(case.name, case.balances, LedgerBalanceCalculator.balancesForAll(case.accounts, case.documents))
        }
    }

    @Test
    fun singlePassEqualsPerAccountLoop() {
        for (case in LedgerFixtures.cases) {
            val rows = LedgerBalanceCalculator.balancesForAll(case.accounts, case.documents)
            AccountContext.buildAll(case.accounts).forEachIndexed { i, context ->
                val state = LedgerState(balance = context.initialBalance)
                for (t in case.documents) if (LedgerStep.apply(state, context, t)) state.count += 1
                assertEquals("${case.name} #$i balance", state.balance, rows[i].balance)
                assertEquals("${case.name} #$i count", state.count, rows[i].transactionCount)
                assertEquals("${case.name} #$i debits", state.debits, rows[i].totalDebits)
                assertEquals("${case.name} #$i credits", state.credits, rows[i].totalCredits)
                assertEquals("${case.name} #$i invalid", state.invalid, rows[i].invalidAmount)
            }
        }
    }

    @Test
    fun statementsEqualJsStatement() {
        var checked = 0
        for (case in LedgerFixtures.cases) {
            for (element in case.statements) {
                val o = element.jsonObject
                val (ref, from, to) = LedgerFixtures.statementQuery(o)
                val actual = AccountStatementCalculator.statement(case.accounts, case.documents, ref, from, to)
                LedgerFixtures.assertStatement("${case.name} · ${ref.text} [$from..$to]", o["result"]!!, actual)
                checked++
            }
        }
        assertEquals(true, checked > 100)
    }

    @Test
    fun monthlyAndPeriodTotalsEqualJs() {
        for (case in LedgerFixtures.cases) {
            LedgerFixtures.assertMonthly(case.name, case.monthly, LedgerTotalsCalculator.monthly(case.accounts, case.documents))
            for (element in case.periods) {
                val o = element.jsonObject
                val from = o["from"]!!.jsonPrimitive.content
                val to = o["to"]!!.jsonPrimitive.content
                LedgerFixtures.assertTotals(
                    "${case.name} · $from..$to", o["totals"]!!.jsonObject,
                    LedgerTotalsCalculator.period(case.accounts, case.documents, from, to), "$from..$to",
                )
            }
        }
    }

    @Test
    fun jsTrimAndNameKeyMatchJs() {
        assertEquals("فروش", JsText.nameKey("\uFEFF فروش\u00A0\u2003"))
        assertEquals("cash box", JsText.nameKey("  Cash Box\n"))
        assertEquals("", JsText.nameKey(null))
        assertEquals("1405/1/", LedgerTotalsCalculator.dateKey(" 1405/1/7 "))
        assertEquals("نامشخص", LedgerTotalsCalculator.dateKey(null))
        assertEquals("1405", LedgerTotalsCalculator.dateKey("1405"))
        assertEquals(true, LedgerStep.isCanceledCheck(true, "DISHONORED", null))
        assertEquals(true, LedgerStep.isCanceledCheck(true, "چک برگشتی", null))
        assertEquals(false, LedgerStep.isCanceledCheck(false, "bounced", true))
        assertEquals(true, LedgerStep.isCanceledCheck(true, "cleared", true))
        assertEquals(5, LedgerFixtures.cases.size)
        assertEquals(true, LedgerFixtures.cases.all { it.balances.jsonArray.size == it.accounts.size })
    }
}
