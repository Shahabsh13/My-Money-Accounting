package com.maymoney.app.nativeapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** N30: پس از نصب نسخهٔ تازه (`MY_PACKAGE_REPLACED`) ⇒ اعلان «به‌روزرسانی شد — باز کنید» (لمس ⇒ برنامه) و پاک کردن فایل دانلود. */
class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        AppUpdater.get(context).cleanup()
        val name = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
        UpdateNotifier.showUpdated(context, name)
    }
}
