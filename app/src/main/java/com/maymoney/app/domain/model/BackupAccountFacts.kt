package com.maymoney.app.domain.model

/** یک قلم آرایهٔ `accounts` فایل پشتیبان: شیء بودن، `name` و `group`. */
data class BackupAccountFacts(
    val isObject: Boolean,
    val name: BackupField,
    val group: BackupField,
)
