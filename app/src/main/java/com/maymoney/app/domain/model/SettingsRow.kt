package com.maymoney.app.domain.model

/** یک ردیف `Ql` صفحهٔ «تنظیمات پایه»: عنوان، زیرنویس و نشان مقدار (`valueBadge`). */
data class SettingsRow(
    val kind: SettingsRowKind,
    val title: String,
    val subtitle: String,
    val badge: String,
)
