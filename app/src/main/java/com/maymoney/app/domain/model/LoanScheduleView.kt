package com.maymoney.app.domain.model

/**
 * نمای «زمان‌بندی اقساط» (دسترسی فقط از «مشاهده و تسویه اقساط این …»؛ زبانه‌های اصلی را 195 پنهان می‌کند).
 * [overdueCount] و [totalCount] روی همهٔ اقساط آن زبانه‌اند (نه فقط وام انتخاب‌شده)؛ [options] نام وام‌ها برای فهرست
 * کشویی و [selectedText] متن گزینهٔ انتخاب‌شده.
 */
data class LoanScheduleView(
    val selection: LoanScheduleSelection,
    val overdueCount: Int,
    val totalCount: Int,
    val bannerText: String?,
    val selectedText: String,
    val options: List<Pair<LegacyId?, String>>,
    val rows: List<InstallmentRow>,
    val emptyText: String,
)
