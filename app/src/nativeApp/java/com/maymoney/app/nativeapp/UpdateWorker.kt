package com.maymoney.app.nativeapp

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** N30: بررسی روزانهٔ نسخهٔ تازه (WorkManager، فقط با شبکه؛ فقط نسخهٔ نصبی/release). خطای شبکه/VPN بی‌صدا تا اجرای بعد. */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { AppUpdater.get(applicationContext).checkAndNotify() }.onFailure { android.util.Log.w("MyMoneyUpdater", "daily check failed", it) }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "mymoney-update-check-daily"

        fun schedule(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<UpdateWorker>(24, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
            }.onFailure { android.util.Log.e("MyMoneyUpdater", "update check scheduling failed", it) }
        }
    }
}
