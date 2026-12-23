package com.maymoney.app.domain.model

/** نتیجهٔ یک کنش نوشتن «مدیریت چک‌ها» (فاز C، برش C-4). */
sealed interface ChequeWriteOutcome {
    /** باید نوشته شود. */
    data class Saved(val plan: ChequeWritePlan) : ChequeWriteOutcome

    /**
     * انجام نشد و پیام دارد: [lock] true یعنی پیام کهربایی قفل 143 (`notice`)، وگرنه پیام کوتاه عادی `Pe` (مثل «برای پاس شدن چک،
     * ابتدا حساب بانکی آن را مشخص کنید.»).
     */
    data class Blocked(val message: String, val lock: Boolean = false) : ChequeWriteOutcome

    /** هیچ تغییری (همان وضعیت، سند پیدا نشد یا شرط‌های 134 برقرار نیست؛ WebView هم پیامی نمی‌دهد). */
    data object Unchanged : ChequeWriteOutcome
}
