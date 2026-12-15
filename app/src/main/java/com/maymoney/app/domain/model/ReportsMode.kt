package com.maymoney.app.domain.model

/** حالت صفحهٔ «گزارش‌ها» (`hesabno:reportsMode`): «ساده» یا «پیشرفته». */
enum class ReportsMode(val raw: String) {
    SIMPLE("simple"),
    ADVANCED("advanced"),
}
