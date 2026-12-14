package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.DataHealthProbe
import com.maymoney.app.domain.model.ExportedFileRecord

/**
 * خواندن فقط-خواندنی پنجرهٔ «پشتیبان‌گیری و بازیابی» و صفحهٔ «فایل‌های خروجی» (بند ۷) از پایگاه دادهٔ Native. هیچ متد
 * نوشتنی ندارد: برخلاف `vq` در WebView، `hesabno:local_snapshots` هنگام باز شدن بازنویسی نمی‌شود و `hesabno:currency`
 * خوانده/نوشته/پاک نمی‌شود.
 */
interface BackupPageRepository {
    /** `hesabno:last_backup_date` (خام). */
    suspend fun getLastBackupDate(): String?

    /** شمار اسناد (`hesabno:transactions.length`). */
    suspend fun getDocumentCount(): Int

    /** وضعیت هر کلید [keys] برای «بررسی سلامت داده‌ها»، به همان ترتیب. */
    suspend fun getDataHealthProbes(keys: List<String>): List<DataHealthProbe>

    /** قلم‌های `hesabno:exported_files` به ترتیب ذخیره (مقدار نامعتبر/غیرآرایه ⇒ فهرست خالی). */
    suspend fun getExportedFiles(): List<ExportedFileRecord>
}
