package com.maymoney.app.domain.model

/**
 * قلم `hesabno:budgets` به شکل رکوردی که فرم WebView (`Dq`) و مدل ۵۰-۳۰-۲۰ (`he` در `Mq`) می‌سازند (فاز C، C-6). [periodYear]
 * و [periodMonth] متن مقدار JSON‌اند (فرم رشته می‌نویسد؛ دادهٔ قدیمی ممکن است عدد باشد). null یعنی کلید نیست (`undefined`).
 * [position] جای قلم در آرایهٔ اصلی (۱- برای رکورد تازه). کلیدهایی که فرم نمی‌شناسد این‌جا نیستند؛ لایهٔ داده آن‌ها را هنگام
 * ویرایش نگه می‌دارد (B53).
 */
data class BudgetEntry(
    val position: Int = -1,
    val id: LegacyId?,
    val title: String?,
    val category: String?,
    val period: String?,
    val periodYear: String?,
    val periodMonth: String?,
    val periodLabel: String?,
    val limitAmount: Long?,
    val alertThresholdPercent: Long?,
    val rollover: Boolean?,
    val notes: String?,
    val status: String?,
    val createdAt: String?,
)
