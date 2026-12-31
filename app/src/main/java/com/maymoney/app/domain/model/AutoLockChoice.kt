package com.maymoney.app.domain.model

/**
 * یک گزینهٔ «قفل خودکار» (B212، تأیید مالک ۲۰۲۶-۱۲-۳۱): [id] مقدار ذخیره‌شده در `device_preferences`، [label] متن گزینه و
 * [afterMillis] کمترین زمان پس‌زمینه برای قفل دوباره هنگام برگشت (null = فقط هنگام باز شدن تازهٔ برنامه، رفتار پیشین؛ 0 = هر برگشت از پس‌زمینه، بی‌درنگ).
 */
data class AutoLockChoice(val id: String, val label: String, val afterMillis: Long?)
