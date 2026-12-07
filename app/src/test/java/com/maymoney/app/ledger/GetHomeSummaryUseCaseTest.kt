package com.maymoney.app.ledger

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.repository.LedgerRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.usecase.GetAccountBalancesUseCase
import com.maymoney.app.domain.usecase.GetHomeSummaryUseCase
import com.maymoney.app.domain.usecase.GetPeriodTotalsUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.ledger.LedgerTotalsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اعداد hero خانه روی SQLite واقعی (همان کوئری‌های تولیدی) باید با مرجع خالص ماهانه/روزانه و قواعد فیلتر
 * بانک/صندوق کامپوننت داشبورد WebView برابر باشند.
 */
class GetHomeSummaryUseCaseTest {
    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
    }

    private fun useCaseFor(case: LedgerFixtures.Case): GetHomeSummaryUseCase {
        val accounts = LedgerAccountsSource(FakeAccounts(case.accounts))
        val repository = LedgerRepositoryImpl(JdbcLedgerDao(case.transactions), Dispatchers.Unconfined)
        return GetHomeSummaryUseCase(
            accounts,
            GetPeriodTotalsUseCase(accounts, repository, Dispatchers.Unconfined),
            GetAccountBalancesUseCase(accounts, repository, Dispatchers.Unconfined),
            AccountExtraFields::isCashType,
        )
    }

    @Test
    fun monthTotalsEqualTheMonthlyReferenceForEveryMonth() = runBlocking {
        var checked = 0
        for (case in LedgerFixtures.cases) {
            val useCase = useCaseFor(case)
            for (month in LedgerTotalsCalculator.monthly(case.accounts, case.documents)) {
                if (!Regex("""\d{4}/\d{2}""").matches(month.label)) continue
                val home = useCase("${month.label}/01")
                assertEquals("${case.name} ${month.label} income", month.income, home.monthIncome)
                assertEquals("${case.name} ${month.label} expense", month.expense, home.monthExpense)
                checked++
            }
        }
        assertTrue("fixtures must contain dated months", checked > 0)
    }

    @Test
    fun todayTotalsEqualAOneDayPeriodAndBalancesFollowTheDashboardFilters() = runBlocking {
        for (case in LedgerFixtures.cases) {
            val useCase = useCaseFor(case)
            val day = case.documents.mapNotNull { it.date }.firstOrNull { Regex("""\d{4}/\d{2}/\d{2}""").matches(it) } ?: continue
            val home = useCase(day)
            val reference = LedgerTotalsCalculator.period(case.accounts, case.documents, day, day)
            assertEquals("${case.name} today income", reference.income, home.todayIncome)
            assertEquals("${case.name} today expense", reference.expense, home.todayExpense)

            val balances = LedgerBalanceCalculator.balancesForAll(case.accounts, case.documents)
            var bank = 0L
            var cash = 0L
            case.accounts.forEachIndexed { i, account ->
                if (account.active == false) return@forEachIndexed
                if (account.group == "bank") bank += balances[i].balance
                if (account.group == "cash" || AccountExtraFields.isCashType(account)) cash += balances[i].balance
            }
            assertEquals("${case.name} bank", bank, home.bankBalance)
            // ze: هر سرفصل بانکی فعال یک ردیف، به ترتیب، و جمعشان همان مانده‌ی بانک.
            val banks = case.accounts.indices.filter { case.accounts[it].active != false && case.accounts[it].group == "bank" }
            assertEquals("${case.name} bank rows", banks.map { balances[it].balance }, home.banks.map { it.balance })
            assertEquals("${case.name} bank names", banks.map { case.accounts[it].name.orEmpty() }, home.banks.map { it.name })
            assertEquals("${case.name} bank rows total", bank, home.banks.sumOf { it.balance })
            assertEquals("${case.name} cash", cash, home.cashBalance)

            // gk: سرفصل‌های person با active درست؛ مثبت طلب و منفی بدهی.
            var receivables = 0L
            var payables = 0L
            case.accounts.forEachIndexed { i, account ->
                if (account.group != "person" || account.active != true) return@forEachIndexed
                val balance = balances[i].balance
                if (balance > 0) receivables += balance else if (balance < 0) payables += -balance
            }
            assertEquals("${case.name} person receivables", receivables, home.personReceivables)
            assertEquals("${case.name} person payables", payables, home.personPayables)
        }
    }

    @Test
    fun cashTypeIsReadFromExtraJsonExactly() {
        val base = LedgerFixtures.cases.first().accounts.first()
        assertTrue(AccountExtraFields.isCashType(base.copy(extraJson = """{"type":"cash"}""")))
        assertFalse(AccountExtraFields.isCashType(base.copy(extraJson = """{"type":"Cash"}""")))
        assertFalse(AccountExtraFields.isCashType(base.copy(extraJson = """{"type":1}""")))
        assertFalse(AccountExtraFields.isCashType(base.copy(extraJson = "{broken")))
        assertFalse(AccountExtraFields.isCashType(base.copy(extraJson = null)))
    }
}
