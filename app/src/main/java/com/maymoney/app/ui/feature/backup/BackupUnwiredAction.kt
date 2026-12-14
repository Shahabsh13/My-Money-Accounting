package com.maymoney.app.ui.feature.backup

/**
 * دکمه‌های پنجرهٔ پشتیبان‌گیری که در فاز الف فقط ظاهرند (هیچ نوشتن در `kv_store`/Room/فایل و هیچ اتصال درایو؛ فاز ج):
 * اتصال/همگام‌سازی/تغییر مسیر/قطع درایو، دانلود JSON، اکسل، ابزار پارمیس، انتخاب فایل از درایو/دستگاه، «پشتیبان‌گیری و
 * ریست»، «ریست بدون پشتیبان» و «تعمیر ایمن».
 */
enum class BackupUnwiredAction {
    DRIVE_CONNECT, DRIVE_SYNC, DRIVE_CHANGE, DRIVE_DISCONNECT, DOWNLOAD_JSON, DOWNLOAD_EXCEL,
    PARMIS_TOOL, RESTORE_FROM_DRIVE, RESTORE_FROM_DEVICE, BACKUP_AND_RESET, RESET_WITHOUT_BACKUP, SAFE_REPAIR,
}
