package com.maymoney.app.domain.model

/** دادهٔ خام صفحهٔ «پیامبانک هوشمند»: پیامک‌ها به ترتیب اصلی، سرفصل‌های `accounts_v5` و امروز تهران (`yyyy/MM/dd`). */
data class BankSmsPageSource(
    val messages: List<BankSmsRecord>,
    val accounts: List<BankSmsBankAccount>,
    val today: String,
)
