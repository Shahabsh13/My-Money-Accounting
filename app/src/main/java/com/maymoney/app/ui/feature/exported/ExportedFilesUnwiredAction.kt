package com.maymoney.app.ui.feature.exported

/**
 * دکمه‌های صفحهٔ «فایل‌های خروجی» که در فاز الف فقط ظاهرند (هیچ نوشتن در `hesabno:exported_files`، هیچ فایل): «ذخیره» /
 * «ذخیره فایل»، حذف یک قلم و «حذف همه» در لایهٔ پاک‌سازی (پاک‌سازی و حذف در فاز ج).
 */
enum class ExportedFilesUnwiredAction { SAVE, DELETE, CLEAR_ALL }
