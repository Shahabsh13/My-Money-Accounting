package com.maymoney.app.domain.model

/**
 * خروجی پردازش پیامک (`result` در `005c-bank-sms-library.js`، از طریق `T1`): نوع، مبلغ ریالی صحیح، مانده (null = نبود)،
 * شماره حساب/کارت، نام بانک، شرح «بانک - واریز/برداشت»، و این‌که الگوی سفارشی ([matchedPatternId] = شناسهٔ الگو) یا داخلی
 * (`builtin-<id>`) آن را شناخته است.
 */
data class ParsedSms(
    val rawText: String,
    val bankName: String,
    val type: String,
    val amount: Long,
    val balance: Long?,
    val accountNumber: String?,
    val cardNumber: String?,
    val description: String,
    val isCustomPattern: Boolean,
    val matchedPatternId: String?,
)
