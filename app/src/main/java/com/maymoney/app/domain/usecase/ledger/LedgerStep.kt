package com.maymoney.app.domain.usecase.ledger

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

    /** کارمزد سند مرکب: فقط bank/cash/asset و وقتی `nameKey(feeAccount || account)` در مجموعه باشد. */
    fun applyCompoundFee(state: LedgerState, context: AccountContext, isReversal: Boolean, feeAccountRef: String, fee: Long): Boolean {
        if (!context.isLiquid || fee <= 0L) return false
        if (!context.names.contains(JsText.nameKey(feeAccountRef))) return false
        state.balance -= (if (isReversal) -1 else 1) * fee
        if (isReversal) state.debits += fee else state.credits += fee
        return true
    }

    /** مرجع کارمزد سند مرکب: `feeAccount || account || ""`. */
    fun compoundFeeRef(document: LedgerDocument): String =
        document.feeAccount?.takeIf { it.isNotEmpty() } ?: document.account?.takeIf { it.isNotEmpty() } ?: ""

    /**
     * گام یک سند (یا یک سطل هم‌امضا) روی یک حساب. [amountMissing] یعنی دست‌کم یک مبلغ غیرعددی در سند/سطل بود.
     * خروجی: آیا حساب لمس شد؟
     */
    fun apply(state: LedgerState, context: AccountContext, t: LedgerDocument, amountMissing: Boolean = t.amount == null): Boolean {
        var touched = false
        val names = context.names
        val group = context.group

        if (t.isCompound) {
            for (source in t.sources) {
                if (source.account.isNullOrEmpty() || !names.contains(JsText.nameKey(source.account))) continue
                touched = true
                applySourceLeg(state, group, t.isReversal, source.amount)
            }
            for (destination in t.destinations) {
                if (destination.account.isNullOrEmpty() || !names.contains(JsText.nameKey(destination.account))) continue
                touched = true
                applyDestinationLeg(state, group, t.isReversal, destination.amount)
            }
            if (applyCompoundFee(state, context, t.isReversal, compoundFeeRef(t), t.feeAmount ?: 0L)) touched = true
            return touched
        }

        val accountName = JsText.nameKey(t.account)
        val categoryName = JsText.nameKey(t.category)
        val destinationName = JsText.nameKey(t.destinationAccount)
        val feeAccountName = JsText.nameKey(t.feeAccount)
        val linkedBankName = if (t.hasCheck) JsText.nameKey(t.checkLinkedBank) else ""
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
                        "income" -> if (names.contains(accountName) && (!t.hasCheck || cleared)) {
                            val a = amount(); state.balance += a; state.debits += a; touched = true
                        }
                        "expense" -> if (names.contains(accountName) && (!t.hasCheck || cleared)) {
                            val a = amount(); state.balance -= a; state.credits += a; touched = true
                        }
                        "transfer" -> {
                            if (names.contains(accountName)) {
                                val a = amount()
                                state.balance += (if (t.isReversal) 1 else -1) * a
                                if (t.isReversal) state.debits += a else state.credits += a
                                touched = true
                            }
                            if (names.contains(destinationName)) {
                                val a = amount()
                                state.balance += (if (t.isReversal) -1 else 1) * a
                                if (t.isReversal) state.credits += a else state.debits += a
                                touched = true
                            }
                        }
                    }
                    if (cleared && linkedBankName.isNotEmpty() && names.contains(linkedBankName)) {
                        if (t.type == "expense" && !names.contains(accountName)) {
                            val a = amount(); state.balance -= a; state.credits += a; touched = true
                        } else if (t.type == "income" && !names.contains(accountName)) {
                            val a = amount(); state.balance += a; state.debits += a; touched = true
                        }
                    }
                }
                if (fee > 0L) {
                    val feeApplies = if (t.isReversal) names.contains(feeAccountName)
                    else names.contains(accountName) || (linkedBankName.isNotEmpty() && names.contains(linkedBankName))
                    if (feeApplies) {
                        state.balance -= (if (t.isReversal) -1 else 1) * fee
                        if (t.isReversal) state.debits += fee else state.credits += fee
                        touched = true
                    }
                }
            }
            "person" -> {
                if (t.type == "expense" && !canceled && names.contains(categoryName)) {
                    val a = amount(); state.balance += a; state.debits += a; touched = true
                } else if (t.type == "income" && !canceled && names.contains(categoryName)) {
                    val a = amount(); state.balance -= a; state.credits += a; touched = true
                } else if (t.type == "transfer") {
                    if (names.contains(accountName)) { val a = amount(); state.balance -= a; state.credits += a; touched = true }
                    if (names.contains(destinationName)) { val a = amount(); state.balance += a; state.debits += a; touched = true }
                }
            }
            "expense" -> {
                val matches = names.contains(categoryName) || names.contains(accountName)
                if (t.type == "expense" && !canceled && matches) {
                    val a = amount(); state.balance += a; state.debits += a; touched = true
                } else if (t.type == "income" && !canceled && matches) {
                    val a = amount(); state.balance -= a; state.credits += a; touched = true
                }
                val feeAccountTouched = (feeAccountName.isNotEmpty() && names.contains(feeAccountName)) || context.feeAccountTouched
                if (fee > 0L && feeAccountTouched) {
                    state.balance += (if (t.isReversal) -1 else 1) * fee
                    if (t.isReversal) state.credits += fee else state.debits += fee
                    touched = true
                }
            }
            "income" -> {
                val matches = names.contains(categoryName) || names.contains(accountName)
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
                } else if (names.contains(categoryName) || names.contains(accountName) || names.contains(destinationName)) {
                    if (t.type == "expense") { val a = amount(); state.balance -= a; state.debits += a; touched = true }
                    else if (t.type == "income") { val a = amount(); state.balance += a; state.credits += a; touched = true }
                }
            }
            "equity" -> {
                if (names.contains(categoryName) || names.contains(accountName)) {
                    if (t.type == "income") { val a = amount(); state.balance += a; state.credits += a; touched = true }
                    else if (t.type == "expense") { val a = amount(); state.balance -= a; state.debits += a; touched = true }
                }
            }
        }
        return touched
    }
}
