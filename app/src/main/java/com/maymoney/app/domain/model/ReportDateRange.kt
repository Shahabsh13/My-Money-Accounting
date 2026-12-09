package com.maymoney.app.domain.model

/** بازهٔ تاریخ گزارش (`start`..`end`، رشتهٔ `yyyy/MM/dd` که با مقایسهٔ رشته‌ای مثل WebView بریده می‌شود). */
data class ReportDateRange(val start: String, val end: String)
