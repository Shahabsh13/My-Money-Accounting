package com.maymoney.app.domain.model

/**
 * N30 (به‌روزرسان درون برنامه، تأیید مالک ۲۰۲۶-۱۲-۳۱): آخرین نسخهٔ منتشرشده در GitHub Releases (`releases/latest`).
 * [versionName] از برچسب (`v2.0.0` ⇒ `2.0.0`)، [versionCode] از نام فایل APK (قرارداد `MyMoney-<versionName>-<versionCode>.apk`؛ نبود ⇒ null و
 * مقایسه با [versionName])، [notes] متن فارسی انتشار (body)، [apkUrl]/[apkName]/[apkSize] فایل APK.
 */
data class UpdateRelease(
    val tag: String,
    val versionName: String,
    val versionCode: Int?,
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    val apkSize: Long,
) {
    /** شناسهٔ پایدار این نسخه برای «بعداً»/اعلان (کد نسخه، وگرنه نام). */
    val key: String get() = versionCode?.toString() ?: versionName
}
