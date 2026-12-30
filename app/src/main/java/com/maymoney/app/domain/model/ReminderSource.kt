package com.maymoney.app.domain.model

/**
 * ورودی یادآورها از پایگاه: اسناد چک‌دار، اقساط با وامشان و تنظیم‌ها — `hesabno:checkAlertDays` ([alertDaysRaw])،
 * `hesabno:reminderTime` ([reminderTimeRaw])، `hesabno:reminder` ([reminderRaw])، `permissions.notifications !== false`
 * ([notificationsAllowed]) و متن دلخواه یادآور روزانه (`permissions.reminderTitle`/`reminderBody`، `__hesabnoGetReminderCustomText`).
 */
data class ReminderSource(
    val checks: List<ReminderCheck>,
    val installments: List<ReminderInstallment>,
    val alertDaysRaw: String?,
    val reminderTimeRaw: String?,
    val reminderRaw: String?,
    val notificationsAllowed: Boolean,
    val customTitle: String?,
    val customBody: String?,
)
