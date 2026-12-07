package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color

/**
 * دکمهٔ سمت چپ عنوان ویجت (`headerAction` در `Ji`). با [background] دکمهٔ رنگی بدون حاشیه و فلش است
 * (مثل «مشاهده وام‌ها»)؛ بدون آن، دکمهٔ خاکستری با حاشیه و فلش.
 */
data class WidgetHeaderAction(
    val label: String,
    val color: Color,
    val background: Color? = null,
    val onClick: () -> Unit,
)
