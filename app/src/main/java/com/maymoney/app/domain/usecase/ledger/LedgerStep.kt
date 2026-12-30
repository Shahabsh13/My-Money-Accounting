package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.AccountRef
import com.maymoney.app.domain.model.LedgerDocument

/**
 * «گام سند» روی یک حساب — بازتولید خط‌به‌خط `applyTransaction` در `src/domain/ledger.js` (همان قواعد
 * `accountBalance` و تابع Nr هستهٔ ۰۶۷). هیچ قاعده‌ای ساده یا اصلاح نشده است، از جمله رفتارهای عجیب:
 * حساب bank/cash/asset که نامش «اسناد دریافتنی» دارد با هر چک درآمدی لمس می‌شود، حساب liability با
 * «اسناد پرداختنی» با هر چک هزینه‌ای، و پرچم کارمزد هزینه‌ها با نام‌های ثابت کارمزد.
 */
object LedgerStep {
    private val CANCELED_TEXT = Regex("برگشت|مسترد|returned|refund|bounc|dishonor", RegexOption.IGNORE_CASE)
    private val CANCELED_STATUSES = setOf("bounced", "refunded", "returned", "returned_check", "dishonored")

    /** معادل `isCanceledCheck`: چک برگشتی/مسترد یا `debtCanceled === true`. */
    fun isCanceledCheck(hasCheck: Boolean, status: String?, debtCanceled: Boolean?): Boolean {
        if (!hasCheck) return false
        if (debtCanceled == true) return true
        val text = status ?: ""
        return JsText.trim(text).lowercase() in CANCELED_STATUSES || CANCELED_TEXT.containsMatchIn(text)
    }

    /** اثر یک ردیف مبدأ سند مرکب که نامش در مجموعهٔ حساب است. */
    fun applySourceLeg(state: LedgerState, group: String?, isReversal: Boolean, amount: Long?, missing: Boolean = amount == null) {
        val value = state.use(amount, missing)
        if (isReversal) state.debits += value else state.credits += value
        if (group == "bank" || group == "cash" || group == "asset" || group == "person") {
            state.balance += (if (isReversal) 1 else -1) * value
        } else if (group == "income") {
            state.balance += (if (isReversal) -1 else 1) * value
        }
        if (group == "expense" && isReversal) state.balance += value
    }

    /** اثر یک ردیف مقصد سند مرکب که نامش در مجموعهٔ حساب است. */
    fun applyDestinationLeg(state: LedgerState, group: String?, isReversal: Boolean, amount: Long?, missing: Boolean = amount == null) {
        val value = state.use(amount, missing)
        if (isReversal) state.credits += value else state.debits += value
        if (group == "bank" || group == "cash" || group == "asset" || group == "person" || group == "expense" ||
            (group == "income" && isReversal)
        ) {
            state.balance += (if (isReversal) -1 else 1) * value
        }
    }

    /**
     * کارمزد سند مرکب: فقط bank/cash/asset و وقتی `feeAccount || account` به حساب برسد (B156: با شناسهٔ [feeAccountRefId] اگر معتبر
     * است، وگرنه `nameKey` در مجموعه).
     */
    fun applyCompoundFee(
        state: LedgerState,
        context: AccountContext,
        isReversal: Boolean,
        feeAccountRef: String,
        fee: Long,
        feeAccountRefId: String? = null,
    ): Boolean {
        if (!context.isLiquid || fee <= 0L) return false
        if (!context.has(feeAccountRef, feeAccountRefId)) return false
        state.balance -= (if (isReversal) -1 else 1) * fee
        if (isReversal) state.debits += fee else state.credits += fee
        return true
    }

    /** مرجع کارمزد سند مرکب: `feeAccount || account || ""`. */
    fun compoundFeeRef(document: LedgerDocument): String =
        document.feeAccount?.takeIf { it.isNotEmpty() } ?: document.account?.takeIf { it.isNotEmpty() } ?: ""

    /** B156: شناسهٔ پیوند همان فیلدی که [compoundFeeRef] برمی‌دارد. */
    fun compoundFeeRefId(document: LedgerDocument): String? = when {
        !document.feeAccount.isNullOrEmpty() -> document.feeAccountId
        !document.account.isNullOrEmpty() -> document.accountId
        else -> null
    }

