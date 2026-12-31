package com.maymoney.app.ui.feature.backup

/**
 * ردیف یک فایل «پشتیبان خودکار» (B199): [name] نام فایل (شناسهٔ کنش‌ها)، [dateText] برچسب روز («امروز»، «دیروز» یا «سه‌شنبه، ۹ دی ۱۴۰۵»)
 * و [sizeText] اندازه («۴۲ کیلوبایت»).
 */
data class AutoBackupFileUi(val name: String, val dateText: String, val sizeText: String)
