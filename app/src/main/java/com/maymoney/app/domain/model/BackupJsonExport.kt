package com.maymoney.app.domain.model

/** فایل «دانلود فایل پشتیبان (JSON)» (`Q$`): [text] متن، [filename] نام پیشنهادی، [accounts]/[documents] شمارها برای رکورد بایگانی. */
data class BackupJsonExport(val text: String, val filename: String, val accounts: Int, val documents: Int)
