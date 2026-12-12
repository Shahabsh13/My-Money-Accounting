package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays
import com.maymoney.app.domain.model.CategoryDonut
import com.maymoney.app.domain.model.CategoryPeriod
import com.maymoney.app.domain.model.CoreCategoryItem
import com.maymoney.app.domain.model.DonutSide
import com.maymoney.app.domain.model.DonutSlice
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter

/**
 * نمودار دایره‌ای دسته‌های خانه (ویجت `chartDonut`): سرفصل‌های `bg` هسته با «امروزِ» تهران، ۷ سرفصل اول، و
 * تصویر هر سرفصل مثل اسکریپت 191. فقط اسناد بازه خوانده می‌شوند.
 */
class GetCategoryDonutUseCase(
    private val transactions: TransactionRepository,
    private val accounts: LedgerAccountsSource,
    private val ledgerRepository: LedgerRepository,
    private val toLedgerDocument: (Transaction) -> LedgerDocument,
) {
    suspend operator fun invoke(period: CategoryPeriod, tehranToday: JalaliDate): CategoryDonut {
        val list = accounts.accounts()
        val splitter = TransactionSplitter(list)
        val dates = JalaliDays.lastDays(tehranToday, period.days)
        val dateSet = dates.toSet()
        val docs = transactions.getBetweenDates(dates.first(), dates.last()).filter { t ->
            val date = t.date
            !date.isNullOrEmpty() && TodayTransactionRules.jsTrim(date).replace('-', '/') in dateSet
        }.map(toLedgerDocument)
        val refundNumbers = docs
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        val refunds = refundNumbers.associateWith { ledgerRepository.refundSourceCategory(it) }
        val core = CoreCategoryRules.compute(docs, splitter) { refunds[it] }
        fun side(total: Long?, items: List<CoreCategoryItem>, group: String) = DonutSide(
            invalidAmountPositions = core.invalidAmountPositions,
            total = total,
            slices = if (total == null || total <= 0L) emptyList() else items.take(MAX_SLICES).map {
                DonutSlice(it.name, it.amount, it.percent, DonutPictureRules.pictureFor(it.name, group, list), DonutPictureRules.isLoan(it.name))
            },
        )
        return CategoryDonut(
            period = period,
            expense = side(core.periodExpense, core.expenseCategories, "expense"),
            income = side(core.periodIncome, core.incomeCategories, "income"),
        )
    }

    private companion object {
        const val MAX_SLICES = 7
    }
}
