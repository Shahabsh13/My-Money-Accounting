package com.maymoney.app.domain.model

/**
 * B156 — یک نام سرفصل بیرون از جدول اسناد (بودجه، قاعدهٔ دوره‌ای، میانبر، وام، قسط) با شناسهٔ پیوندش: [rowId] سطر Room، [slot] نام
 * ستون شناسه (مثلاً `budgets.categoryId`)، [field]/[type] قاعدهٔ ترجیح گروه همان‌طور که سندِ ساخته‌شده از این سطر آن را می‌خواند،
 * [name] نام ذخیره‌شده و [id] شناسهٔ فعلی (null = بی پیوند).
 */
data class LinkFieldRef(
    val rowId: Long,
    val slot: String,
    val field: AccountLinkField,
    val type: String?,
    val name: String?,
    val id: String?,
)
