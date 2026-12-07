package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.RecentIcon
import com.maymoney.app.domain.model.RecentTransaction
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionExtras
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * «آخرین تراکنش‌ها»: `[...n].sort(Qr desc).slice(0, 5)`. فقط کلیدهای مرتب‌سازی همهٔ اسناد خوانده می‌شود و
 * سپس پنج سند کامل.
 */
class GetRecentTransactionsUseCase(
    private val transactions: TransactionRepository,
    private val accounts: LedgerAccountsSource,
    private val loans: LoanRepository,
    private val logos: BankLogoRepository,
    private val extras: (Transaction) -> TransactionExtras,
) {
    suspend operator fun invoke(limit: Int = 5): List<RecentTransaction> {
        val keys = JsArraySort.sorted(transactions.getSortKeys(), RecentTransactionRules::compareDesc).take(limit)
        if (keys.isEmpty()) return emptyList()
        val byPosition = transactions.getByPositions(keys.map { it.position }).associateBy { it.position }
        val list = accounts.accounts()
        val loanList = loans.getAll()
        val bankLogos = HashMap<String, RecentIcon.Bank?>()
        for (bank in list.filter { it.group == "bank" }) {
            val name = bank.name.orEmpty()
            if (bankLogos.containsKey(name)) continue
            val short = BankCatalog.find(name)?.shortName
            bankLogos[name] = short?.let { s -> logos.logo(s)?.let { RecentIcon.Bank(s, it) } }
        }
        return keys.mapNotNull { byPosition[it.position] }.map { t ->
            val extra = extras(t)
            val account = t.account?.takeIf(String::isNotEmpty) ?: "حساب مبدأ"
            RecentTransaction(
                position = t.position,
                title = if (t.isCompound == true) "سند مرکب" else t.title.orEmpty(),
                kind = RecentTransactionRules.kind(t),
                accountLabel = account,
                amount = t.amount,
                reversalOf = if (t.isReversal == true) t.reversalOfDocNumber?.takeIf(TodayTransactionRules::isTruthy)?.text.orEmpty() else null,
                corrected = TodayTransactionRules.isTruthy(t.reversedByDocNumber),
                date = t.date,
                icon = RecentTransactionRules.icon(t, extra, account, list, loanList) { bankLogos[it] },
            )
        }
    }
}
