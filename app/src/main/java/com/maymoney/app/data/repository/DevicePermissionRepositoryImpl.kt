package com.maymoney.app.data.repository

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.maymoney.app.domain.model.DevicePermissionState
import com.maymoney.app.domain.repository.DevicePermissionRepository

/**
 * وضعیت مجوزهای اندروید با همان قاعدهٔ `HnBridge.has*Permission` در `MainActivity` (همان APK و همان مجوزها). فقط
 * `checkSelfPermission` و `areNotificationsEnabled` خوانده می‌شوند؛ **هیچ** `requestPermissions` یا intent تنظیماتی در این
 * کلاس نیست (فاز فقط-خواندنی؛ ممیزی بند ۵).
 */
class DevicePermissionRepositoryImpl(context: Context) : DevicePermissionRepository {
    private val appContext: Context = context.applicationContext

    override fun current(): DevicePermissionState = DevicePermissionState(
        notifications = notifications(),
        sms = has(Manifest.permission.READ_SMS) && has(Manifest.permission.RECEIVE_SMS),
        camera = has(Manifest.permission.CAMERA),
        storage = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q || has(Manifest.permission.WRITE_EXTERNAL_STORAGE),
    )

    private fun has(permission: String): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            appContext.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun notifications(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && !has(POST_NOTIFICATIONS)) return false
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return manager == null || manager.areNotificationsEnabled()
    }

    private companion object {
        const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
    }
}
