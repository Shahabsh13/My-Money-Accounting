package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.usecase.ledger.TransactionSplit
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter

/**
 * نتیجهٔ `Cs` با جای NaN: [TransactionSplitter] فقط می‌گوید مبلغ نامعتبر بود ([TransactionSplit.invalid])؛ این‌جا
 * با همان شاخه‌ها معلوم می‌شود NaN در درآمد نشسته یا هزینه.
 */
data class SplitSides(val split: TransactionSplit, val incomeNaN: Boolean, val expenseNaN: Boolean) {
    companion object {
        fun of(t: LedgerDocument, splitter: TransactionSplitter, refundSourceCategory: (String) -> String?): SplitSides {
            val split = splitter.split(t, t.amount == null, refundSourceCategory)
            if (!split.invalid) return SplitSides(split, incomeNaN = false, expenseNaN = false)
            val expense = nanLandsInExpense(t, splitter)
            return SplitSides(split, incomeNaN = !expense, expenseNaN = expense)
        }

        private fun nanLandsInExpense(t: LedgerDocument, splitter: TransactionSplitter): Boolean {
            val group = if (!t.category.isNullOrEmpty()) splitter.groupOf(t.category, t.categoryId) else null
            val person = splitter.groupOf(t.category ?: "", t.categoryId) == "person"
            return when (t.type) {
                "income" -> !(group == "income" || (group.isNullOrEmpty() && !person && !t.isReversal))
                "expense" -> group == "expense" || (group.isNullOrEmpty() && !person && !t.isReversal)
                else -> false
            }
        }
    }
}
