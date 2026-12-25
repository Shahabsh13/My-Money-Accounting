package com.maymoney.app.domain.model

/** نتیجهٔ ارسال فرم وام: خطای اعتبارسنجی (فرم باز با پیام و حلقه‌ها) یا کنش نوشتن ([LoanWriteOutcome]). */
sealed interface LoanFormResult {
    data class Invalid(val draft: LoanFormDraft) : LoanFormResult

    data class Written(val outcome: LoanWriteOutcome) : LoanFormResult
}
