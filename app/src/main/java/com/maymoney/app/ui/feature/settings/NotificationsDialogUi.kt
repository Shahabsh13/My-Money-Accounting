package com.maymoney.app.ui.feature.settings

/**
 * نمای پنجرهٔ «اعلان‌ها» (فاز C، C-8): زبانه‌های 075، کلید و ساعت یادآوری، فهرست درون‌خطی روزهای 076. [fullPage] مثل
 * [SecurityDialogUi.fullPage] (با رفتن به زبانهٔ «چک وام و قسط» کارت بلند می‌شود و تمام‌صفحه می‌ماند).
 */
data class NotificationsDialogUi(
    val title: String,
    val tabDaily: String,
    val tabChecks: String,
    val checksTab: Boolean,
    val reminderTitle: String,
    val reminderSubtitle: String,
    val reminderOn: Boolean,
    val timeLabel: String,
    val time: String,
    val save: String,
    val checksTitle: String,
    val checksText: String,
    val choices: List<CheckAlertChoiceUi>,
    val confirm: String,
    val fullPage: Boolean = false,
)
