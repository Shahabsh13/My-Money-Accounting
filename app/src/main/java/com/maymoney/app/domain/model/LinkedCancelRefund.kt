package com.maymoney.app.domain.model

/**
 * تغییر `refundAmount`/`refundStatus` سند اصلی در لغو رسید برگشت وجه (`cancelLinkedDocument` اسکریپت 201): [Set] جمع رسیدهای
 * باقی‌مانده و وضعیت (`refunded`/`partial`)، [Remove] حذف هر دو کلید.
 */
sealed interface LinkedCancelRefund {
    data class Set(val amount: Long, val status: String) : LinkedCancelRefund

    data object Remove : LinkedCancelRefund
}
