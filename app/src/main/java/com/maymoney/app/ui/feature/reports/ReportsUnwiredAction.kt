package com.maymoney.app.ui.feature.reports

/**
 * کارهای «گزارش‌ها» که در فاز A فقط ظاهرند (هیچ نوشتن یا صفحه‌ای): لمس ردیف سند (WebView فرم ویرایش را باز می‌کند؛ فاز C، تصمیم
 * ۲ بند ۹) و ردیف‌های منوی پیشرفته (گزارش‌ها در برش‌های 9-3 تا 9-6 ساخته می‌شوند).
 */
enum class ReportsUnwiredAction { DOCUMENT_ROW, ADVANCED_REPORT }
