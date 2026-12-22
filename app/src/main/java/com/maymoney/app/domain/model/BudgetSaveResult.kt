package com.maymoney.app.domain.model

/** نتیجهٔ «ثبت و اعمال بودجه‌بندی» / «ذخیره تغییرات بودجه» (فاز C، C-6). */
sealed class BudgetSaveResult {
    /** فرم معتبر نیست؛ چیزی نوشته نشد (فرم باز می‌ماند و حلقهٔ خطا دیده می‌شود). */
    data class Invalid(val errors: BudgetFormErrors) : BudgetSaveResult()

    /** [entry] نوشته شد؛ [edited] یعنی جایگزین بودجهٔ موجود (پیام «بروزرسانی»). */
    data class Saved(val entry: BudgetEntry, val edited: Boolean) : BudgetSaveResult()

    /** بودجهٔ در حال ویرایش دیگر در پایگاه داده نیست (مثلاً در این میان حذف شد)؛ چیزی نوشته نشد. */
    data object Missing : BudgetSaveResult()
}
