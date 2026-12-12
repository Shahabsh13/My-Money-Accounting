package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.DevicePermissionState

/**
 * وضعیت مجوزهای اندروید (فقط `checkSelfPermission` و روشن بودن اعلان‌ها). هرگز مجوزی درخواست نمی‌کند: در فاز فقط-خواندنی
 * Native درخواست مجوز ممنوع است (ممیزی بند ۵).
 */
interface DevicePermissionRepository {
    /** وضعیت فعلی، هم‌معنای `HnBridge.has*Permission`. */
    fun current(): DevicePermissionState
}
