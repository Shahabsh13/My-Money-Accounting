package com.maymoney.app.domain.model

/** سرفصلی از `accounts_v5` با فیلدهایی که تطبیق بانک پیامک (`_0`) می‌خواند: نام، گروه و `bankName`. */
data class BankSmsBankAccount(
    val name: String?,
    val group: String?,
    val bankName: String?,
)
