package com.maymoney.app.domain.model

/** نتیجهٔ «ثبت و فعال‌سازی» / «ذخیره تغییرات» فرم `Eq` (فاز C، C-7). */
sealed class RecurringSaveResult {
    /** فرم معتبر نیست؛ چیزی نوشته نشد. */
    data class Invalid(val errors: RecurringFormErrors) : RecurringSaveResult()

    /** [rule] نوشته شد؛ [edited] یعنی جایگزین قاعدهٔ موجود (پیام «بروزرسانی»). */
    data class Saved(val rule: RecurringRule, val edited: Boolean) : RecurringSaveResult()

    /** قاعدهٔ در حال ویرایش دیگر نیست؛ چیزی نوشته نشد. */
    data object Missing : RecurringSaveResult()
}
