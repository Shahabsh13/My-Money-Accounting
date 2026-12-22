package com.maymoney.app.ui.feature.addtransaction

/**
 * پیوست فرم (فاز C، C-2): [label] نام فایل/«تصویر ضمیمه سند» (`Ae`)، [preview] data URL تصویر (`Pe`؛ null یعنی بی پیش‌نمایش، مثل
 * مرجع حل‌نشده B66)، [viewerOpen] نمای تمام‌صفحهٔ «مشاهده تصویر در اندازه واقعی».
 */
data class AttachmentUi(
    val label: String = "",
    val preview: String? = null,
    val viewerOpen: Boolean = false,
)
