package com.maymoney.app.domain.usecase

import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * مانده و گردش همهٔ حساب‌ها (معادل `ledger.balancesForAll`، با roll-up والد/فرزند و مانده‌ی اولیه) از
 * سطل‌های تجمیعی SQL؛ هیچ‌وقت کل اسناد را لود نمی‌کند. محاسبهٔ نهایی روی [dispatcher] انجام می‌شود.
 */
class GetAccountBalancesUseCase(
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /** یک ردیف برای هر سرفصل، به ترتیب اصلی. */
    suspend operator fun invoke(): List<AccountBalance> {
        val list = accounts.accounts()
        val aggregates = ledgerRepository.balanceAggregates()
        return withContext(dispatcher) { LedgerBalanceCalculator.fromAggregates(list, aggregates) }
    }
}
