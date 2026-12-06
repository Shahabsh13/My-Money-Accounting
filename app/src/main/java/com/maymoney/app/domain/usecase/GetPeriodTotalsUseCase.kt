package com.maymoney.app.domain.usecase

import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.PeriodTotals
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.LedgerTotalsCalculator
import com.maymoney.app.domain.usecase.ledger.RefundSourceResolver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * جمع درآمد/هزینه/کارمزد یک بازه (مثلاً سال مالی): همان `splitTransaction` روی اسنادی که رشتهٔ تاریخشان
 * بین [from] و [to] است (مقایسهٔ رشته‌ای، مثل برش صورت‌حساب)، با `SUM`/`GROUP BY` در SQL.
 */
class GetPeriodTotalsUseCase(
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    /** جمع بازهٔ [from]..[to] (هر دو غیرخالی، شامل دو سر). */
    suspend operator fun invoke(from: String, to: String): PeriodTotals {
        require(from.isNotEmpty() && to.isNotEmpty()) { "period bounds must not be empty" }
        val list = accounts.accounts()
        val aggregates = ledgerRepository.splitAggregates(from, to)
        val refunds = RefundSourceResolver.resolve(aggregates, ledgerRepository)
        return withContext(dispatcher) {
            LedgerTotalsCalculator.fromAggregates(list, aggregates, { refunds[it] }, rangeLabel = "$from..$to").single()
        }
    }

    /** جمع یک سال مالی با `startDate`..`endDate`؛ null اگر یکی از مرزها نباشد. */
    suspend operator fun invoke(fiscalYear: FiscalYear): PeriodTotals? {
        val from = fiscalYear.startDate?.takeIf { it.isNotEmpty() } ?: return null
        val to = fiscalYear.endDate?.takeIf { it.isNotEmpty() } ?: return null
        return invoke(from, to)
    }
}
