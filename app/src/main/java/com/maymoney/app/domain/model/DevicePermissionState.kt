package com.maymoney.app.domain.model

/**
 * وضعیت واقعی مجوزهای اندروید همان برنامه، هم‌معنای `HnBridge.has*Permission` در `MainActivity` (فقط خواندن؛ هیچ درخواستی):
 * [notifications] = `POST_NOTIFICATIONS` (اندروید ۱۳+) و روشن بودن اعلان‌های برنامه؛ [sms] = `READ_SMS` و `RECEIVE_SMS`؛
 * [camera] = `CAMERA`؛ [storage] = اندروید ۱۰+ همیشه true، قبل از آن `WRITE_EXTERNAL_STORAGE`.
 */
data class DevicePermissionState(
    val notifications: Boolean,
    val sms: Boolean,
    val camera: Boolean,
    val storage: Boolean,
)
