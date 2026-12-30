package com.maymoney.app.domain.model

/**
 * دادهٔ صفحهٔ «آموزش پیامک بانک» (B179): پیامک نامفهوم ([item]، null = فقط گذاشتن شمارهٔ فرستنده)، عددهای متنش ([choices])، بانک‌های
 * کاربر ([banks]) و بانک پیش‌گزیده ([bankKey]).
 */
data class SmsSampleSource(
    val item: SuspiciousSms?,
    val choices: List<SmsAmountChoice>,
    val banks: List<SmsSampleBank>,
    val bankKey: String?,
)
