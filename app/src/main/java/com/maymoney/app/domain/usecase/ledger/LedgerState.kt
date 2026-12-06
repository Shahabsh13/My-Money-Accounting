package com.maymoney.app.domain.usecase.ledger

/** وضعیت انباشتهٔ یک حساب در گام سند (balance/debits/credits/count) با پرچم مبلغ نامعتبر. */
class LedgerState(
    var balance: Long,
    var debits: Long = 0L,
    var credits: Long = 0L,
    var count: Long = 0L,
    var invalid: Boolean = false,
) {
    /** مبلغی که JS خام به کار می‌برد؛ مبلغ غیرعددی وضعیت را نامعتبر می‌کند (در JS: NaN یا رشته). */
    fun use(amount: Long?, missing: Boolean = amount == null): Long {
        if (missing) invalid = true
        return amount ?: 0L
    }
}
