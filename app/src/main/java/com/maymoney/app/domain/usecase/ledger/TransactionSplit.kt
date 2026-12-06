package com.maymoney.app.domain.usecase.ledger

/** نتیجهٔ تفکیک یک سند (یا سطل) به درآمد/هزینه/کارمزد؛ [invalid] یعنی JS عدد نامعتبر می‌ساخت. */
data class TransactionSplit(
    val income: Long,
    val expense: Long,
    val fee: Long,
    val invalid: Boolean,
)
