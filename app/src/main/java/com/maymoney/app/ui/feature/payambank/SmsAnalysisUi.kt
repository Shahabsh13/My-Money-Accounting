package com.maymoney.app.ui.feature.payambank

/**
 * کارت نتیجهٔ زبانهٔ «پردازش و تست پیامک» (`k` در `zq`): نام بانک، دکمه‌های «واریز/پرداخت» (فقط در حافظه)، مبلغ (`Ot`)،
 * «شرح / بابت:»، «مانده پس از تراکنش:» (null وقتی مانده نیست) و حساب منطبق (null ⇒ پیام «حساب مرتبط و یکتا پیدا نشد…»).
 */
@Suppress("ArrayInDataClass")
data class SmsAnalysisUi(
    val bankName: String,
    val incomeSelected: Boolean,
    val expenseSelected: Boolean,
    val amountText: String,
    val description: String,
    val balanceText: String?,
    val accountName: String?,
    /** N31: شرح از خود پیامک آمد (نه شرح ساختگی «بانک - نوع») ⇒ وگرنه «در پیامک نیامده». */
    val descriptionFound: Boolean = true,
    /** N31: «(…۳۲۰۹)» چهار رقم آخر حساب/کارت پیامک؛ لوگوی بانک. */
    val accountSuffix: String? = null,
    val logo: ByteArray? = null,
)
