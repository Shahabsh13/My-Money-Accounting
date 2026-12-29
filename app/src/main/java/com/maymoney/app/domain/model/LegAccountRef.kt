package com.maymoney.app.domain.model

/**
 * نام و شناسهٔ سرفصل یک قلم سند مرکب (سطر `transaction_legs`، B155). [side] `source`/`destination` و [type] نوع سند والد است
 * (برای ترجیح گروه هنگام نام تکراری).
 */
data class LegAccountRef(val rowId: Long, val side: String, val type: String?, val account: String?, val accountId: String?)
