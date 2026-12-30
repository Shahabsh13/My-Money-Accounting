package com.maymoney.app.ui.feature.home

/**
 * یک ردیف «مرکز اعلان‌ها»: عنوان، متن، زمان ساخت با `toLocaleString("fa-IR")` ([time]، مثل «۱۴۰۵/۹/۱۶, ۹:۰۵:۰۷») و
 * «خوانده‌شده»/«خوانده‌نشده» ([read]).
 */
data class NotificationItemUi(
    val id: String,
    val title: String,
    val body: String,
    val time: String,
    val read: Boolean,
)
