package com.maymoney.app.domain.model

/**
 * فایل ساخته‌شدهٔ یک خروجی گزارش: [filename] (نام `<a download>` در WebView)، [mime] (نوع Blob)، [bytes] محتوای فایل و [record]
 * رکوردی که در بایگانی «فایل‌های خروجی» ذخیره می‌شود.
 */
class ExportFile(
    val filename: String,
    val mime: String,
    val bytes: ByteArray,
    val record: ExportedFileDraft,
)
