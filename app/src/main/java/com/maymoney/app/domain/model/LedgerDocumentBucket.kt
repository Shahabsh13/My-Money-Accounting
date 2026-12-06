package com.maymoney.app.domain.model

/**
 * چند سند با «امضای» یکسان (همهٔ فیلدهایی که قواعد می‌خوانند جز مبلغ‌ها) که در SQL با `GROUP BY` جمع شده‌اند.
 *
 * چون اثر هر سند در قواعد JS خطیِ مبلغ است و «لمس شدن حساب» فقط به امضا بستگی دارد، اعمال یک‌بارهٔ
 * جمع مبلغ‌ها با وزن [documentCount] دقیقاً برابر اعمال سند به سند است.
 *
 * @property document امضا؛ `amount` جمع مبالغ غیر null و `feeAmount` جمع کارمزدها (برای مانده فقط کارمزد مثبت).
 * @property documentCount تعداد سندهای سطل.
 * @property missingAmountCount تعداد سندهایی که مبلغ عددی نداشتند (در JS عدد نامعتبر می‌سازند).
 */
data class LedgerDocumentBucket(
    val document: LedgerDocument,
    val documentCount: Long,
    val missingAmountCount: Long,
)
