package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountLinkField
import com.maymoney.app.domain.model.AccountLinkTarget
import com.maymoney.app.domain.model.CompoundLegSum
import com.maymoney.app.domain.model.LedgerDocument

/**
 * تفکیک سند به درآمد/هزینه/کارمزد — معادل `reports.splitTransaction` (Cs هسته):
 * - کارمزد `Number(feeAmount) || 0`؛ اگر مثبت به هزینه با علامت برگشتی؛ `fee` همیشه `feeAmount * sign`؛
 * - چک برگشتی/مسترد ⇒ فقط کارمزد؛
 * - سند مرکب: ردیف مبدأ با گروه «income» درآمد و ردیف مقصد با گروه «expense» هزینه (`Number(amount) || 0`)؛
 * - رسید برگشت وجه: گروه از `refundCategoryGroup` یا دستهٔ سند اصلی (جست‌وجو روی کل اسناد)؛
 * - درآمد/هزینه بر اساس گروه دسته، شخص بودن و برگشتی بودن؛ چک «bounced» حساب نمی‌شود.
 *
 * گروه حساب با نام از [AccountTree.byNameLower] (آخرین حساب هم‌نام) خوانده می‌شود، مثل `accountGroup`. **B156:** فیلدی که شناسهٔ
 * پیوند معتبر دارد گروه همان سرفصل را می‌گیرد (پس «مسکن» هزینه و «مسکن» درآمد قاطی نمی‌شوند)؛ فقط فیلد بی‌شناسه با نام.
 */
class TransactionSplitter(accounts: List<Account>) {
    /** درخت سرفصل‌ها (B156: برای تطبیق با شناسه در قواعد دیگر هم به کار می‌رود). */
    val tree = AccountTree(accounts)
    private val hasAccounts = accounts.isNotEmpty()
    private val refundResolver by lazy { AccountLinkResolver(accounts.map { AccountLinkTarget(it.id?.text, it.name, it.group) }) }

    /** گروه حساب با نام (null برای نام خالی یا ناموجود). */
    fun groupOf(name: String?): String? = tree.groupOf(name, hasAccounts)

    /** B156: گروه فیلد با شناسهٔ پیوند [id] (اگر معتبر است) وگرنه با نام. */
    fun groupOf(name: String?, id: String?): String? = tree.groupOf(name, id, hasAccounts)

    /**
     * تفکیک [t]. [amountMissing] یعنی مبلغ غیرعددی در سند/سطل بود؛ [t].amount جمع مبالغ عددی است.
     * [refundSourceCategory] دستهٔ سند اصلی برگشت وجه را با شمارهٔ متنی سند برمی‌گرداند.
     */
    fun split(t: LedgerDocument, amountMissing: Boolean, refundSourceCategory: (String) -> String?): TransactionSplit {
        var income = 0L
        var expense = 0L
        var invalid = false
        val feeAmount = t.feeAmount ?: 0L
        val sign = if (t.isReversal) -1L else 1L
        if (feeAmount > 0L) expense += feeAmount * sign
        fun result() = TransactionSplit(income, expense, feeAmount * sign, invalid)
        fun raw(): Long { if (amountMissing) invalid = true; return t.amount ?: 0L }
        fun coerced(): Long = t.amount ?: 0L

        if (LedgerStep.isCanceledCheck(t.hasCheck, t.checkStatus, t.checkDebtCanceled)) return result()

        if (t.isCompound) {
            for (source in t.sources) {
                if (source.account.isNullOrEmpty()) continue
                if (groupOf(source.account, source.accountId) == "income") income += (if (t.isReversal) -1 else 1) * (source.amount ?: 0L)
            }
            for (destination in t.destinations) {
                if (destination.account.isNullOrEmpty()) continue
                if (groupOf(destination.account, destination.accountId) == "expense") expense += (if (t.isReversal) -1 else 1) * (destination.amount ?: 0L)
            }
            return result()
        }

        val notBounced = !t.hasCheck || t.checkStatus != "bounced"
        if (t.isRefundReceipt && t.type == "income") {
            var refundGroup = t.refundCategoryGroup
            if (refundGroup.isNullOrEmpty() && t.reversalOfDocNumber != null) {
                val category = refundSourceCategory(t.reversalOfDocNumber.text)
                // B156: سند اصلی همیشه سند هزینه است؛ نام دستهٔ آن با همان قاعدهٔ پیوند سند هزینه (AccountLinkResolver) به سرفصل
                // می‌رسد، پس «مسکن» هزینه گروه هزینه می‌گیرد نه سرفصل هم‌نام درآمد. مبهم ⇒ با نام مثل پیش.
                if (!category.isNullOrEmpty()) refundGroup = groupOf(category, refundResolver.resolve(category, null, AccountLinkField.CATEGORY, "expense"))
            }
            if (refundGroup == "expense" || refundGroup.isNullOrEmpty()) expense -= coerced()
            else if (refundGroup == "income") income += coerced()
            return result()
        }

        if (t.type == "income") {
            val group = if (!t.category.isNullOrEmpty()) groupOf(t.category, t.categoryId) else null
            val asIncome = group == "income" || (group.isNullOrEmpty() && !isPerson(t.category, t.categoryId) && !t.isReversal)
            if (asIncome) {
                if (notBounced) income += raw()
            } else if ((group == "expense" || t.isReversal) && notBounced) {
                expense -= raw()
            }
        } else if (t.type == "expense") {
            val group = if (!t.category.isNullOrEmpty()) groupOf(t.category, t.categoryId) else null
            val asExpense = group == "expense" || (group.isNullOrEmpty() && !isPerson(t.category, t.categoryId) && !t.isReversal)
            if (asExpense) {
                if (notBounced) expense += raw()
            } else if ((group == "income" || t.isReversal) && notBounced) {
                income -= raw()
            }
        }
        return result()
    }

    /** سهم یک جمع ردیف سند مرکب (مسیر SQL)؛ چک برگشتی هیچ سهمی ندارد. خروجی: (درآمد، هزینه). */
    fun legContribution(sum: CompoundLegSum): Pair<Long, Long> {
        if (LedgerStep.isCanceledCheck(sum.hasCheck, sum.checkStatus, sum.checkDebtCanceled)) return 0L to 0L
        if (sum.account.isNullOrEmpty()) return 0L to 0L
        val signed = (if (sum.isReversal) -1 else 1) * sum.amount
        val group = groupOf(sum.account, sum.accountId)
        return when {
            sum.isSource && group == "income" -> signed to 0L
            !sum.isSource && group == "expense" -> 0L to signed
            else -> 0L to 0L
        }
    }

    private fun isPerson(name: String?, id: String?): Boolean = groupOf(name ?: "", id) == "person"
}
