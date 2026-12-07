package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color

/** دکمهٔ سمت چپ عنوان ویجت (`headerAction` در `Ji`). */
data class WidgetHeaderAction(
    val label: String,
    val color: Color,
    val onClick: () -> Unit,
)
