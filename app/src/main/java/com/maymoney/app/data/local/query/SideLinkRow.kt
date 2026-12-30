package com.maymoney.app.data.local.query

/** سطر خروجی [AccountLinkSql.SIDE_LINKS] (B156): یک نام سرفصل بیرون از اسناد با شناسهٔ پیوندش. */
data class SideLinkRow(
    val rowId: Long,
    val slot: String,
    val type: String?,
    val name: String?,
    val id: String?,
)
