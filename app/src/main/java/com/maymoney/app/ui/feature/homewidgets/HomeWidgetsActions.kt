package com.maymoney.app.ui.feature.homewidgets

/** کنش‌های پنجرهٔ «تنظیمات صفحه اول» (همه از ViewModel). */
data class HomeWidgetsActions(
    val onUp: (String) -> Unit = {},
    val onDown: (String) -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onAdd: (String) -> Unit = {},
    val onDragStart: (String) -> Unit = {},
    val onDragOver: (String?) -> Unit = {},
    val onDragEnd: () -> Unit = {},
    val onReset: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onClose: () -> Unit = {},
)
