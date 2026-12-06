package com.maymoney.app.domain.usecase

import com.maymoney.app.domain.model.PeriodTotals
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.LedgerTotalsCalculator
import com.maymoney.app.domain.usecase.ledger.RefundSourceResolver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** سری ماهانهٔ درآمد/هزینه/کارمزد/خالص (معادل `reporting.monthly`) از سطل‌های تجمیعی SQL. */
class GetMonthlyTotalsUseCase(
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /** ماه‌ها مرتب با کلید «YYYY/MM». */
    suspend operator fun invoke(): List<PeriodTotals> {
        val list = accounts.accounts()
        val aggregates = ledgerRepository.splitAggregates(null, null)
        val refunds = RefundSourceResolver.resolve(aggregates, ledgerRepository)
        return withContext(dispatcher) { LedgerTotalsCalculator.fromAggregates(list, aggregates, { refunds[it] }) }
    }
}
