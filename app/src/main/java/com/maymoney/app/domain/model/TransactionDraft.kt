package com.maymoney.app.domain.model

/**
 * فرم ثبت سند ساده (غیرمرکب، بدون چک) مثل `Vq` در `067-inline.js`: [type] income/expense/transfer، [party] حساب ردیف
 * اول («دریافت از:»/«پرداخت به:»/«از حساب:»)، [wallet] حساب ردیف دوم («به حساب:»/«از حساب:»/«به حساب:»)،
 * [amount] و [feeAmount] ارقام ورودی (۰ یعنی خالی).
 */
data class TransactionDraft(
    val type: String,
    val date: String?,
    val amount: Long,
    val party: Account?,
    val wallet: Account?,
    val description: String,
    val feeEnabled: Boolean,
    val feeAmount: Long,
)
