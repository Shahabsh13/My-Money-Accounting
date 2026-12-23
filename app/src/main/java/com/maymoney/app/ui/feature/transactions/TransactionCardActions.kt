package com.maymoney.app.ui.feature.transactions

/**
 * لمس‌های کارت فهرست تراکنش‌ها (فاز C، C-1b): [onToggle] سرِ کارت (`xe`)، [onFocus] «مشاهده … ↗»/«عطف به #»/«سند اصلاحی #N»
 * (`H`)، [onEdit] «ویرایش» (`n(A)`؛ قفل 201 در فرم/پیش‌نمایش)، [onDelete] «حذف» یا «لغو …» (201)، [onUnwired] دکمه‌هایی که تا
 * برش خودشان کاری نمی‌کنند، [onChip] چیپ‌های پانویس کارت بسته (`H`).
 */
data class TransactionCardActions(
    val onToggle: (Int) -> Unit = {},
    val onFocus: (Int) -> Unit = {},
    val onEdit: (Int) -> Unit = {},
    val onDelete: (Int) -> Unit = {},
    val onUnwired: (String) -> Unit = {},
    /** فاز C (C-2): «اصلاحی» / «اصلاحی / برگشت وجه» ⇒ فرم «ثبت سند اصلاحی» (`Te`) برای سند این ترتیب. */
    val onCorrection: (Int) -> Unit = {},
    /** فاز C (C-1c): چیپ‌های پانویس کارت بسته؛ `true` «عطف به #N» (سند اصلی)، `false` «اصلاح در # N ↗» (سند اصلاحی). */
    val onChip: (Int, Boolean) -> Unit = { _, _ -> },
    /** فاز C (C-4): «وصول چک به حساب»/«پاس‌شدن چک و کسر از حساب» ⇒ `ChequesViewModel.cardPass`. */
    val onCheckPass: (Int) -> Unit = {},
    /** فاز C (C-4): «برگشت زدن» ⇒ 144 (`ChequesViewModel.cardReturn`). */
    val onCheckReturn: (Int) -> Unit = {},
    /** فاز C (C-4): «تغییر وضعیت به در جریان»/«برگشت به در جریان» ⇒ `ChequesViewModel.cardResume` (تأیید 135). */
    val onCheckResume: (Int) -> Unit = {},
    /** فاز C (C-4): «مشاهده در بخش چک‌ها» ⇒ صفحهٔ «مدیریت چک‌ها». */
    val onOpenCheques: () -> Unit = {},
)
