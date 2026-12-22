package com.maymoney.app.domain.model

/** نتیجهٔ «ثبت برگشت وجه»/«ویرایش مبلغ برگشت وجه». */
sealed interface RefundSaveResult {
    /** رسید [receipt] نوشته شد. */
    data class Saved(val receipt: Transaction) : RefundSaveResult

    /** پیام خطای پنل/پنجره (`data-hesabno-…-refund-error`)؛ چیزی نوشته نشد. */
    data class Invalid(val message: String) : RefundSaveResult
}
