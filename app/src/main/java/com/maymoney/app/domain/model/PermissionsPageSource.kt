package com.maymoney.app.domain.model

/**
 * ورودی قاعدهٔ `B4` صفحهٔ «مدیریت دسترسی‌ها».
 *
 * @property online معادل `navigator.onLine`. برنامه مجوز `INTERNET`/`ACCESS_NETWORK_STATE` ندارد و WebView اندروید بی‌آن
 *   همیشه آنلاین گزارش می‌دهد؛ Native هم آن را true می‌گیرد (ممیزی بند ۵).
 */
data class PermissionsPageSource(
    val stored: StoredPermissions,
    val device: DevicePermissionState,
    val online: Boolean = true,
)
