package com.maymoney.app.domain.usecase

import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.LegacyId

/** مانده‌ی یک حساب با شناسه (معادل `ledger.balanceOf`: اولین ردیف با همان شناسه) یا null. */
class GetAccountBalanceUseCase(private val balances: GetAccountBalancesUseCase) {
    /** ردیف حساب [accountId] یا null اگر نباشد. */
    suspend operator fun invoke(accountId: LegacyId): AccountBalance? = balances().firstOrNull { it.accountId == accountId }
}
