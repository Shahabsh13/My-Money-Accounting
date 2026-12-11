package com.maymoney.app.domain.model

/**
 * دادهٔ خام صفحهٔ دوتایی «دوره‌ای و میانبرهای سریع»: قواعد دوره‌ای و میانبرها به ترتیب اصلی، امروز تهران (`Rt`،
 * `yyyy/MM/dd`) و لوگوی بانک برای هر `bankLogoKey` کارت‌ها که در فهرست لوگوهای رسمی هست.
 */
data class RecurringPageSource(
    val rules: List<RecurringRuleRecord>,
    val shortcuts: List<ShortcutRecord>,
    val today: String,
    val bankLogos: Map<String, ByteArray> = emptyMap(),
)
