package com.maymoney.app.domain.model

/**
 * نتیجهٔ «ثبت دوره مالی» (`L` در `Lq`، فاز C، C-9): فهرست کامل تازهٔ [periods] به ترتیب آرایهٔ `hesabno:fiscal_years` (دورهٔ تازه
 * در جای ۰، بقیه با `status: "closed"`)، یادداشت اختیاری دورهٔ تازه [closingNotes] (کلید `closingNotes`؛ null ⇒ کلید نوشته نمی‌شود)،
 * شناسهٔ سال فعال تازه [activeId] (`B2`) و پیام موفقیت [toast].
 */
data class FiscalNewPeriodPlan(
    val periods: List<FiscalYear>,
    val closingNotes: String?,
    val activeId: String,
    val toast: String,
)
