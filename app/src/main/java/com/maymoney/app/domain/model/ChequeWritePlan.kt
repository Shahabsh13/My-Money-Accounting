package com.maymoney.app.domain.model

/**
 * نوشتن یک کنش «مدیریت چک‌ها» (فاز C، برش C-4): سند چک در ترتیب [position] با ستون‌های [updated] (وضعیت، حساب، `linkedBank`،
 * `debtCanceled`) و تغییر کلیدهای اضافهٔ چک [checkPatch]؛ [payment] سند پرداخت جایگزین که مثل `items.push` اسکریپت 134 به
 * **انتهای** آرایه افزوده می‌شود؛ [toast] پیام کوتاه `Pe` (یا null).
 */
data class ChequeWritePlan(
    val position: Int,
    val updated: Transaction,
    val checkPatch: CheckPatch = CheckPatch.NONE,
    val payment: ChequeReplacementDraft? = null,
    val toast: String? = null,
)
