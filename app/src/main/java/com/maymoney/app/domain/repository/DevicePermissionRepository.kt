package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.DevicePermissionState
import com.maymoney.app.domain.model.DeviceRequestKind
import com.maymoney.app.domain.model.PermissionKey

/**
 * وضعیت مجوزهای اندروید (فقط `checkSelfPermission` و روشن بودن اعلان‌ها). خودِ درخواست را این مخزن نمی‌فرستد: از فاز C (C-8c)
 * صفحه‌ها درخواست را به میزبان پیش‌نمایش می‌دهند ([requestKind] فقط می‌گوید کدام راه لازم است).
 */
interface DevicePermissionRepository {
    /** وضعیت فعلی، هم‌معنای `HnBridge.has*Permission`. */
    fun current(): DevicePermissionState

    /**
     * راه گرفتن [key] (فقط حافظه، اعلان، پیامک، دوربین)، هم‌معنای `HnBridge.request*Permission`. پیش‌فرض: داده‌شده ⇒
     * [DeviceRequestKind.GRANTED]، وگرنه پنجرهٔ سیستم.
     */
    fun requestKind(key: PermissionKey): DeviceRequestKind {
        val d = current()
        val granted = when (key) {
            PermissionKey.STORAGE -> d.storage
            PermissionKey.NOTIFICATIONS -> d.notifications
            PermissionKey.SMS -> d.sms
            PermissionKey.CAMERA -> d.camera
            else -> true
        }
        return if (granted) DeviceRequestKind.GRANTED else DeviceRequestKind.RUNTIME_DIALOG
    }
}
