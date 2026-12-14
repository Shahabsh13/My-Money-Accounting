package com.maymoney.app.domain.model

/**
 * گزارش HTML ذخیره‌شده در یک خروجی PDF (`contentHtml` تولیدشده با `W$`)، به‌صورت ساخت‌یافته تا Native آن را بومی (ساده‌شده)
 * نشان دهد: عنوان، زیرعنوان و بخش پررنگ آن، جفت‌های کادر اطلاعات، سرستون‌ها و ردیف‌های جدول، جمع‌ها و پانویس. HTML هرگز
 * اجرا یا در WebView بارگذاری نمی‌شود.
 */
data class ExportedHtmlReport(
    val title: String,
    val subtitle: String,
    val subtitleStrong: String,
    val meta: List<Pair<String, String>>,
    val headers: List<String>,
    val rows: List<List<String>>,
    val totals: List<Pair<String, String>>,
    val footer: String,
)
