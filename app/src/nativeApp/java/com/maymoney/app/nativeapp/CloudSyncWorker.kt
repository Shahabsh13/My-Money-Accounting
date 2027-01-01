package com.maymoney.app.nativeapp

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.maymoney.app.domain.model.CloudSyncOutcome
import com.maymoney.app.domain.usecase.cloud.CloudSyncRules
import com.maymoney.app.ui.feature.backup.BackupViewModel
import java.util.concurrent.TimeUnit

/**
 * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): بارگذاری پس‌زمینهٔ پشتیبان ابری (WorkManager، فقط نسخهٔ نصبی مثل B199). فقط با شبکه اجرا می‌شود (صف آفلاین:
 * WorkManager منتظر برگشت اینترنت/VPN می‌ماند)؛ خطای شبکه ⇒ `retry` با تأخیر فزاینده از ۳۰ ثانیه ([CloudSyncRules.BACKOFF_BASE_MS]). ورود
 * دوباره لازم/خطای دیگر ⇒ تکرار نمی‌شود (پنل پشتیبان‌گیری پیامش را نشان می‌دهد). کار واقعی در `CloudSyncUseCase.sync`.
 */
class CloudSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val sync = ReminderAlarms.cloudContainer(applicationContext).cloudSync  // B218: فقط این کار گوگل را می‌سازد
        val outcome = runCatching { sync.sync(BackupViewModel.stampAt(System.currentTimeMillis()), force = false) }
            .onFailure { android.util.Log.e(TAG, "cloud sync failed", it) }
            .getOrDefault(CloudSyncOutcome.FAILED)
        if (outcome != CloudSyncOutcome.UNCHANGED) android.util.Log.i(TAG, "cloud sync: $outcome (attempt $runAttemptCount)")
        if (CloudSyncRules.shouldRetry(outcome)) return if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.success()
        // تغییری که هنگام بارگذاری رسید ⇒ یک اجرای دیگر پس از همین.
        if (outcome == CloudSyncOutcome.UPLOADED && sync.hasPending()) enqueue(applicationContext)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "mymoney-cloud-sync"
        private const val TAG = "MyMoneyCloudSync"
        private const val MAX_ATTEMPTS = 30

        /**
         * یک اجرا در صف (APPEND_OR_REPLACE: اجرای در جریان قطع نمی‌شود و اجرای تازه پس از آن می‌آید؛ اجرای دوم اگر چیزی نمانده باشد بی
         * بارگذاری تمام می‌شود). debounce چندثانیه‌ای پیش از صدا زدن این در [CloudAutoSync] است.
         */
        fun enqueue(context: Context) {
            runCatching {
                val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, CloudSyncRules.BACKOFF_BASE_MS, TimeUnit.MILLISECONDS)
                    .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
            }.onFailure { android.util.Log.e(TAG, "cloud sync scheduling failed", it) }
        }
    }
}
