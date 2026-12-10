package com.maymoney.app.domain.model

/**
 * نمای صندوق «پیامبانک هوشمند».
 *
 * @property pendingCount تعداد پیامک‌های ثبت‌نشده (`ie`؛ نشان سربرگ و زبانه وقتی > ۰).
 * @property totalCount کل پیامک‌ها (دکمهٔ «خالی کردن صندوق» وقتی > ۰).
 * @property cards کارت‌های پس از فیلتر و جست‌وجو؛ خالی = جعبهٔ «هیچ پیامکی …».
 */
data class BankSmsPageView(
    val pendingCount: Int,
    val totalCount: Int,
    val filter: BankSmsFilter,
    val query: String,
    val cards: List<BankSmsCard>,
)
