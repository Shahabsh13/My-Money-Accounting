package com.maymoney.app.ui.feature.fiscal

/**
 * پنجرهٔ تأیید «بازگشایی سال مالی بسته‌شده» (`Y` در `Lq`؛ فاز C، C-9) با عنوان دورهٔ بسته‌شدهٔ انتخاب‌شده [title] و جای سطر آن در
 * `fiscal_years` [position] (بخش ۲: «تایید بازگشایی»).
 */
data class FiscalReopenUi(val title: String, val position: Int = -1)
