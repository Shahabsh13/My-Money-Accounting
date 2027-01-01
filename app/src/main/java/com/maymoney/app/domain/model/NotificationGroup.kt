package com.maymoney.app.domain.model

/**
 * B228: یک ردیف «مرکز اعلان‌ها»: یک اعلان، یا چند اعلان پیامک بانکی یک دسته (همان بانک، ساخته‌شده در یک بازهٔ کوتاه؛
 * `NotificationGroupRules.group`). [bank] نام بانک دستهٔ پیامکی؛ null برای ردیف تکی.
 */
data class NotificationGroup(val entries: List<NotificationEntry>, val bank: String?) {
    val head: NotificationEntry get() = entries.first()
    val isBatch: Boolean get() = entries.size > 1
}
