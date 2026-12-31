package com.maymoney.app.nativeapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

/**
 * N30: نتیجهٔ نشست PackageInstaller. `STATUS_PENDING_USER_ACTION` (بار اول یا بی اجازهٔ نصب بی‌پرسش) ⇒ صفحهٔ تأیید سیستم باز می‌شود و
 * کاربر «نصب» را می‌زند؛ شکست ⇒ اعلان نرم. موفقیت را `MY_PACKAGE_REPLACED` ([PackageReplacedReceiver]) اعلام می‌کند.
 */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                confirm?.let { launch(context, it) }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
            else -> UpdateNotifier.showFailed(context, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
        }
    }

    companion object {
        /** صفحهٔ سیستمی (تأیید نصب/اجازهٔ نصب) از Activity باز (B216: برگشت از آن قفل نمی‌کند) یا با NEW_TASK. */
        fun launch(context: Context, intent: Intent) {
            com.maymoney.app.nativepreview.ExternalFlow.mark()
            runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { android.util.Log.e("MyMoneyUpdater", "could not open system screen", it) }
        }
    }
}
