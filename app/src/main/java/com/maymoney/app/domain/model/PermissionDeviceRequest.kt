package com.maymoney.app.domain.model

/**
 * درخواستی که صفحه باید به اندروید بفرستد (فاز C، C-8c): [keys] در **یک** پنجرهٔ مجوز سیستم (B126) و [openSettings] یعنی پس از آن
 * صفحهٔ اعلان‌های برنامه در تنظیمات باز شود. نتیجه با `deviceResult` به همان use case برمی‌گردد.
 */
data class PermissionDeviceRequest(
    val keys: List<PermissionKey>,
    val openSettings: Boolean = false,
)
