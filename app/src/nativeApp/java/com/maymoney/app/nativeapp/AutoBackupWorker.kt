package com.maymoney.app.nativeapp

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.maymoney.app.domain.model.AutoBackupRunResult
import com.maymoney.app.domain.model.AutoBackupTrigger
import com.maymoney.app.ui.feature.backup.BackupViewModel
import java.util.concurrent.TimeUnit

/**
 * پشتیبان خودکار روزانهٔ نسخهٔ نصبی (قابلیت تازهٔ مالک ۲۰۲۶-۱۲-۳۱، B199؛ WebView نداشت): کار دوره‌ای ۲۴ ساعته‌ی WorkManager (بی شرط شبکه/شارژ،
 * پس از روشن شدن دوبارهٔ گوشی هم ادامه دارد) و پشتیبان جایگزین هنگام باز شدن برنامه اگر ۲۴ ساعت از آخرین گذشته باشد ([onAppOpened]).
 * قاعده‌ها، نام فایل، نگه‌داری ۷ فایل و پرش از پایگاه خالی/اجرای اول در `AutoBackupUseCase`/`AutoBackupRules`. هیچ اعلان و هیچ کاری روی
 * رشتهٔ اصلی؛ همیشه ریال و هرگز `hesabno:currency`.
 */
class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        perform(applicationContext, AutoBackupTrigger.DAILY_WORK)
        // شکست نوشتن تا اجرای بعدی (یا باز شدن برنامه) صبر می‌کند؛ تلاش دوبارهٔ پیاپی لازم نیست.
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "mymoney-auto-backup-daily"
        private const val TAG = "MyMoneyAutoBackup"

        /** زمان‌بندی یک‌بارهٔ کار دوره‌ای (KEEP: باز شدن‌های بعدی برنامه زمان‌بندی را از نو شروع نمی‌کنند). */
        fun schedule(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(24, TimeUnit.HOURS).build()
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
            }.onFailure { android.util.Log.e(TAG, "auto backup scheduling failed", it) }
        }

        /** باز شدن/بازگشت به برنامه: پشتیبان جایگزین (فقط اگر ۲۴ ساعت گذشته باشد). روی رشتهٔ IO صدا زده می‌شود. */
        suspend fun onAppOpened(context: Context) = perform(context, AutoBackupTrigger.APP_OPEN)

        private suspend fun perform(context: Context, trigger: AutoBackupTrigger): AutoBackupRunResult {
            val result = runCatching {
                ReminderAlarms.container(context).autoBackup.runIfDue(trigger, BackupViewModel.stampAt(System.currentTimeMillis()))
            }.onFailure { android.util.Log.e(TAG, "auto backup ($trigger) failed", it) }.getOrDefault(AutoBackupRunResult.FAILED)
            if (result == AutoBackupRunResult.WRITTEN || result == AutoBackupRunResult.FAILED) android.util.Log.i(TAG, "auto backup ($trigger): $result")
            return result
        }
    }
}
