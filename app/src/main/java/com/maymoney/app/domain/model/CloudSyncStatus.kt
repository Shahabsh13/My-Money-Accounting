package com.maymoney.app.domain.model

/**
 * N20: وضعیت پیوند گوگل این دستگاه (فقط `device_preferences`؛ هرگز در پشتیبان JSON): [email] حساب پیوندشده (null = نه)،
 * [lastSyncMillis] آخرین بارگذاری موفق، [encrypted] رمزگذاری پشتیبان ابری روشن (با رمز ذخیره‌شده)، [pending] تغییری که هنوز بالا نرفته،
 * [lastOutcome] نتیجهٔ آخرین تلاش ناموفق (null = آخرین تلاش موفق بود یا تلاشی نشده).
 */
data class CloudSyncStatus(
    val email: String?,
    val lastSyncMillis: Long?,
    val encrypted: Boolean,
    val pending: Boolean,
    val lastOutcome: CloudSyncOutcome?,
) {
    val linked: Boolean get() = !email.isNullOrBlank()
}
