package com.maymoney.app.domain.model

/** نتیجهٔ یک گذر پیوند (B155): فقط سطرهایی که شناسه‌شان عوض می‌شود، با شمارش همهٔ نام‌ها. */
data class AccountLinkPlan(
    val documents: List<DocumentAccountRefs>,
    val legs: List<LegAccountRef>,
    val counts: AccountLinkCounts,
)
