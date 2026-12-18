package com.maymoney.app.domain.model

/**
 * انتخاب «صورتحساب و گردش» (`f` در `mS`): یک گروه کامل ([isGroup]، مثل «کل هزینه‌ها» از `cb`) یا یک حساب ([account]). [group] گروه
 * حساب‌داری، [picture] شکلک (گروه‌ها: 💸/💰/🏦/💵/👥/🏢/📜).
 */
data class StatementSelection(
    val isGroup: Boolean,
    val id: String,
    val name: String,
    val group: String,
    val picture: String?,
    val account: Account?,
)
