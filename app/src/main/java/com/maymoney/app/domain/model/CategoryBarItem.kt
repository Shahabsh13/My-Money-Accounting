package com.maymoney.app.domain.model

/**
 * ردیف نمودار افقی سرفصل‌ها که اسکریپت `159-hesabno-horizontal-category-compound-split` می‌سازد.
 * [picture] همان `clean(account.picture)` سرفصل هم‌نام است (null یعنی «📁»)؛ [loanLogo] یعنی نام شامل «وام/تسهیلات» است.
 */
data class CategoryBarItem(
    val name: String,
    val amount: Long,
    val picture: String?,
    val loanLogo: Boolean,
)
