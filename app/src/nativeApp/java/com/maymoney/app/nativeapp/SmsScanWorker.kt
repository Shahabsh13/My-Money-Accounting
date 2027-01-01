package com.maymoney.app.nativeapp

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.maymoney.app.domain.usecase.payambank.SmsInboxScanRules
import java.util.concurrent.TimeUnit

/**
 * B219 (تأیید مالک ۲۰۲۷-۰۱-۰۱؛ لایهٔ ۲ اطمینان پیامک): هر [SmsInboxScanRules.PERIOD_MINUTES] دقیقه (کمینهٔ WorkManager؛ بی شرط شبکه/شارژ)
 * صندوق گوشی از آخرین نشانگر خوانده می‌شود ([SmsCaptureGate.scanInbox]) تا پیامکی که گیرنده از دست داد (برنامهٔ کشته‌شده، شروع خودکار بسته،
 * مهلت تمام‌شده) دیر ولی حتماً برسد. B220 (لایهٔ ۳): همان یک بار پس از روشن شدن گوشی ([runNow]). بی `READ_SMS` هیچ. بی شبکه و بی گوگل.
 */
class SmsScanWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { SmsCaptureGate.scanInbox(applicationContext, inputData.getString(KEY_REASON) ?: "periodic") }
            .onFailure { android.util.Log.e(TAG, "sms inbox scan failed", it) }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC = "mymoney-sms-scan-periodic"
        private const val UNIQUE_NOW = "mymoney-sms-scan-now"
        private const val KEY_REASON = "reason"
        private const val TAG = "MyMoneySms"

        /** KEEP: باز شدن‌های بعدی زمان‌بندی را از نو شروع نمی‌کنند. */
        fun schedule(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<SmsScanWorker>(SmsInboxScanRules.PERIOD_MINUTES, TimeUnit.MINUTES).build()
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniquePeriodicWork(UNIQUE_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
            }.onFailure { android.util.Log.e(TAG, "sms scan scheduling failed", it) }
        }

        /** یک خواندن همین حالا (روشن شدن گوشی). */
        fun runNow(context: Context, reason: String) {
            runCatching {
                val request = OneTimeWorkRequestBuilder<SmsScanWorker>()
                    .setInputData(androidx.work.workDataOf(KEY_REASON to reason))
                    .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(UNIQUE_NOW, ExistingWorkPolicy.REPLACE, request)
            }.onFailure { android.util.Log.e(TAG, "sms scan ($reason) failed to start", it) }
        }
    }
}
