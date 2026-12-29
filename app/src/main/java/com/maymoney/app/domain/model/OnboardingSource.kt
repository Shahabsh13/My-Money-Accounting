package com.maymoney.app.domain.model

/**
 * خواندنی‌های اجرای اول (اسکریپت 217 WebView): کلیدهای خام `stored_values` و نام کوچک پروفایل ذخیره‌شده (`existing.firstName`).
 * null یعنی کلید نیست.
 */
data class OnboardingSource(
    val profileDoneRaw: String?,
    val inProgressRaw: String?,
    val introDoneRaw: String?,
    val profileFirstName: String?,
    val reminderRaw: String?,
    val reminderTimeRaw: String?,
    val checkAlertDaysRaw: String?,
)
