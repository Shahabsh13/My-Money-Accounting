package com.maymoney.app.domain.model

/** نتیجهٔ «خروجی PDF و اشتراک‌گذاری» صورتحساب: فایل PDF ([file]، همان `W$`) و متن خلاصه‌ای که در کلیپ‌بورد کپی می‌شود ([summary]). */
class StatementShareExport(
    val file: ExportFile,
    val summary: String,
)
