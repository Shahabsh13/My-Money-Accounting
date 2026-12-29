package com.maymoney.app.domain.model

/**
 * گزارش HTML ذخیره‌شده در یک خروجی PDF (`contentHtml` سازنده‌های `W$` صورتحساب، `K$` مانده‌ها و `Y$` ترازنامهٔ آزمایشی)، ساخت‌یافته
 * تا Native آن را بومی نشان دهد: عنوان و رنگ آن ([titleColor]، `.title { color }`)، رنگ خط زیر سربرگ ([accentColor]، `.header
 * { border-bottom }`)، زیرعنوان و بخش پررنگ آن، کادر اطلاعات پیش از جدول ([meta])، سطرهای سرستون با `rowspan`/`colspan`
 * ([headerRows])، ردیف‌های جدول با سبک هر خانه ([rows])، کادر جمع‌های پس از جدول ([totals]) و پانویس. رنگ‌ها ARGB (null = پیش‌فرض).
 * HTML هرگز اجرا یا در WebView بارگذاری نمی‌شود.
 */
data class ExportedHtmlReport(
    val title: String,
    val titleColor: Long?,
    val accentColor: Long?,
    val subtitle: String,
    val subtitleStrong: String,
    val meta: List<ExportedHtmlMeta>,
    val headerRows: List<List<ExportedHtmlCell>>,
    val rows: List<List<ExportedHtmlCell>>,
    val totals: List<ExportedHtmlMeta>,
    val footer: String,
)
