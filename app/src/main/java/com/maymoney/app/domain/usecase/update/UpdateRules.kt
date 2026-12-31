package com.maymoney.app.domain.usecase.update

import com.maymoney.app.domain.model.UpdateRelease

/**
 * N30 — قاعده‌های خالص به‌روزرسان درون برنامه (تأیید مالک ۲۰۲۶-۱۲-۳۱):
 * - منبع: `GET https://api.github.com/repos/Shahabsh13/My-Money-Accounting/releases/latest` ([API_URL])؛ پیش‌نویس/پیش‌انتشار نادیده.
 * - **قرارداد فایل APK** ([ASSET_PATTERN]): `MyMoney-<versionName>-<versionCode>.apk` (مثلاً `MyMoney-2.0.0-15.apk`) کنار برچسب `v2.0.0`؛
 *   بی فایل هم‌قرارداد ⇒ نخستین `.apk` و کد نسخه null (مقایسه با نام نسخه). بی هیچ `.apk` ⇒ null. خواندن JSON در
 *   `data/mapper/UpdateReleaseJsonMapper` (لایهٔ domain بی serialization).
 * - تازه‌تر ([isNewer]): کد نسخه بزرگ‌تر؛ بی کد ⇒ نام نسخه (بخش‌های عددی، پسوندهایی مثل `-native-debug` نادیده) بزرگ‌تر.
 * - بررسی هنگام باز شدن حداکثر هر [OPEN_INTERVAL_MS] ([due])؛ کار روزانهٔ WorkManager همیشه.
 */
object UpdateRules {
    const val API_URL = "https://api.github.com/repos/Shahabsh13/My-Money-Accounting/releases/latest"
    const val OPEN_INTERVAL_MS = 6 * 60 * 60 * 1000L
    const val TARGET_PREFIX = "update:"
    val ASSET_PATTERN = Regex("^MyMoney-(\\d+(?:\\.\\d+)*)-(\\d+)\\.apk$", RegexOption.IGNORE_CASE)

    const val BODY = "برای دیدن تغییرات و نصب لمس کنید."
    const val ERROR_NETWORK = "اتصال برقرار نشد؛ اینترنت یا VPN را بررسی کنید و دوباره بزنید."
    const val ERROR_SIZE = "فایل کامل دریافت نشد؛ دوباره «دانلود و نصب» را بزنید."
    const val ERROR_SPACE = "فضای کافی برای دانلود نیست."
    const val NEEDS_PERMISSION = "اجازهٔ «نصب برنامه‌های ناشناس» را برای «My Money» روشن کنید، برگردید و «نصب» را بزنید."
    const val UPDATED_TITLE = "به‌روزرسانی شد — باز کنید"

    fun title(versionName: String): String = "نسخهٔ ${fa(versionName)} آماده است"

    fun updatedBody(versionName: String): String = "My Money به نسخهٔ ${fa(versionName)} به‌روز شد."

    fun target(release: UpdateRelease): String = TARGET_PREFIX + release.key

    fun fa(v: String): String = buildString { v.forEach { c -> append(if (c in '0'..'9') '۰' + (c - '0') else c) } }

    /** `v2.0.0` ⇒ `2.0.0` (پیشوند v/V). */
    fun versionFromTag(tag: String): String = tag.trim().removePrefix("v").removePrefix("V")

    /** متن انتشار برای کارت: خط‌های خالی پیاپی یکی، نشانه‌های عنوان/پررنگ Markdown برداشته. */
    fun cleanNotes(body: String): String = body.replace("\r\n", "\n").lines()
        .map { it.trimEnd().replace(Regex("^#{1,6}\\s*"), "").replace("**", "").replace(Regex("^\\s*[-*]\\s+"), "• ") }
        .joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()

    /** مقایسهٔ نام نسخه با بخش‌های عددی (`2.0.0` > `1.2.2`؛ پسوند پس از `-` نادیده). */
    fun compareNames(a: String, b: String): Int {
        fun parts(v: String) = v.substringBefore('-').split('.').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val x = parts(versionFromTag(a))
        val y = parts(versionFromTag(b))
        for (i in 0 until maxOf(x.size, y.size)) {
            val c = (x.getOrElse(i) { 0 }).compareTo(y.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        return 0
    }

    fun isNewer(release: UpdateRelease, currentCode: Long, currentName: String): Boolean {
        val code = release.versionCode
        return if (code != null) code > currentCode else compareNames(release.versionName, currentName) > 0
    }

    /** بررسی هنگام باز شدن: آخرین بررسی نبود، آینده بود (ساعت عوض شد) یا بیش از [OPEN_INTERVAL_MS] گذشته. */
    fun due(now: Long, lastCheck: Long?): Boolean = lastCheck == null || lastCheck > now || now - lastCheck >= OPEN_INTERVAL_MS

    /** پیشرفت «۴٫۲ از ۱۲٫۵ مگابایت». */
    fun progressText(done: Long, total: Long): String {
        fun mb(b: Long) = fa(String.format(java.util.Locale.ROOT, "%.1f", b / 1_048_576.0)).replace('.', '٫')
        return if (total > 0) "${mb(done)} از ${mb(total)} مگابایت" else "${mb(done)} مگابایت"
    }

    /** فایل دانلودشده سالم است اگر اندازه‌اش با اندازهٔ اعلام‌شده برابر باشد (اندازهٔ نامعلوم ⇒ ناتهی). */
    fun sizeOk(actual: Long, expected: Long): Boolean = if (expected > 0) actual == expected else actual > 0
}
