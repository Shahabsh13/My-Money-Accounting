package com.maymoney.app.domain.model

/**
 * دادهٔ خام صفحهٔ «پیامبانک هوشمند»: پیامک‌ها به ترتیب اصلی، سرفصل‌های `accounts_v5` و امروز تهران (`yyyy/MM/dd`).
 * N29: [matches] تطبیق حساب هر پیامک (کلید پیامک ⇒ تطبیق، `SmsCaptureUseCase.matches`)؛ خالی ⇒ قاعدهٔ ۱۰ مثل پیش.
 */
data class BankSmsPageSource(
    val messages: List<BankSmsRecord>,
    val accounts: List<BankSmsBankAccount>,
    val today: String,
    val matches: Map<String, SmsAccountMatch> = emptyMap(),
)
