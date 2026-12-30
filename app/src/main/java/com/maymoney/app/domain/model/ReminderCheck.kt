package com.maymoney.app.domain.model

/**
 * سند چک‌دار برای یادآور سررسید (`__hesabnoBuildCheckNotification` در 067 و `218-native-financial-reminders.js`): فقط فیلدهایی که آن
 * کد می‌خواند. [firstCompoundDestination]/[firstCompoundSource] حساب نخستین قلم `compoundDestinations`/`compoundSources`؛ null = نبود.
 */
data class ReminderCheck(
    val id: String?,
    val method: String?,
    val hasCheck: Boolean,
    val checkNumber: String?,
    val checkStatus: String?,
    val checkDueDate: String?,
    val date: String?,
    val category: String?,
    val destinationAccount: String?,
    val firstCompoundDestination: String?,
    val firstCompoundSource: String?,
    val account: String?,
    val title: String?,
)
