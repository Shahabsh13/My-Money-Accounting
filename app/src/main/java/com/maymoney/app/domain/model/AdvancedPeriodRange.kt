package com.maymoney.app.domain.model

/**
 * بازهٔ تاریخ یک گزارش پیشرفته با برچسب آن. [start]/[end] کلید `yyyy/MM/dd`؛ رشتهٔ خالی یعنی بی‌کران (WebView همان شرط
 * `!(start && key < start || end && key > end)` را دارد).
 */
data class AdvancedPeriodRange(val start: String, val end: String, val label: String)
