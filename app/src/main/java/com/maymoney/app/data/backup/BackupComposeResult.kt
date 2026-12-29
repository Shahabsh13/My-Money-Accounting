package com.maymoney.app.data.backup

/**
 * نتیجهٔ خالص یک نوشتن پشتیبان روی نگاشت localStorage: [target] کل نگاشت تازه (null = هیچ نوشتن)، [error] پیام خطای WebView، [toast]
 * پیام موفقیت و [count] شمار اسناد/کلیدهای اعمال‌شده (برای پیام‌ها).
 */
data class BackupComposeResult(
    val target: Map<String, String>?,
    val error: String? = null,
    val toast: String? = null,
    val count: Int = 0,
)
