package com.maymoney.app.ui.feature.transactions

/**
 * متن‌های آمادهٔ کارت بازشده (فاز C، C-1b؛ بخش `ie && (...)` کامپوننت `R9` با 201/202/218/135).
 *
 * @property flowFrom/flowTo نام‌های ردیف «از:/به:» (null برای سند مرکب)؛ [flowTransfer] پیکان «←» به‌جای «|».
 * @property fromTone/toTone رنگ نام (`name`، `income`، `expense`).
 * @property methodKey `cash`، `bank` یا `check`.
 * @property correctionLabel دکمهٔ «اصلاحی» / «اصلاحی / برگشت وجه» (null یعنی پنهان: اصلاحیه، مرکب، چک، وابسته).
 * @property linkedLabel دکمهٔ «سند اصلاحی #N» سند اصلاح‌شده (به‌جای [correctionLabel]).
 * @property deleteLabel «حذف» یا برچسب لغو سند وابسته ([cancel]).
 */
data class TransactionCardUi(
    val position: Int,
    val flowFrom: String?,
    val flowTo: String?,
    val flowTransfer: Boolean,
    val fromTone: String,
    val toTone: String,
    val bankMarks: Map<String, ByteArray>,
    val documentNumber: String,
    val methodKey: String,
    val methodLabel: String,
    val feeText: String?,
    val project: String?,
    val member: String?,
    val compound: Boolean,
    val description: String?,
    val legsFromLabel: String?,
    val legsFrom: List<TransactionLegUi>,
    val legsToLabel: String?,
    val legsTo: List<TransactionLegUi>,
    val attachmentLabel: String?,
    val reversalNote: TransactionCardNoteUi?,
    val correctedNote: TransactionCardNoteUi?,
    val check: TransactionCheckUi?,
    val locked: Boolean,
    val correctionLabel: String?,
    val linkedLabel: String?,
    val linkedPosition: Int?,
    val deleteLabel: String,
    val cancel: Boolean,
)
