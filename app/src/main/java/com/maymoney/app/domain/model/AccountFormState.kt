package com.maymoney.app.domain.model

/**
 * وضعیت فرم «تعریف/ویرایش حساب» (`wk` در `067-inline.js`): [draft] شیء `x`، [customTitle] متن «عنوان حساب» (`S`)، [balanceText]
 * ارقام «مانده اولیه» (`j`)، [submitted] پس از لمس «ذخیره» (`_as`، حلقهٔ خطا) و [error] پیام خطای کادر صورتی بانک (`z`).
 * [bank] فرم بانکی (`n.id === "bank"`)، [isNew] عنوان «تعریف …» به جای «ویرایش …» و [hierarchical] برچسب «نام سرفصل اصلی / گروه».
 */
data class AccountFormState(
    val draft: AccountRecord,
    val customTitle: String,
    val balanceText: String,
    val bank: Boolean,
    val isNew: Boolean,
    val hierarchical: Boolean,
    val submitted: Boolean = false,
    val error: String? = null,
)
