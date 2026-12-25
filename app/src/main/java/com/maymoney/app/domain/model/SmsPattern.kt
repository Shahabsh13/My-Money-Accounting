package com.maymoney.app.domain.model

/**
 * الگوی پیامک سفارشی کاربر (`hesabno:payambank:custom_patterns`، فرم `ge` زبانهٔ «الگوهای پیامک» در `zq`).
 *
 * @property bankName رشتهٔ JS یا null (`T1` الگوی بی `bankName` رشته‌ای را نادیده می‌گیرد).
 * @property typeRule `auto` / `income` / `expense`.
 * @property amountPrefix null یعنی کلید نبود (`W.trim() || void 0`).
 * @property extraJson کلیدهای ناشناخته/نوع نامنتظره برای حفظ بی‌اتلاف.
 */
data class SmsPattern(
    val id: String?,
    val bankName: String?,
    val bankKeyword: String?,
    val typeRule: String?,
    val incomeKeywords: String?,
    val expenseKeywords: String?,
    val amountPrefix: String?,
    val sampleSms: String?,
    val createdAt: String?,
    val extraJson: String? = null,
)
