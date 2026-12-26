package com.maymoney.app.ui.feature.settings

/** کنش‌های برگهٔ «جداسازی ارقام» (همه از ViewModel). */
data class NumberFormatDialogActions(
    val onPick: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onClose: () -> Unit = {},
)
