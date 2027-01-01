package com.maymoney.app.ui.feature.home

/**
 * یک ردیف «مرکز اعلان‌ها»: عنوان، متن، زمان ساخت با `toLocaleString("fa-IR")` ([time]، مثل «۱۴۰۵/۹/۱۶, ۹:۰۵:۰۷») و
 * خوانده‌شده/خوانده‌نشده ([read]). B228: ردیف فشرده (عنوان + یک سطر متن، زمان در کنار، خوانده‌نشده = نقطهٔ کوچک)؛ [count] > ۱
 * یعنی دستهٔ پیامک‌های بانکی یک بار خواندن ([id] = `group:…`) با عنوان «N پیامک بانکی تازه — بانک» و مبلغ‌ها در [body].
 */
data class NotificationItemUi(
    val id: String,
    val title: String,
    val body: String,
    val time: String,
    val read: Boolean,
    val count: Int = 1,
)
