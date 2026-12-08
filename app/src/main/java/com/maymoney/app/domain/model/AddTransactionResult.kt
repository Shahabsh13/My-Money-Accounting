package com.maymoney.app.domain.model

/** نتیجهٔ ثبت سند ساده: ذخیره‌شده یا خطاهای اعتبارسنجی (هیچ نوشتنی). */
sealed interface AddTransactionResult {
    /** [transaction] (با ترتیب نهایی) در پایگاه دادهٔ Native نوشته شد. */
    data class Saved(val transaction: Transaction) : AddTransactionResult

    /** فرم کامل نیست؛ چیزی نوشته نشد. */
    data class Invalid(val errors: List<TransactionDraftError>) : AddTransactionResult
}
