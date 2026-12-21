package com.maymoney.app.domain.model

/** نتیجهٔ درخواست باز کردن فرم ویرایش سند (لمس ردیف سند خانه/گزارش‌ها، دکمهٔ «ویرایش»). */
sealed interface TransactionEditOpen {
    /** سند ساده و آزاد: فرم Native با [prefill] باز می‌شود. */
    data class Editable(val transaction: Transaction, val prefill: TransactionEditPrefill) : TransactionEditOpen

    /** سند پیوست یا تسویهٔ جایگزین دارد (قفل 201): فقط پنجرهٔ [notice]. */
    data class Locked(val notice: LinkedDocumentNotice) : TransactionEditOpen

    /**
     * سندی که فرم Native هنوز حالت آن را ندارد ([kind]: `reversal` سند اصلاحی/برگشت وجه، `dependent` سند وابسته، `compound`،
     * `check`، `type`)؛ تا برش مربوط فاز C کاری نمی‌کند (ثبت unwired).
     */
    data class Unsupported(val kind: String) : TransactionEditOpen

    /** سندی در این ترتیب نیست. */
    data object Missing : TransactionEditOpen
}
