package com.maymoney.app.data.repository

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.maymoney.app.domain.model.DevicePermissionState
import com.maymoney.app.domain.model.DeviceRequestKind
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.repository.DevicePermissionRepository

/**
 * وضعیت مجوزهای اندروید با همان قاعدهٔ `HnBridge.has*Permission`/`request*Permission` در `MainActivity` (همان APK و همان
 * مجوزها). فقط `checkSelfPermission` و `areNotificationsEnabled` خوانده می‌شوند؛ پنجرهٔ مجوز را میزبان پیش‌نمایش با
 * [manifestPermissions] باز می‌کند (فاز C، C-8c)، نه این کلاس.
 */
class DevicePermissionRepositoryImpl(context: Context) : DevicePermissionRepository {
    private val appContext: Context = context.applicationContext

    override fun current(): DevicePermissionState = DevicePermissionState(
        notifications = notifications(),
        sms = has(Manifest.permission.READ_SMS) && has(Manifest.permission.RECEIVE_SMS),
        camera = has(Manifest.permission.CAMERA),
        storage = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q || has(Manifest.permission.WRITE_EXTERNAL_STORAGE),
    )

    /**
     * `requestNotificationPermission`: اندروید ۱۳+ بی `POST_NOTIFICATIONS` ⇒ پنجره؛ اندروید ۸+ با اعلان‌های خاموش ⇒ تنظیمات
     * اعلان برنامه؛ وگرنه داده‌شده. پیامک/دوربین/حافظه: داده‌شده یا پنجره.
     */
    override fun requestKind(key: PermissionKey): DeviceRequestKind {
        val d = current()
        return when (key) {
            PermissionKey.NOTIFICATIONS -> when {
                Build.VERSION.SDK_INT >= 33 && !has(POST_NOTIFICATIONS) -> DeviceRequestKind.RUNTIME_DIALOG
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !enabled() -> DeviceRequestKind.APP_SETTINGS
                else -> DeviceRequestKind.GRANTED
            }
            PermissionKey.SMS -> if (d.sms) DeviceRequestKind.GRANTED else DeviceRequestKind.RUNTIME_DIALOG
            PermissionKey.CAMERA -> if (d.camera) DeviceRequestKind.GRANTED else DeviceRequestKind.RUNTIME_DIALOG
            PermissionKey.STORAGE -> if (d.storage) DeviceRequestKind.GRANTED else DeviceRequestKind.RUNTIME_DIALOG
            else -> DeviceRequestKind.GRANTED
        }
    }

    private fun has(permission: String): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            appContext.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun enabled(): Boolean {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return manager == null || manager.areNotificationsEnabled()
    }

    private fun notifications(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && !has(POST_NOTIFICATIONS)) return false
        return enabled()
    }

    companion object {
        private const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

        /** مجوزهای manifest که پنجرهٔ [key] می‌خواهد (همان آرایه‌های `requestPermissions` در `MainActivity`، کدهای ۱۰۰۳ تا ۱۰۰۶). */
        fun manifestPermissions(key: PermissionKey): List<String> = when (key) {
            PermissionKey.NOTIFICATIONS -> listOf(POST_NOTIFICATIONS)
            PermissionKey.SMS -> listOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
            PermissionKey.CAMERA -> listOf(Manifest.permission.CAMERA)
            PermissionKey.STORAGE -> listOf(Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE)
            else -> emptyList()
        }
    }
}
