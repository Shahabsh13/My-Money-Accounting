package com.maymoney.app.domain.model

/**
 * نتیجهٔ یک کنش «مدیریت دسترسی‌ها» (فاز C، C-8c): [toast] پیام کوتاه نهایی (WebView گاهی دو پیام پشت هم می‌دهد و فقط دومی دیده
 * می‌شود) و [request] درخواستی که باید به اندروید فرستاده شود (null یعنی هیچ).
 */
data class PermissionsOutcome(
    val toast: String?,
    val request: PermissionDeviceRequest? = null,
)
