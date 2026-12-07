package com.maymoney.app.ui.feature.home

/**
 * ردیف آمادهٔ نمودار افقی سرفصل‌ها. [icon] شکلک سرفصل (ردیف 159) یا شمارهٔ ردیف (فهرست هسته، [indexIcon]);
 * null یعنی تصویر نشانی‌دار که هنوز بومی رسم نمی‌شود. [fraction] پهنای میله (۰ تا ۱).
 */
data class CategoryBarRowUi(
    val name: String,
    val icon: String?,
    val indexIcon: Boolean,
    val loanLogo: Boolean,
    val amountText: String,
    val percentText: String,
    val fraction: Float,
)
