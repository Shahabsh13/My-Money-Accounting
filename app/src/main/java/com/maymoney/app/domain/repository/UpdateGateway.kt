package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.UpdateDownload
import com.maymoney.app.domain.model.UpdateRelease

/**
 * N30: به‌روزرسان نسخهٔ نصبی (پیاده‌سازی فقط در `src/nativeApp`؛ debug/آزمون‌ها null). همهٔ خطاهای شبکه نرم‌اند (null/[UpdateDownload.Failed]).
 */
interface UpdateGateway {
    /** نسخهٔ تازه‌تر از برنامهٔ نصب‌شده یا null؛ [force] = بی‌اعتنا به فاصلهٔ کمینهٔ بررسی (کار روزانه). */
    suspend fun newer(force: Boolean): UpdateRelease?

    /** دانلود درون برنامه با پیشرفت (بایت دریافتی، کل)؛ لغو coroutine فایل نیمه را برای ادامه نگه می‌دارد. */
    suspend fun download(release: UpdateRelease, onProgress: (Long, Long) -> Unit): UpdateDownload

    /** آیا «نصب برنامه‌های ناشناس» برای این برنامه مجاز است. */
    fun canInstall(): Boolean

    /** صفحهٔ سیستمی «نصب برنامه‌های ناشناس» همین برنامه. */
    fun requestInstallPermission()

    /** نصب با PackageInstaller؛ null = شروع شد، وگرنه پیام خطا. */
    suspend fun install(path: String): String?

    /** «بعداً» برای این نسخه (کارت خودکار دوباره باز نمی‌شود؛ پیام در زنگوله می‌ماند). */
    fun postpone(release: UpdateRelease)

    fun postponed(release: UpdateRelease): Boolean
}
