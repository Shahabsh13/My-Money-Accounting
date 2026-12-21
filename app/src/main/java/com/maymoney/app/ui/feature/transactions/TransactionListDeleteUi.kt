package com.maymoney.app.ui.feature.transactions

/**
 * پنجرهٔ «حذف سند شماره #N» کارت فهرست (`P(A)` در `R9`): [subtitle] `title || category || "تراکنش"`، [amountText]
 * `Ze(amount + feeAmount)`، [dateText] تاریخ سند با برچسب نسبی اسکریپت 105.
 */
data class TransactionListDeleteUi(val position: Int, val title: String, val subtitle: String, val amountText: String, val dateText: String)
