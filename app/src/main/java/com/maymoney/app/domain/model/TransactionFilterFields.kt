package com.maymoney.app.domain.model

/**
 * ستون‌هایی از یک سند که فیلتر پیشرفتهٔ فهرست تراکنش‌ها (`ke` در `067-inline.js`، فاز C برش C-1c) می‌خواند. فقط وقتی دست‌کم یک
 * فیلتر فعال است خوانده می‌شوند. [hasCheck] یعنی شیء `check` دارد؛ [tags] آرایهٔ `tags` سند (فقط متن‌ها).
 */
data class TransactionFilterFields(
    val position: Int,
    val type: String?,
    val method: String?,
    val hasCheck: Boolean,
    val account: String?,
    val destinationAccount: String?,
    val category: String?,
    val date: String?,
    val amount: Long?,
    val title: String?,
    val description: String?,
    val project: String?,
    val familyMember: String?,
    val attachment: String?,
    val tags: List<String> = emptyList(),
)
