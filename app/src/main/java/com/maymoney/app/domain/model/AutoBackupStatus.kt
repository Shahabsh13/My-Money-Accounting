package com.maymoney.app.domain.model

/**
 * وضعیت بخش «پشتیبان خودکار» صفحهٔ پشتیبان‌گیری: [enabled] کلید روشن/خاموش (پیش‌فرض روشن)، [lastCreatedAt] برچسب زمان آخرین
 * پشتیبان خودکار (`Zn()`، مثلاً «۱۰ دی ۱۴۰۵، ۱۵:۵۰»؛ null = هنوز هیچ) و [files] فایل‌های نگه‌داشته، تازه‌ترین اول.
 */
data class AutoBackupStatus(val enabled: Boolean, val lastCreatedAt: String?, val files: List<AutoBackupFile>)
