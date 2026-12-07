package com.maymoney.app.domain.model

/** میانبرهای فعال (`enabled`) و قواعد دوره‌ای فعال (`status` تهی یا `active`) خانه، به ترتیب اصلی. */
data class HomeQuickLists(
    val shortcuts: List<Shortcut>,
    val recurring: List<RecurringRule>,
    /** تعداد وام‌های فعال (`De`: `status === "active" || !status`). */
    val activeLoans: Int = 0,
)
