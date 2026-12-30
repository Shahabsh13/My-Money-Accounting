package com.maymoney.app.domain.model

/** مانده یک سرفصل بانکی فعال (`ze` داشبورد)، به ترتیب سرفصل‌ها. */
data class BankBalance(
    val name: String,
    val balance: Long,
    /** سرفصل همین ردیف (پنجرهٔ «موجودی نقد و بانک» `T9` و صورتحساب تمام‌صفحه `A9` با شناسهٔ آن باز می‌شوند). */
    val account: Account? = null,
)
