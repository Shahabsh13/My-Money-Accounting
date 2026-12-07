package com.maymoney.app.ui.feature.home

/** متن‌های ویجت وام‌ها: نشان، عنوان ردیف و «مانده کل بدهی». [hasLoans] یعنی `De.length > 0`. */
data class LoansUi(
    val hasLoans: Boolean,
    val badgeText: String,
    val titleText: String,
    val remainingText: String,
)
