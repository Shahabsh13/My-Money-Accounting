package com.maymoney.app.domain.model

sealed interface LoanWriteOutcome {
    /** نوشته شد (پنجره بسته می‌شود). */
    data class Saved(val plan: LoanWritePlan) : LoanWriteOutcome

    /** نگهبان `Xt` (قسط پرداخت‌شده یا سند هزینهٔ پیوسته موجود): هیچ نوشتنی، پنجره باز می‌ماند. */
    data object Unchanged : LoanWriteOutcome

    /** B90: تاریخ سند بعد از پایان سال مالی فعال؛ هیچ چیز نوشته نمی‌شود و پیام `__hesabnoFiscalDateLimitMessage` نشان داده می‌شود. */
    data class Refused(val message: String) : LoanWriteOutcome

    /** قفل 194: وام/خرید سند پیوسته دارد؛ پیام `alert` (004). */
    data class Locked(val message: String) : LoanWriteOutcome
}
