package com.maymoney.app.domain.model

/**
 * نمای پنجرهٔ «تنظیمات صفحه اول» (`jk`): ردیف‌های [active] به ترتیب نمایش و [inactive] («سایر ویجت‌ها»)، شمارنده‌ها با ارقام فارسی
 * (فقط ردیف‌های فهرست‌شده، B120) و متن خالی هر بخش (null وقتی ردیف دارد).
 */
data class HomeWidgetsView(
    val active: List<HomeWidgetRow>,
    val inactive: List<HomeWidgetRow>,
    val activeCount: String,
    val inactiveCount: String,
    val activeEmpty: String?,
    val inactiveEmpty: String?,
)
