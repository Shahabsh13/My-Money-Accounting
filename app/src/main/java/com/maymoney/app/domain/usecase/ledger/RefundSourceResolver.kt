package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.LedgerSplitAggregates
import com.maymoney.app.domain.repository.LedgerRepository

/**
 * پیش‌خوان دستهٔ سند اصلی رسیدهای برگشت وجهی که `refundCategoryGroup` ندارند (فقط همین رسیدها؛ نادرند)،
 * تا تفکیک تجمیعی بدون جست‌وجو در کل اسناد انجام شود.
 */
object RefundSourceResolver {
    /** نگاشت «شمارهٔ متنی سند اصلی ← دسته» برای همهٔ رسیدهای نیازمند جست‌وجو در [aggregates]. */
    suspend fun resolve(aggregates: LedgerSplitAggregates, repository: LedgerRepository): Map<String, String?> {
        val numbers = LinkedHashSet<String>()
        val documents = aggregates.buckets.map { it.document } + aggregates.irregularDocuments
        for (t in documents) {
            if (t.isRefundReceipt && t.type == "income" && !t.isCompound && t.refundCategoryGroup.isNullOrEmpty()) {
                t.reversalOfDocNumber?.let { numbers.add(it.text) }
            }
        }
        return numbers.associateWith { repository.refundSourceCategory(it) }
    }
}
