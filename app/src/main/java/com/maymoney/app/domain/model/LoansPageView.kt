package com.maymoney.app.domain.model

/**
 * نمای کامل صفحه برای یک زبانه. [activeCountText]/[completedCountText] متن شمارندهٔ دو زبانهٔ وضعیت 195؛
 * [emptyTitle] و [emptyBody] جعبهٔ خالی اصلی (یا فقط [emptyTitle] برای جعبهٔ «موردی با اقساط در حال پرداخت…» 195،
 * با [emptyIsCompact]). [schedule] null یعنی نمای فهرست.
 */
data class LoansPageView(
    val tab: LoanPageTab,
    val summary: LoanPageSummary,
    val activeCountText: String,
    val completedCountText: String,
    val filter: LoanListFilter,
    val cards: List<LoanCard>,
    val emptyTitle: String?,
    val emptyBody: String?,
    val emptyButton: String?,
    val emptyIsCompact: Boolean,
    val schedule: LoanScheduleView?,
)
