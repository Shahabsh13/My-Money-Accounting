package com.maymoney.app.domain.model

/**
 * نمای فقط-خواندنی صفحهٔ «دوره‌های مالی».
 *
 * @property periods دوره‌های نمایشی (بدون سال نمونهٔ 059؛ فهرست خالی ⇒ پیش‌فرض `H4` فقط در حافظه) به ترتیب کارت‌ها.
 * @property active سال مالی فعال (`Iq`)؛ پیش‌نمایش [preview] و کارت‌های باز همیشه از این سال‌اند.
 * @property separator جداکنندهٔ هزارگان (`uk`).
 * @property newPeriodTitle پیش‌فرض‌های «تعریف دوره مالی جدید».
 */
data class FiscalYearPageView(
    val countText: String,
    val cards: List<FiscalPeriodCard>,
    val periods: List<FiscalPeriodRecord>,
    val active: FiscalPeriodRecord,
    val preview: FiscalYearPreview,
    val documentCount: Int,
    val separator: String,
    val newPeriodTitle: String,
    val newPeriodStartDate: String,
    val newPeriodEndDate: String,
)
