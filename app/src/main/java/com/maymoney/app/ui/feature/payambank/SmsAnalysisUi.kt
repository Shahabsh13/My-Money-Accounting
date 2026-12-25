package com.maymoney.app.ui.feature.payambank

/**
 * کارت نتیجهٔ زبانهٔ «پردازش و تست پیامک» (`k` در `zq`): نام بانک، دکمه‌های «واریز/پرداخت» (فقط در حافظه)، مبلغ (`Ot`)،
 * «شرح / بابت:»، «مانده پس از تراکنش:» (null وقتی مانده نیست) و حساب منطبق (null ⇒ پیام «حساب مرتبط و یکتا پیدا نشد…»).
 */
data class SmsAnalysisUi(
    val bankName: String,
    val incomeSelected: Boolean,
    val expenseSelected: Boolean,
    val amountText: String,
    val description: String,
    val balanceText: String?,
    val accountName: String?,
)
