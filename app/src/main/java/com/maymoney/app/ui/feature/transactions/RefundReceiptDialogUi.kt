package com.maymoney.app.ui.feature.transactions

/**
 * پنجرهٔ «ویرایش مبلغ برگشت وجه» اسکریپت 132 برای رسید برگشت وجه (فاز C، C-2): زبانهٔ «اصلاح سند» غیرفعال و «برگشت وجه» فعال،
 * [reference] «مرتبط با سند پرداختی #N»، [account] حساب پرداخت اصلی، [remaining] ماندهٔ قابل برگشت (بی همین رسید)، [amountText]
 * ورودی مبلغ (پیش‌پر با مبلغ رسید، ارقام لاتین) و [error] پیام خطا.
 */
data class RefundReceiptDialogUi(
    val title: String,
    val reference: String,
    val account: String,
    val remaining: String,
    val amountText: String,
    val error: String? = null,
)
