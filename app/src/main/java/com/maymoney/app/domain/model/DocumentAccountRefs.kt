package com.maymoney.app.domain.model

/**
 * نام‌ها و شناسه‌های سرفصل یک سند (سطر `transactions`، B155): هر نام کنار شناسهٔ سرفصلی که به آن پیوند خورده است (null = پیوند
 * ندارد و رفتار به نام برمی‌گردد). [rowId] شناسهٔ سطر Room است.
 */
data class DocumentAccountRefs(
    val rowId: Long,
    val type: String?,
    val hasCheck: Boolean,
    val account: String?,
    val destinationAccount: String?,
    val category: String?,
    val feeAccount: String?,
    val checkLinkedBank: String?,
    val accountId: String?,
    val destinationAccountId: String?,
    val categoryId: String?,
    val feeAccountId: String?,
    val checkLinkedBankId: String?,
)
