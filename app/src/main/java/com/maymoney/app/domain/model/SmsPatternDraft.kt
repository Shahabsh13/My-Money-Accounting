package com.maymoney.app.domain.model

/** فرم «ثبت و آموزش الگوی جدید پیامک» (`T`، `I`، `E`، `X`، `ee`، `W`، `re` در `zq`) پیش از `trim`. */
data class SmsPatternDraft(
    val bankName: String = "",
    val bankKeyword: String = "",
    val typeRule: String = "auto",
    val incomeKeywords: String = "واریز, بستانکار, سود",
    val expenseKeywords: String = "برداشت, خرید, کسر",
    val amountPrefix: String = "مبلغ",
    val sampleSms: String = "",
)
