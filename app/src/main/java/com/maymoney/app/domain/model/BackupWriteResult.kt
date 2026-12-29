package com.maymoney.app.domain.model

/** نتیجهٔ یک نوشتن پشتیبان (بازیابی، ریست، بازگرداندن): [ok] نوشته شد، [message] پیام موفقیت یا خطای WebView. */
data class BackupWriteResult(val ok: Boolean, val message: String?)
