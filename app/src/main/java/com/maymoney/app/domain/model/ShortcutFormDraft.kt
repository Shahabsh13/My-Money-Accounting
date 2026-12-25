package com.maymoney.app.domain.model

/**
 * فرم پایین‌برگهٔ «میانبر جدید» / «ویرایش میانبر» (`l` در `P9`، فاز C، C-7): [type] `income`/`expense` (یا نوع قبلی میانبر مثل
 * `transfer`، `X.type || "expense"`)، [amountDigits] ارقام لاتین مبلغ اختیاری (خالی = «مبلغ متغیر»)، [from]/[to] نام حساب‌ها
 * (null = انتخاب‌نشده یا پاک‌شده با ×).
 */
data class ShortcutFormDraft(
    val name: String,
    val type: String,
    val amountDigits: String,
    val from: String?,
    val to: String?,
    val description: String,
)
