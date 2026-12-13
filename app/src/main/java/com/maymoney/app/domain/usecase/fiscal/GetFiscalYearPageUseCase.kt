package com.maymoney.app.domain.usecase.fiscal

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.FiscalYearPageSource
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.FiscalYearPageRepository
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * دادهٔ فقط-خواندنی صفحهٔ «سال مالی و دوره‌ها» (بند ۶): دوره‌ها، شناسهٔ سال فعال، قالب ارقام و تعداد اسناد از
 * [repository]؛ سرفصل‌ها و مانده‌ی هر سرفصل (`Nr` = `ledger.balanceOf`) از سطل‌های تجمیعی SQL ([LedgerBalanceCalculator]
 * بدون لود همهٔ اسناد). هیچ چیز نمی‌نویسد (نه دورهٔ پیش‌فرض، نه سندی)؛ نما را [FiscalYearPageRules.view] می‌سازد.
 *
 * @param isExplicitRoot `account.parentId === null` صریح (فیلد `extraJson`، از لایهٔ داده).
 * @param logos لوگوهای رسمی بانک (069) برای ردیف‌های «بانک X» تراز آزمایشی (بند ۶-۲)؛ null ⇒ بی‌لوگو.
 */
class GetFiscalYearPageUseCase(
    private val repository: FiscalYearPageRepository,
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
    private val isExplicitRoot: (Account) -> Boolean,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val logos: BankLogoRepository? = null,
) {
    suspend operator fun invoke(today: String): FiscalYearPageSource {
        val list = accounts.accounts()
        val aggregates = ledgerRepository.balanceAggregates()
        val balances = withContext(dispatcher) { LedgerBalanceCalculator.fromAggregates(list, aggregates) }
        return FiscalYearPageSource(
            periods = repository.getPeriods(),
            activeIdRaw = repository.getActiveFiscalYearId(),
            accounts = list,
            balances = balances,
            explicitRootPositions = list.indices.filter { isExplicitRoot(list[it]) }.toSet(),
            documentCount = repository.getDocumentCount(),
            today = today,
            numberFormat = repository.getNumberFormat(),
            bankLogos = bankLogos(list),
        )
    }

    private suspend fun bankLogos(list: List<Account>): Map<String, ByteArray> {
        val source = logos ?: return emptyMap()
        val keys = list.mapNotNull { it.name?.let(ChequePageRules::bankLogoKey) }.toSet()
        return keys.mapNotNull { key -> source.logo(key)?.let { key to it } }.toMap()
    }
}
