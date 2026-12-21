package com.maymoney.app.ui.feature.transactions

/**
 * سطر «سند اصلاحی عطف به #N» / «اصلاح‌شده در سند #N» کارت بازشده با دکمهٔ «مشاهده … ↗» ([button] null وقتی سند مقابل نیست)؛
 * لمس دکمه کارت [targetPosition] را باز و نمایان می‌کند (`H`).
 */
data class TransactionCardNoteUi(val text: String, val button: String?, val targetPosition: Int?)
