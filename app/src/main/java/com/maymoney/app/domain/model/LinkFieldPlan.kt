package com.maymoney.app.domain.model

/** نتیجهٔ یک گذر پیوند نام‌های بیرون از اسناد (B156): فقط مرجع‌هایی که شناسه‌شان عوض می‌شود، با شمارش همهٔ نام‌ها. */
data class LinkFieldPlan(
    val changed: List<LinkFieldRef>,
    val counts: AccountLinkCounts,
)
