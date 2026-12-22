package com.maymoney.app.domain.model

/**
 * باز کردن فرم «ثبت سند اصلاحی» از دکمهٔ کارت (`Te`، فاز C برش C-2): [template] قالب سند اصلاحی (`editingTransaction` با
 * `isReversal`)، [original] سند اصلی، [prefill] پیش‌پر فرم و [context] زبانه‌های «اصلاح سند / برگشت وجه» (null برای انتقال که
 * زبانه ندارد).
 */
data class CorrectionOpen(
    val template: Transaction,
    val original: Transaction,
    val prefill: TransactionEditPrefill,
    val context: RefundContext?,
)
