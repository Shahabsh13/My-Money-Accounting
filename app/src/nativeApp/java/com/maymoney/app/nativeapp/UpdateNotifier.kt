package com.maymoney.app.nativeapp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.maymoney.app.R
import com.maymoney.app.domain.model.UpdateRelease
import com.maymoney.app.domain.usecase.update.UpdateRules
import com.maymoney.app.nativepreview.NotificationExtras

/** N30: اعلان‌های سیستمی به‌روزرسان (کانال «به‌روزرسانی برنامه»): نسخهٔ تازه، نصب انجام شد، شکست نصب. */
object UpdateNotifier {
    private const val CHANNEL_ID = "maymoney_updates"
    private const val ID_AVAILABLE = 7301
    private const val ID_UPDATED = 7302
    private const val ID_FAILED = 7303

    private fun ensureChannel(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "به‌روزرسانی برنامه", NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun post(context: Context, id: Int, title: String, body: String, target: String?): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching {
            ensureChannel(nm)
            val open = (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (target != null) {
                    putExtra(NotificationExtras.TARGET, target)
                    data = Uri.parse("maymoney://update/$id")
                }
            }
            val pi = PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            @Suppress("DEPRECATION")
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL_ID) else Notification.Builder(context)
            nm.notify(
                id,
                builder.setSmallIcon(R.mipmap.ic_launcher).setContentTitle(title).setContentText(body)
                    .setStyle(Notification.BigTextStyle().bigText(body)).setAutoCancel(true).setContentIntent(pi).build(),
            )
        }.isSuccess
    }

    fun showAvailable(context: Context, release: UpdateRelease): Boolean =
        post(context, ID_AVAILABLE, UpdateRules.title(release.versionName), UpdateRules.BODY, UpdateRules.target(release))

    fun showUpdated(context: Context, versionName: String) {
        post(context, ID_UPDATED, UpdateRules.UPDATED_TITLE, UpdateRules.updatedBody(versionName), null)
    }

    fun showFailed(context: Context, message: String?) {
        post(context, ID_FAILED, "نصب به‌روزرسانی انجام نشد", message?.takeIf { it.isNotBlank() } ?: "دوباره از کارت به‌روزرسانی امتحان کنید.", null)
    }
}