    /**
     * گام یک سند (یا یک سطل هم‌امضا) روی یک حساب. [amountMissing] یعنی دست‌کم یک مبلغ غیرعددی در سند/سطل بود.
     * خروجی: آیا حساب لمس شد؟
     */
    fun apply(state: LedgerState, context: AccountContext, t: LedgerDocument, amountMissing: Boolean = t.amount == null): Boolean {
        var touched = false
        val group = context.group

        if (t.isCompound) {
            for (source in t.sources) {
                if (source.account.isNullOrEmpty() || !context.has(source.account, source.accountId)) continue
                touched = true
                applySourceLeg(state, group, t.isReversal, source.amount)
            }
            for (destination in t.destinations) {
                if (destination.account.isNullOrEmpty() || !context.has(destination.account, destination.accountId)) continue
                touched = true
                applyDestinationLeg(state, group, t.isReversal, destination.amount)
            }
            if (applyCompoundFee(state, context, t.isReversal, compoundFeeRef(t), t.feeAmount ?: 0L, compoundFeeRefId(t))) touched = true
            return touched
        }

        // B156: هر فیلد با شناسهٔ پیوند معتبرش به حساب می‌رسد، فیلد بی‌شناسه با نام (`names.contains(nameKey)` مثل ledger.js).
        val keys = context.keys
        val accountName = context.ref(t.account, t.accountId)
        val categoryName = context.ref(t.category, t.categoryId)
        val destinationName = context.ref(t.destinationAccount, t.destinationAccountId)
        val feeAccountName = context.ref(t.feeAccount, t.feeAccountId)
        val linkedBankName = if (t.hasCheck) context.ref(t.checkLinkedBank, t.checkLinkedBankId) else AccountRef.EMPTY
        fun hit(ref: AccountRef): Boolean = keys.has(ref)
        val canceled = isCanceledCheck(t.hasCheck, t.checkStatus, t.checkDebtCanceled)
        val cleared = t.hasCheck && t.checkStatus == "cleared"
        val fee = t.feeAmount ?: 0L
        fun amount(): Long = state.use(t.amount, amountMissing)

        when (group) {
            "bank", "cash", "asset" -> {
                if (context.receivableDocuments) {
                    if (t.method == "check" && t.type == "income" && t.hasCheck) {
                        if (!canceled) { val a = amount(); state.balance += a; state.debits += a; touched = true }
                        if (!canceled && cleared) { val a = amount(); state.balance -= a; state.credits += a; touched = true }
                    }
                } else {
                    when (t.type) {
                        "income" -> if (hit(accountName) && (!t.hasCheck || cleared)) {
                            val a = amount(); state.balance += a; state.debits += a; touched = true
                        }
                        "expense" -> if (hit(accountName) && (!t.hasCheck || cleared)) {
                            val a = amount(); state.balance -= a; state.credits += a; touched = true
                        }
                        "transfer" -> {
                            if (hit(accountName)) {
                                val a = amount()
                                state.balance += (if (t.isReversal) 1 else -1) * a
                                if (t.isReversal) state.debits += a else state.credits += a
                                touched = true
                            }
                            if (hit(destinationName)) {
                                val a = amount()
                                state.balance += (if (t.isReversal) -1 else 1) * a
                                if (t.isReversal) state.credits += a else state.debits += a
                                touched = true
                            }
                        }
                    }
                    if (cleared && !linkedBankName.isEmpty && hit(linkedBankName)) {
                        if (t.type == "expense" && !hit(accountName)) {
                            val a = amount(); state.balance -= a; state.credits += a; touched = true
                        } else if (t.type == "income" && !hit(accountName)) {
                            val a = amount(); state.balance += a; state.debits += a; touched = true
                        }
                    }
                }
                if (fee > 0L) {
                    val feeApplies = if (t.isReversal) hit(feeAccountName)
                    else hit(accountName) || (!linkedBankName.isEmpty && hit(linkedBankName))
                    if (feeApplies) {
                        state.balance -= (if (t.isReversal) -1 else 1) * fee
                        if (t.isReversal) state.debits += fee else state.credits += fee
                        touched = true
                    }
                }
            }
            "person" -> {
                if (t.type == "expense" && !canceled && hit(categoryName)) {
                    val a = amount(); state.balance += a; state.debits += a; touched = true
                } else if (t.type == "income" && !canceled && hit(categoryName)) {
                    val a = amount(); state.balance -= a; state.credits += a; touched = true
                } else if (t.type == "transfer") {
                    if (hit(accountName)) { val a = amount(); state.balance -= a; state.credits += a; touched = true }
                    if (hit(destinationName)) { val a = amount(); state.balance += a; state.debits += a; touched = true }
                }
            }
            "expense" -> {
                val matches = hit(categoryName) || hit(accountName)
                if (t.type == "expense" && !canceled && matches) {
                    val a = amount(); state.balance += a; state.debits += a; touched = true
                } else if (t.type == "income" && !canceled && matches) {
                    val a = amount(); state.balance -= a; state.credits += a; touched = true
                }
                val feeAccountTouched = (!feeAccountName.isEmpty && hit(feeAccountName)) || context.feeAccountTouched
                if (fee > 0L && feeAccountTouched) {
                    state.balance += (if (t.isReversal) -1 else 1) * fee
                    if (t.isReversal) state.credits += fee else state.debits += fee
                    touched = true
                }
            }
            "income" -> {
                val matches = hit(categoryName) || hit(accountName)
                if (t.type == "income" && !canceled && matches) {
                    val a = amount(); state.balance += a; state.credits += a; touched = true
                } else if (t.type == "expense" && !canceled && matches) {
                    val a = amount(); state.balance -= a; state.debits += a; touched = true
                }
            }
            "liability" -> {
                if (context.payableDocuments && t.method == "check" && t.type == "expense" && t.hasCheck) {
                    if (!canceled) { val a = amount(); state.balance += a; state.credits += a; touched = true }
                    if (!canceled && cleared) { val a = amount(); state.balance -= a; state.debits += a; touched = true }
                } else if (hit(categoryName) || hit(accountName) || hit(destinationName)) {
                    if (t.type == "expense") { val a = amount(); state.balance -= a; state.debits += a; touched = true }
                    else if (t.type == "income") { val a = amount(); state.balance += a; state.credits += a; touched = true }
                }
            }
            "equity" -> {
                if (hit(categoryName) || hit(accountName)) {
                    if (t.type == "income") { val a = amount(); state.balance += a; state.credits += a; touched = true }
                    else if (t.type == "expense") { val a = amount(); state.balance -= a; state.debits += a; touched = true }
                }
            }
        }
        return touched
    }
}
