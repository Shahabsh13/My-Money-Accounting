package com.maymoney.app.data.local.query

/** سطر خروجی [AccountLinkSql.ARCHIVES] (B156): اسناد بایگانی یک سال بسته و شناسه‌های سرفصلشان. */
data class ArchiveLinkRow(
    val rowId: Long,
    val transactionsJson: String?,
    val linksJson: String?,
)
