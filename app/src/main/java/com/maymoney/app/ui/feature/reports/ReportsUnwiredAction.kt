package com.maymoney.app.ui.feature.reports

/**
 * کارهای «گزارش‌ها» که در فاز A فقط ظاهرند (هیچ نوشتن یا صفحه‌ای): لمس ردیف سند (WebView فرم ویرایش را باز می‌کند؛ فاز C، تصمیم
 * ۲ بند ۹) و ردیف‌های منوی پیشرفته‌ای که هنوز صفحه ندارند (9-4 تا 9-6؛ «خلاصه گزارش مالی» از 9-3 باز می‌شود).
 */
enum class ReportsUnwiredAction {
    DOCUMENT_ROW,
    ADVANCED_REPORT,

    /** دکمه‌های خروجی اکسل/PDF (بند 9-5؛ WebView فایل می‌سازد و ذخیره می‌کند، فاز C). */
    EXPORT,
}
