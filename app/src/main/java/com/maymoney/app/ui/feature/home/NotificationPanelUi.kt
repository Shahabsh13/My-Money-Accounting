package com.maymoney.app.ui.feature.home

/**
 * پنجرهٔ «مرکز اعلان‌ها و یادآوری‌ها» (زنگ سربرگ، `i9` در 067 + صندوق 000b): اعلان‌ها به ترتیب نزولی زمان ([items])، «خواندن همه»
 * فعال فقط با اعلان خوانده‌نشده ([anyUnread]). [themeRaw] = `hesabno:theme`.
 */
data class NotificationPanelUi(
    val items: List<NotificationItemUi>,
    val anyUnread: Boolean,
    val themeRaw: String?,
)
