package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.TransactionAdvancedFilter
import com.maymoney.app.domain.model.TransactionFilterOptions
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.model.TransactionListIcon
import com.maymoney.app.domain.model.TransactionListIndex
import com.maymoney.app.domain.model.TransactionListItem
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.home.BankCatalog
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * فهرست «دفتر تراکنش‌ها و اسناد» (مرحلهٔ ۵ج، فقط-خواندنی) در دو گام تا هرگز همهٔ اسناد کامل خوانده نشوند:
 * [index] فقط ستون‌های سبک را می‌خواند، فیلتر/جست‌وجو و گروه‌بندی روز را انجام می‌دهد؛ [page] فقط اسناد یک صفحه
 * را با `getByPositions` کامل می‌خواند و کارت می‌سازد.
 */
class GetTransactionListUseCase(
    private val list: TransactionListRepository,
    private val transactions: TransactionRepository,
    private val accounts: LedgerAccountsSource,
    private val logos: BankLogoRepository,
) {
    /**
     * نمایهٔ زبانهٔ [filter]، جست‌وجوی [query] (متن خام کادر جست‌وجو) و «فیلتر تراکنش» [advanced] (فاز C، C-1c؛ شرط‌های `W` در
     * `ke`). ستون‌های فیلتر فقط وقتی فیلتری فعال است خوانده می‌شوند.
     */
    suspend fun index(
        filter: TransactionListFilter,
        query: String,
        advanced: TransactionAdvancedFilter = TransactionAdvancedFilter.DEFAULT,
    ): TransactionListIndex {
        val keys = list.getListKeys()
        val terms = TransactionListRules.searchTerms(query)
        val found = terms?.let { (raw, ascii, digits) -> list.searchPositions(raw, ascii, digits) }
        val fields = if (TransactionFilterRules.activeCount(advanced) > 0) list.getFilterFields().associateBy { it.position } else null
        val min = TransactionFilterRules.amountBound(advanced.minAmount)
        val max = TransactionFilterRules.amountBound(advanced.maxAmount)
        val filtered = keys.filter { key ->
            (found == null || key.position in found) && TransactionListRules.matches(key, filter) &&
                (fields == null || fields[key.position]?.let { TransactionFilterRules.matches(it, advanced, min, max) } == true)
        }
        return TransactionListIndex(
            entries = TransactionListRules.entries(filtered),
            // مثل WebView (seed9): «N سند مالی…» با زبانه و جست‌وجو تغییر نمی‌کند و تعداد کل اسناد است.
            count = keys.size,
            reversalCount = keys.count { it.isReversal == true },
        )
    }

    /** فاز C (C-1c): گزینه‌های «انتخاب پروژه»/«انتخاب اعضا» نمای پیشرفته از همهٔ اسناد (`F9`). */
    suspend fun filterOptions(): TransactionFilterOptions = TransactionFilterRules.options(list.getFilterFields())

    /** کارت‌های اسناد [positions] به همان ترتیب. */
    suspend fun page(positions: List<Int>): List<TransactionListItem> {
        if (positions.isEmpty()) return emptyList()
        val byPosition = transactions.getByPositions(positions).associateBy { it.position }
        val accountList = accounts.accounts()
        val logoCache = HashMap<String, ByteArray?>()
        return positions.mapNotNull { byPosition[it] }.map { t ->
            val bank = BankCatalog.find(t.account) ?: BankCatalog.find(t.destinationAccount)
            val kind = TransactionListRules.kind(t)
            // اسکریپت 129 آیکون همهٔ کارت‌های غیروامی را با شکلک طرف حساب (یا 📉/📈) جایگزین می‌کند؛ لوگو و نشانهٔ نوع فقط برای وام.
            val counterparty = TransactionListRules.counterpartyIcon(t, accountList)
            val icon = when {
                counterparty != null -> TransactionListIcon.Emoji(counterparty)
                bank != null -> TransactionListIcon.Bank(
                    bank.shortName,
                    logoCache.getOrPut(bank.shortName) { logos.logo(bank.shortName) },
                    bank.background,
                )
                else -> TransactionListRules.emoji(t, accountList)?.let { TransactionListIcon.Emoji(it) }
                    ?: TransactionListIcon.Kind(kind, t.isCompound == true)
            }
            val fee = t.feeAmount
            val hasFee = fee != null && fee > 0
            TransactionListItem(
                position = t.position,
                title = TransactionListRules.title(t),
                kind = kind,
                amount = if (hasFee) t.amount?.plus(fee ?: 0) else t.amount,
                hasFee = hasFee,
                isCompound = t.isCompound == true,
                reversalOf = if (t.isReversal == true) t.reversalOfDocNumber?.text.orEmpty() else null,
                correctedBy = t.reversedByDocNumber?.takeIf(TodayTransactionRules::isTruthy)?.text,
                checkStatus = if (t.method == "check") TransactionListRules.checkStatusLabel(t) else null,
                incomeCheck = t.type == "income",
                icon = icon,
                // B192 (N17): WebView (`067-inline.js`، `hesabno-tx-project-chip`/`-family-chip`) این دو را روی ردیف بسته نشان می‌دهد.
                project = t.project?.trim()?.takeIf { it.isNotEmpty() },
                familyMember = t.familyMember?.trim()?.takeIf { it.isNotEmpty() },
            )
        }
    }
}
