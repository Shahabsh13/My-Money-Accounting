package com.maymoney.app.domain.model

/** نتیجهٔ قواعد «بستن سال مالی» (فاز C، C-9 بخش ۲): [Close] با طرح نوشتن یا [Refuse] با پیام فارسی و هیچ نوشتن. */
sealed interface FiscalCloseDecision {
    data class Close(val plan: FiscalClosePlan) : FiscalCloseDecision
    data class Refuse(val message: String) : FiscalCloseDecision
}
