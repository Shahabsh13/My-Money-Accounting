package com.maymoney.app.domain.model

/**
 * قاعدهٔ تراکنش دوره‌ای.
 *
 * منبع در نسخهٔ WebView: `hesabno:recurring_rules`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class RecurringRule(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val title: String?,
    val type: String?,
    val amount: Long?,
    val category: String?,
    val fromAccount: String?,
    val toAccount: String?,
    val project: String?,
    val frequency: String?,
    val intervalValue: Long?,
    val dayOfMonth: Long?,
    val startDate: String?,
    val endDate: String?,
    val nextDueDate: String?,
    val lastExecutionDate: String?,
    val totalExecutions: Long?,
    val maxExecutions: Long?,
    val autoCreate: Boolean?,
    val remindDaysBefore: Long?,
    val status: String?,
    val description: String?,
    val createdAt: String?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)
