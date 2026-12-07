package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color

/**
 * دکمهٔ سمت چپ عنوان ویجت (`headerAction` در `Ji`). با [background] دکمهٔ رنگی بدون حاشیه و فلش است
 * (مثل «مشاهده وام‌ها»)؛ بدون آن، دکمهٔ خاکستری با حاشیه و فلش. [labelColor] اگر داده شود رنگ برچسب است
 * (در تم روشن اسکریپت 901 برچسب را تیره‌تر از فلش می‌کند)؛ وگرنه برچسب هم [color] است.
 */
data class WidgetHeaderAction(
    val label: String,
    val color: Color,
    val background: Color? = null,
    val labelColor: Color? = null,
    val onClick: () -> Unit,
)
