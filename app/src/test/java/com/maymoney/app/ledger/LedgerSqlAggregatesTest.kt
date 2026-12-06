package com.maymoney.app.ledger

import com.maymoney.app.data.repository.LedgerRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.usecase.GetAccountBalanceUseCase
import com.maymoney.app.domain.usecase.GetAccountBalancesUseCase
import com.maymoney.app.domain.usecase.GetAccountStatementUseCase
import com.maymoney.app.domain.usecase.GetMonthlyTotalsUseCase
import com.maymoney.app.domain.usecase.GetPeriodTotalsUseCase
import com.maymoney.app.domain.usecase.ledger.AccountStatementCalculator
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.ledger.LedgerTotalsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * مسیر تولیدی (کوئری‌های تجمیعی [com.maymoney.app.data.local.query.LedgerSql] + [LedgerRepositoryImpl] + use caseها)
 * روی SQLite واقعی باید با پیاده‌سازی مرجع خالص و با خروجی JS برابر باشد.
 */
class LedgerSqlAggregatesTest {
    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
    }

    private fun forEachCase(block: suspend (LedgerFixtures.Case, LedgerAccountsSource, LedgerRepositoryImpl, JdbcLedgerDao) -> Unit) = runBlocking {
        for (case in LedgerFixtures.cases) {
            val dao = JdbcLedgerDao(case.transactions)
            assertEquals(case.name, case.transactions.size, dao.count("transactions"))
            block(case, LedgerAccountsSource(FakeAccounts(case.accounts)), LedgerRepositoryImpl(dao, Dispatchers.Unconfined), dao)
        }
    }

    @Test
    fun sqlBalancesEqualPureReferenceAndJs() = forEachCase { case, accounts, repository, dao ->
        assertTrue(case.name, dao.count("transaction_legs") > 0)
        val sql = GetAccountBalancesUseCase(accounts, repository, Dispatchers.Unconfined)()
        assertEquals(case.name, LedgerBalanceCalculator.balancesForAll(case.accounts, case.documents), sql)
        LedgerFixtures.assertBalances("${case.name} (SQL)", case.balances, sql)
        val first = case.accounts.first()
        assertEquals(sql.first(), GetAccountBalanceUseCase(GetAccountBalancesUseCase(accounts, repository, Dispatchers.Unconfined))(first.id!!))
    }

    @Test
    fun sqlStatementsEqualPureReferenceAndJs() = forEachCase { case, accounts, repository, _ ->
        val useCase = GetAccountStatementUseCase(accounts, repository, Dispatchers.Unconfined)
        for (element in case.statements) {
            val o = element.jsonObject
            val (ref, from, to) = LedgerFixtures.statementQuery(o)
            val sql = useCase(ref, from, to)
            assertEquals("${case.name} · ${ref.text}", AccountStatementCalculator.statement(case.accounts, case.documents, ref, from, to), sql)
            LedgerFixtures.assertStatement("${case.name} · ${ref.text} (SQL)", o["result"]!!, sql)
        }
    }

    @Test
    fun sqlMonthlyAndPeriodTotalsEqualPureReferenceAndJs() = forEachCase { case, accounts, repository, _ ->
        val monthly = GetMonthlyTotalsUseCase(accounts, repository, Dispatchers.Unconfined)()
        assertEquals(case.name, LedgerTotalsCalculator.monthly(case.accounts, case.documents), monthly)
        LedgerFixtures.assertMonthly("${case.name} (SQL)", case.monthly, monthly)
        val periods = GetPeriodTotalsUseCase(accounts, repository, Dispatchers.Unconfined)
        for (element in case.periods) {
            val o = element.jsonObject
            val from = o["from"]!!.jsonPrimitive.content
            val to = o["to"]!!.jsonPrimitive.content
            val sql = periods(from, to)
            assertEquals("${case.name} $from..$to", LedgerTotalsCalculator.period(case.accounts, case.documents, from, to), sql)
            LedgerFixtures.assertTotals("${case.name} $from..$to (SQL)", o["totals"]!!.jsonObject, sql, "$from..$to")
        }
    }
}
