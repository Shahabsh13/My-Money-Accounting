package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays
import com.maymoney.app.domain.model.CategoryBars
import com.maymoney.app.domain.model.CategoryBarsSide
import com.maymoney.app.domain.model.CategoryPeriod
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter

/**
 * نمودار افقی سرفصل‌های خانه (ویجت `chartCategoryBars`): جمع بالای فهرست از `bg` هسته با «امروزِ» تهران
 * (`Rt`) و ردیف‌ها از اسکریپت 159 با «امروزِ» محلی دستگاه (`new Date()`)؛ اگر 159 ردیفی نداشت، فهرست هسته.
 * فقط اسناد بازه خوانده می‌شوند (به‌علاوهٔ سند اصلی اسناد برگشتی).
 */
class GetCategoryBarsUseCase(
    private val transactions: TransactionRepository,
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
    private val toLedgerDocument: (Transaction) -> LedgerDocument,
) {
    suspend operator fun invoke(period: CategoryPeriod, tehranToday: JalaliDate, localToday: JalaliDate): CategoryBars {
        val list = accounts.accounts()
        val splitter = TransactionSplitter(list)
        val coreDates = JalaliDays.lastDays(tehranToday, period.days).toSet()
        val localDates = JalaliDays.lastDays(localToday, period.days).toSet()
        val all = coreDates + localDates
        val docs = transactions.getBetweenDates(all.min(), all.max())

        val coreDocs = docs.filter { t ->
            val date = t.date
            !date.isNullOrEmpty() && TodayTransactionRules.jsTrim(date).replace('-', '/') in coreDates
        }.map(toLedgerDocument)
        val refundNumbers = coreDocs
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        val refunds = refundNumbers.associateWith { ledgerRepository.refundSourceCategory(it) }
        val core = CoreCategoryRules.compute(coreDocs, splitter) { refunds[it] }

        val scriptDocs = docs.filter { CategoryScriptRules.normalizedDate(it.date) in localDates }.map(toLedgerDocument)
        val sources = HashMap<String, LedgerDocument?>()
        val reversalSource: (LedgerDocument) -> LedgerDocument? = { t ->
            val key = t.reversalOfDocNumber!!.text
            sources[key]
        }
        for (t in scriptDocs) {
            if (!t.isReversal) continue
            val key = t.reversalOfDocNumber?.text ?: continue
            if (key !in sources) sources[key] = transactions.findFirstNonReversalByDocumentKey(key)?.let(toLedgerDocument)
        }
        val expense159 = CategoryScriptRules.categoryTotals(scriptDocs, list, expense = true, reversalSource)
        val income159 = CategoryScriptRules.categoryTotals(scriptDocs, list, expense = false, reversalSource)
        return CategoryBars(
            period = period,
            expense = CategoryBarsSide(core.periodExpense, expense159.items, expense159.total, core.expenseCategories, core.invalidAmountPositions),
            income = CategoryBarsSide(core.periodIncome, income159.items, income159.total, core.incomeCategories, core.invalidAmountPositions),
        )
    }
}
