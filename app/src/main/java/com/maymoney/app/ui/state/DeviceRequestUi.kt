package com.maymoney.app.ui.state

import com.maymoney.app.domain.model.PermissionDeviceRequest

/**
 * درخواست مجوز اندرویدی که صفحه منتظر فرستادنش است (فاز C، C-8c). میزبان پیش‌نمایش با [id] یک بار پنجرهٔ سیستم را باز می‌کند و
 * پس از پاسخ (یا باز کردن تنظیمات) به ViewModel خبر می‌دهد.
 */
data class DeviceRequestUi(val id: Long, val request: PermissionDeviceRequest)
