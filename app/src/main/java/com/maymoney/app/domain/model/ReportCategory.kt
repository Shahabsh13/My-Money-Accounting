package com.maymoney.app.domain.model

/**
 * یک ردیف «پولم کجا خرج شده؟/از کجا اومده؟» (`ze` در `rq`): نام گروه، جمع، درصد از مخرج، رنگ/آیکون و اولین
 * سرفصل هم‌نام (`account.name.trim() === name`) برای آیکون ردیف.
 */
data class ReportCategory(
    val name: String,
    val total: Long,
    val percentage: Double,
    val meta: ReportCategoryMeta,
    val matchedAccount: Account?,
)
