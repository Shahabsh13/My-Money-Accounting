package com.maymoney.app.domain.model

/**
 * قلم `hesabno:shortcuts` همان‌طور که صفحهٔ «مدیریت میانبرها» (`P9`، بند ۳) آن را می‌خواند.
 *
 * @property key کلید React (`String(id)`).
 * @property amountText `String(amount)` وقتی truthy است، وگرنه null («مبلغ متغیر»).
 * @property toAccount `to` وقتی truthy، وگرنه null.
 * @property fromAccount `from` وقتی truthy، وگرنه null.
 * @property enabled درستی JS مقدار `enabled` (truthy).
 */
data class ShortcutRecord(
    val position: Int,
    val key: String,
    val name: String?,
    val type: String?,
    val amountText: String?,
    val toAccount: String?,
    val fromAccount: String?,
    val enabled: Boolean,
)
