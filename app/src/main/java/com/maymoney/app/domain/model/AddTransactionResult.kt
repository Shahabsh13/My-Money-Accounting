package com.maymoney.app.domain.model

/** نتیجهٔ ثبت سند ساده: ذخیره‌شده یا خطاهای اعتبارسنجی (هیچ نوشتنی). */
sealed interface AddTransactionResult {
    /**
     * [transaction] (با ترتیب نهایی) در پایگاه دادهٔ Native نوشته شد؛ [shortcutSaved] یعنی میانبر «ذخیره به عنوان میانبر در داشبورد»
     * هم افزوده شد (C-2، پیام «میانبر با موفقیت در داشبورد ذخیره شد ⭐»).
     */
    data class Saved(val transaction: Transaction, val shortcutSaved: Boolean = false) : AddTransactionResult

    /** فرم کامل نیست؛ چیزی نوشته نشد. */
    data class Invalid(val errors: List<TransactionDraftError>) : AddTransactionResult
}
