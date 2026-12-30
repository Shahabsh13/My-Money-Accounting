package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.CoreCategoryItem
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import kotlin.math.abs
import kotlin.math.floor

/**
 * بخش سرفصلی `bg` هسته (جمع دوره و `addBreakdown`)، روی اسنادی که رشتهٔ تاریخشان (trim و `-`→`/`) در بازه است.
 * WebView: مبلغ غیرعددی جمع دوره را NaN می‌کند (null) و سهم سرفصلی NaN نادیده گرفته می‌شود (`if (value)`).
 *
 * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۴؛ فقط Native): مبلغ غیرعددی صفر شمرده می‌شود (بقیهٔ سند مثل کارمزد و جمع دوره
 * معتبر می‌مانند) و سند در [Result.invalidAmountPositions] پرچم می‌خورد. `webViewNaN = true` رفتار WebView را فقط برای سند
 * آزمون‌ها نگه می‌دارد. دفترکل (`LedgerStep`/`LedgerTotalsCalculator`، قفل تفاضلی با `ledger.js`) دست نخورده است.
 */
object CoreCategoryRules {
    private val canceledStatuses = setOf("bounced", "refunded", "returned", "returned_check", "dishonored")
    private val canceledPattern = Regex("برگشت|مسترد|returned|refund|bounc|dishonor", RegexOption.IGNORE_CASE)

    /** جمع‌ها و سرفصل‌های هر دو طرف. */
    data class Result(
        val periodIncome: Long?,
        val periodExpense: Long?,
        val incomeCategories: List<CoreCategoryItem>,
        val expenseCategories: List<CoreCategoryItem>,
        /** موقعیت اسنادی که مبلغ غیرعددی داشتند و صفر شمرده شدند (پرچم Native؛ در حالت WebView همیشه خالی). */
        val invalidAmountPositions: List<Int> = emptyList(),
    )

    fun compute(
        documents: List<LedgerDocument>,
        splitter: TransactionSplitter,
        webViewNaN: Boolean = false,
        refundSourceCategory: (String) -> String?,
    ): Result {
        val flagged = ArrayList<Int>()
        var periodIncome: Long? = 0L
        var periodExpense: Long? = 0L
        val expenseMap = LinkedHashMap<String, Long>()
        val incomeMap = LinkedHashMap<String, Long>()
        fun add(map: LinkedHashMap<String, Long>, key: String, value: Long?) {
            if (value == null || value == 0L) return
            map[key] = (map[key] ?: 0L) + value
        }
        for (t in documents) {
            val sides = SplitSides.of(t, splitter, refundSourceCategory)
            if (!webViewNaN && sides.split.invalid) flagged += t.position
            val income: Long? = if (webViewNaN && sides.incomeNaN) null else sides.split.income
            val expense: Long? = if (webViewNaN && sides.expenseNaN) null else sides.split.expense
            if (income == 0L && expense == 0L) continue
            periodIncome = periodIncome?.let { p -> income?.let { p + it } }
            periodExpense = periodExpense?.let { p -> expense?.let { p + it } }
            val fee = sides.split.fee
            val feeName = t.feeAccount?.takeIf { it.isNotEmpty() } ?: CategoryScriptRules.FEE_CATEGORY
            val reverse = if (t.isReversal) -1L else 1L
            if (t.isCompound) {
                val status = TodayTransactionRules.jsTrim(t.checkStatus.orEmpty()).lowercase()
                val canceled = t.hasCheck && (t.checkDebtCanceled == true || status in canceledStatuses || canceledPattern.containsMatchIn(status))
                if (canceled) {
                    if (fee != 0L) add(expenseMap, feeName, fee)
                    continue
                }
                t.sources.forEach { leg ->
                    if (!leg.account.isNullOrEmpty() && splitter.groupOf(leg.account, leg.accountId) == "income") add(incomeMap, leg.account, (leg.amount ?: 0L) * reverse)
                }
                t.destinations.forEach { leg ->
                    if (!leg.account.isNullOrEmpty() && splitter.groupOf(leg.account, leg.accountId) == "expense") add(expenseMap, leg.account, (leg.amount ?: 0L) * reverse)
                }
                if (fee != 0L) add(expenseMap, feeName, fee)
                continue
            }
            add(incomeMap, t.category?.takeIf { it.isNotEmpty() } ?: "سایر درآمدها", income)
            if (fee != 0L) add(expenseMap, feeName, fee)
            add(expenseMap, t.category?.takeIf { it.isNotEmpty() } ?: "سایر هزینه‌ها", expense?.let { it - fee })
        }
        return Result(periodIncome, periodExpense, categories(incomeMap, periodIncome), categories(expenseMap, periodExpense), flagged)
    }

    private fun categories(map: Map<String, Long>, total: Long?): List<CoreCategoryItem> = map.entries
        .filter { it.value != 0L }
        .map { (name, amount) ->
            val percent = when {
                total == null -> null
                total == 0L -> 0L
                else -> floor(amount.toDouble() / total * 100 + 0.5).toLong()
            }
            CoreCategoryItem(name, amount, percent)
        }
        .sortedByDescending { abs(it.amount) }
}
