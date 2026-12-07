package com.maymoney.app.domain.model

/** مانده یک سرفصل بانکی فعال (`ze` داشبورد)، به ترتیب سرفصل‌ها. */
data class BankBalance(
    val name: String,
    val balance: Long,
)
