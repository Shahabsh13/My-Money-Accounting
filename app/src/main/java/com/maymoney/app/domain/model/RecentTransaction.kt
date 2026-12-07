package com.maymoney.app.domain.model

/** یک ردیف «آخرین تراکنش‌ها»ی خانه با رشته‌هایی که WebView نشان می‌دهد. */
data class RecentTransaction(
    val position: Int,
    /** `title` (سند مرکب: «سند مرکب»، اسکریپت 189). */
    val title: String,
    val kind: RecentKind,
    /** `account || "حساب مبدأ"`. */
    val accountLabel: String,
    val amount: Long?,
    /** متن `reversalOfDocNumber || ""` اگر `isReversal` درست است، وگرنه null. */
    val reversalOf: String?,
    val corrected: Boolean,
    /** تاریخ خام سند. */
    val date: String?,
    val icon: RecentIcon,
)
