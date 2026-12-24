package com.maymoney.app.domain.model

/**
 * فیلدهای روش «چک صیادی» فرم سند (`Vq` در `067-inline.js`، شاخهٔ `zt`؛ فاز C برش C-4b): [number] شماره سریال (`ze`)، [sayadiId]
 * شناسهٔ ۱۶ رقمی (`Oe`)، [dueDate] سررسید `yyyy/MM/dd` (`pe`؛ خالی یعنی انتخاب نشده)، [issuerBank] متن «بانک و شعبه صادرکننده» چک
 * دریافتی (`se`)، [checkBank] حساب بانکی صاحب دسته‌چک چک پرداختی (`X`) و [status] وضعیت (`Se`؛ فرم تازه همیشه `in_progress`، 110).
 */
data class CheckDraft(
    val number: String = "",
    val sayadiId: String = "",
    val dueDate: String = "",
    val issuerBank: String = "",
    val checkBank: Account? = null,
    val status: String = "in_progress",
)
