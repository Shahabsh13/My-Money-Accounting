package com.maymoney.app.nativepreview

/**
 * کلیدهای Intent اعلان سیستمی یادآورها (نسخهٔ نصبی، `nativeapp.ReminderAlarms`): مقصد (`home`/`checks`/`loans`) و شناسهٔ
 * سیستمی اعلان در صندوق «مرکز اعلان‌ها» تا میزبان هنگام باز شدن از اعلان صفحهٔ مقصد را باز و اعلان را خوانده کند.
 */
object NotificationExtras {
    const val TARGET = "maymoney_open_target"
    const val ID = "maymoney_notification_id"
}
