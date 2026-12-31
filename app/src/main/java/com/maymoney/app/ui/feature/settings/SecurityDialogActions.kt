package com.maymoney.app.ui.feature.settings

/** کنش‌های پنجرهٔ «قفل امنیتی برنامه» (همه از ViewModel). */
data class SecurityDialogActions(
    val onLock: (Boolean) -> Unit = {},
    val onPin: (String) -> Unit = {},
    val onConfirm: (String) -> Unit = {},
    val onPinEye: () -> Unit = {},
    val onConfirmEye: () -> Unit = {},
    val onBiometric: (Boolean) -> Unit = {},
    val onSave: () -> Unit = {},
    val onClose: () -> Unit = {},
    /** B212: گزینهٔ «قفل خودکار» (همان لحظه در `device_preferences` نوشته می‌شود). */
    val onAutoLock: (String) -> Unit = {},
)
