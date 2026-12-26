package com.maymoney.app.ui.feature.settings

/** کنش‌های پنجرهٔ «اعلان‌ها» (همه از ViewModel). [onTime] انتخابگر ساعت را باز می‌کند (میزبان). */
data class NotificationsDialogActions(
    val onTab: (Boolean) -> Unit = {},
    val onReminder: (Boolean) -> Unit = {},
    val onTime: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onPickDays: (String) -> Unit = {},
    val onConfirmDays: () -> Unit = {},
    val onClose: () -> Unit = {},
)
