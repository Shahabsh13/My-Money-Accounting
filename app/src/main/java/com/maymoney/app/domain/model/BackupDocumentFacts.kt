package com.maymoney.app.domain.model

/** یک قلم آرایهٔ `transactions` فایل پشتیبان: شیء بودن، `amount` و `date`. */
data class BackupDocumentFacts(
    val isObject: Boolean,
    val amount: BackupField,
    val date: BackupField,
)
