package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerSplitAggregates
import com.maymoney.app.domain.model.PeriodTotals

/**
 * جمع درآمد/هزینه/کارمزد/خالص به تفکیک ماه (معادل `reporting.monthly`) و برای یک بازهٔ تاریخ.
 *
 * - کلید ماه: `reporting.dateKey` — هفت نویسهٔ اول تاریخ trim‌شده، یا خود متن، یا «نامشخص»؛
 *   تاریخ بی‌صفر مثل `1405/1/7` کلید `1405/1/` می‌گیرد (همان رفتار JS).
 * - بازه: اسنادی که `String(date || "")` آن‌ها بین [from] و [to] (شامل دو سر، مقایسهٔ رشته‌ای) است؛ جست‌وجوی
 *   سند اصلی برگشت وجه همیشه روی کل اسناد است.
 */
object LedgerTotalsCalculator {
    private const val UNKNOWN_MONTH = "نامشخص"

    /** معادل `reporting.dateKey`. */
    fun dateKey(date: String?): String {
        val text = JsText.trim(date ?: "")
        if (text.length >= 7) return text.substring(0, 7)
        return text.ifEmpty { UNKNOWN_MONTH }
    }

    private class Accumulator(val label: String) {
        var income = 0L
        var expense = 0L
        var fee = 0L
        var count = 0L
        var invalid = false

        fun add(split: TransactionSplit, weight: Long) {
            income += split.income
            expense += split.expense
            fee += split.fee
            count += weight
            if (split.invalid) invalid = true
        }

        fun build() = PeriodTotals(label, income, expense, fee, income - expense, count, invalid)
    }

    /** جست‌وجوی سند اصلی برگشت وجه روی فهرست کامل (همان `allTransactions.find`). */
    fun refundLookup(all: List<LedgerDocument>): (String) -> String? = { number ->
        all.firstOrNull { candidate ->
            !candidate.isReversal && candidate.type == "expense" &&
                ((candidate.documentNumber ?: candidate.id)?.text ?: "undefined") == number
        }?.category
    }

    /** مرجع خالص ماهانه، مرتب با کلید ماه. */
    fun monthly(accounts: List<Account>, documents: List<LedgerDocument>): List<PeriodTotals> {
        val splitter = TransactionSplitter(accounts)
        val lookup = refundLookup(documents)
        val buckets = LinkedHashMap<String, Accumulator>()
        for (t in documents) {
            val key = dateKey(t.date)
            buckets.getOrPut(key) { Accumulator(key) }.add(splitter.split(t, t.amount == null, lookup), 1L)
        }
        return buckets.values.map { it.build() }.sortedBy { it.label }
    }

    /** مرجع خالص بازه. */
    fun period(accounts: List<Account>, documents: List<LedgerDocument>, from: String, to: String): PeriodTotals {
        val splitter = TransactionSplitter(accounts)
        val lookup = refundLookup(documents)
        val total = Accumulator("$from..$to")
        for (t in documents) {
            val date = t.date ?: ""
            if (date < from || date > to) continue
            total.add(splitter.split(t, t.amount == null, lookup), 1L)
        }
        return total.build()
    }

    /** مسیر تجمیعی SQL برای ماهانه (یا با [rangeLabel] غیر null، یک جمع واحد برای بازه). */
    fun fromAggregates(
        accounts: List<Account>,
        aggregates: LedgerSplitAggregates,
        refundSourceCategory: (String) -> String?,
        rangeLabel: String? = null,
    ): List<PeriodTotals> {
        val splitter = TransactionSplitter(accounts)
        val buckets = LinkedHashMap<String, Accumulator>()
        fun bucketOf(date: String?): Accumulator {
            val key = rangeLabel ?: dateKey(date)
            return buckets.getOrPut(key) { Accumulator(key) }
        }
        for (bucket in aggregates.buckets) {
            bucketOf(bucket.document.date).add(
                splitter.split(bucket.document, bucket.missingAmountCount > 0L, refundSourceCategory),
                bucket.documentCount,
            )
        }
        for (t in aggregates.irregularDocuments) {
            bucketOf(t.date).add(splitter.split(t, t.amount == null, refundSourceCategory), 1L)
        }
        for (sum in aggregates.legSums) {
            val (income, expense) = splitter.legContribution(sum)
            val target = bucketOf(sum.date)
            target.income += income
            target.expense += expense
        }
        if (rangeLabel != null && buckets.isEmpty()) bucketOf(null)
        return buckets.values.map { it.build() }.sortedBy { it.label }
    }
}
