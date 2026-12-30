package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.LedgerBalanceAggregates
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerDocumentBucket

/**
 * مانده‌ی همهٔ حساب‌ها با یک گذر — معادل `ledger.balancesForAll` (و برابر `accountBalance` برای هر حساب).
 *
 * دو ورودی دارد که خروجی یکسان می‌دهند:
 * - [balancesForAll] با فهرست کامل اسناد: پیاده‌سازی مرجع خالص؛
 * - [fromAggregates] با سطل‌های SQL ([LedgerBalanceAggregates]): مسیر تولیدی بدون لود همهٔ اسناد.
 *
 * نمایهٔ «نام → حساب‌ها» فقط برای کارایی است؛ برای هر سند همان حساب‌هایی بررسی می‌شوند که ledger.js
 * بررسی می‌کند و گام هر حساب دقیقاً [LedgerStep.apply] است. B156: فیلدهای دارای شناسهٔ پیوند معتبر با نمایهٔ «شناسه → حساب‌ها» (خود
 * و نیاکان) و فیلدهای بی‌شناسه با نام. جمع‌ها Long و دقیق‌اند (JS تا 2^53 دقیق است).
 */
object LedgerBalanceCalculator {
    private class Engine(accounts: List<Account>) {
        val contexts = AccountContext.buildAll(accounts)
        val states = contexts.map { LedgerState(balance = it.initialBalance) }
        val byKey = HashMap<String, MutableList<Int>>()
        val byId = HashMap<String, MutableList<Int>>()
        val tree = contexts.firstOrNull()?.tree
        val receivable = ArrayList<Int>()
        val payable = ArrayList<Int>()
        private val stamp = IntArray(contexts.size)
        private var currentStamp = 0

        init {
            contexts.forEachIndexed { index, context ->
                context.names.forEach { key -> byKey.getOrPut(key) { mutableListOf() }.add(index) }
                context.keys.ids.forEach { id -> byId.getOrPut(id) { mutableListOf() }.add(index) }
            }
            contexts.forEachIndexed { index, context ->
                if (context.isLiquid && context.receivableDocuments) receivable.add(index)
                else if (context.group == "liability" && context.payableDocuments) payable.add(index)
            }
        }

        /** B156: حساب‌هایی که مرجع ([name]، شناسهٔ [id]) به آن‌ها می‌رسد: شناسهٔ معتبر با [byId]، وگرنه نام با [byKey]. */
        fun targets(name: String?, id: String?): List<Int>? {
            val ref = tree?.ref(name, id) ?: return byKey[JsText.nameKey(name)]
            return if (ref.id != null) byId[ref.id] else ref.nameKey.takeIf { it.isNotEmpty() }?.let { byKey[it] }
        }

        /** حساب‌هایی که سند ممکن است لمس کند (همان روند کاندیداهای ledger.js؛ B156: با شناسه‌ها). */
        fun candidates(t: LedgerDocument): List<Int> {
            currentStamp += 1
            val out = ArrayList<Int>()
            fun mark(index: Int) {
                if (stamp[index] == currentStamp) return
                stamp[index] = currentStamp
                out.add(index)
            }
            fun markKey(raw: String?, id: String?) {
                if (JsText.nameKey(raw).isEmpty()) return
                targets(raw, id)?.forEach(::mark)
            }
            markKey(t.account, t.accountId)
            markKey(t.category, t.categoryId)
            markKey(t.destinationAccount, t.destinationAccountId)
            markKey(t.feeAccount, t.feeAccountId)
            if (t.hasCheck) markKey(t.checkLinkedBank, t.checkLinkedBankId)
            if (t.isCompound) {
                t.sources.forEach { markKey(it.account, it.accountId) }
                t.destinations.forEach { markKey(it.account, it.accountId) }
            }
            if (t.method == "check" && t.hasCheck) {
                when (t.type) {
                    "income" -> receivable.forEach(::mark)
                    "expense" -> payable.forEach(::mark)
                }
            }
            if (t.method == "check" || (t.feeAmount ?: 0L) > 0L) {
                AccountContext.SPECIAL_KEYS.forEach { key -> byKey[key]?.forEach(::mark) }
            }
            return out
        }

        fun applyDocument(t: LedgerDocument, weight: Long, amountMissing: Boolean) {
            for (index in candidates(t)) {
                val state = states[index]
                if (LedgerStep.apply(state, contexts[index], t, amountMissing)) state.count += weight
            }
        }

        fun rows(): List<AccountBalance> = contexts.indices.map { index ->
            val context = contexts[index]
            val state = states[index]
            AccountBalance(
                accountId = context.account.id,
                name = context.account.name,
                group = context.account.group,
                balance = state.balance,
                initialBalance = context.initialBalance,
                totalDebits = state.debits,
                totalCredits = state.credits,
                transactionCount = state.count,
                invalidAmount = state.invalid,
            )
        }
    }

    /** مرجع خالص: همهٔ اسناد به ترتیب اصلی. */
    fun balancesForAll(accounts: List<Account>, documents: List<LedgerDocument>): List<AccountBalance> {
        val engine = Engine(accounts)
        for (document in documents) engine.applyDocument(document, 1L, document.amount == null)
        return engine.rows()
    }

    /** مسیر تجمیعی SQL؛ خروجی برابر [balancesForAll] روی همان اسناد. */
    fun fromAggregates(accounts: List<Account>, aggregates: LedgerBalanceAggregates): List<AccountBalance> {
        val engine = Engine(accounts)
        for (bucket: LedgerDocumentBucket in aggregates.simpleBuckets) {
            engine.applyDocument(bucket.document, bucket.documentCount, bucket.missingAmountCount > 0L)
        }
        for (document in aggregates.irregularDocuments) engine.applyDocument(document, 1L, document.amount == null)
        for (sum in aggregates.compoundLegSums) {
            if (sum.account.isNullOrEmpty()) continue
            val targets = engine.targets(sum.account, sum.accountId) ?: continue
            for (index in targets) {
                val state = engine.states[index]
                val group = engine.contexts[index].group
                val missing = sum.missingAmountCount > 0L
                if (sum.isSource) LedgerStep.applySourceLeg(state, group, sum.isReversal, sum.amount, missing)
                else LedgerStep.applyDestinationLeg(state, group, sum.isReversal, sum.amount, missing)
            }
        }
        for (signature in aggregates.compoundSignatures) {
            val touched = LinkedHashSet<Int>()
            signature.legAccounts.forEachIndexed { i, raw ->
                if (raw.isEmpty()) return@forEachIndexed
                engine.targets(raw, signature.legAccountIds.getOrNull(i))?.let(touched::addAll)
            }
            if (signature.positiveFeeSum > 0L) {
                engine.targets(signature.feeAccountRef, signature.feeAccountRefId)?.forEach { index ->
                    val context = engine.contexts[index]
                    if (LedgerStep.applyCompoundFee(
                            engine.states[index], context, signature.isReversal, signature.feeAccountRef, signature.positiveFeeSum, signature.feeAccountRefId,
                        )
                    ) {
                        touched.add(index)
                    }
                }
            }
            for (index in touched) engine.states[index].count += signature.documentCount
        }
        return engine.rows()
    }
}
