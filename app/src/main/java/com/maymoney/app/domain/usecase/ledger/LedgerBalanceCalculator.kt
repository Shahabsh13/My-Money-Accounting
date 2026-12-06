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
 * بررسی می‌کند و گام هر حساب دقیقاً [LedgerStep.apply] است. جمع‌ها Long و دقیق‌اند (JS تا 2^53 دقیق است).
 */
object LedgerBalanceCalculator {
    private class Engine(accounts: List<Account>) {
        val contexts = AccountContext.buildAll(accounts)
        val states = contexts.map { LedgerState(balance = it.initialBalance) }
        val byKey = HashMap<String, MutableList<Int>>()
        val receivable = ArrayList<Int>()
        val payable = ArrayList<Int>()
        private val stamp = IntArray(contexts.size)
        private var currentStamp = 0

        init {
            contexts.forEachIndexed { index, context ->
                context.names.forEach { key -> byKey.getOrPut(key) { mutableListOf() }.add(index) }
            }
            contexts.forEachIndexed { index, context ->
                if (context.isLiquid && context.receivableDocuments) receivable.add(index)
                else if (context.group == "liability" && context.payableDocuments) payable.add(index)
            }
        }

        /** حساب‌هایی که سند ممکن است لمس کند (همان روند کاندیداهای ledger.js). */
        fun candidates(t: LedgerDocument): List<Int> {
            currentStamp += 1
            val out = ArrayList<Int>()
            fun mark(index: Int) {
                if (stamp[index] == currentStamp) return
                stamp[index] = currentStamp
                out.add(index)
            }
            fun markKey(raw: String?) {
                val key = JsText.nameKey(raw)
                if (key.isEmpty()) return
                byKey[key]?.forEach(::mark)
            }
            markKey(t.account)
            markKey(t.category)
            markKey(t.destinationAccount)
            markKey(t.feeAccount)
            if (t.hasCheck) markKey(t.checkLinkedBank)
            if (t.isCompound) {
                t.sources.forEach { markKey(it.account) }
                t.destinations.forEach { markKey(it.account) }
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
            val targets = engine.byKey[JsText.nameKey(sum.account)] ?: continue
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
            for (raw in signature.legAccounts) {
                if (raw.isEmpty()) continue
                engine.byKey[JsText.nameKey(raw)]?.let(touched::addAll)
            }
            if (signature.positiveFeeSum > 0L) {
                engine.byKey[JsText.nameKey(signature.feeAccountRef)]?.forEach { index ->
                    val context = engine.contexts[index]
                    if (LedgerStep.applyCompoundFee(engine.states[index], context, signature.isReversal, signature.feeAccountRef, signature.positiveFeeSum)) {
                        touched.add(index)
                    }
                }
            }
            for (index in touched) engine.states[index].count += signature.documentCount
        }
        return engine.rows()
    }
}
