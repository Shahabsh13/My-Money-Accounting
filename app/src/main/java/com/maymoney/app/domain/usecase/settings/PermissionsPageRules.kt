package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.PermissionBarTone
import com.maymoney.app.domain.model.PermissionCard
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.model.PermissionsPageSource
import com.maymoney.app.domain.model.PermissionsPageView

/**
 * قواعد خالص صفحهٔ «مدیریت دسترسی‌ها» (بند ۵، `oq` + `ub` + `B4` در `067-inline.js`؛ حالت اندروید یعنی با `HnBridge`).
 * مرجع: `settings/settings-reference.json` (سناریوهای `bridge*`).
 *
 * `B4` (saved = خاصیت‌های `hesabno:permissions`):
 * - حافظه: `hasStoragePermission() && saved.storage !== false`
 * - پیامک: `hasSmsPermission() && saved.sms !== false && hesabno:sms !== "false"`
 * - اعلان: `hasNotificationPermission() && saved.notifications !== false`
 * - دوربین: `hasCameraPermission() && saved.camera !== false`
 * - بیومتریک: اگر `hesabno:biometric` هست `=== "true"`، وگرنه `saved.biometrics === true`
 * - کلیپ‌بورد: `saved.clipboardGranted === true && saved.clipboard !== false`
 * - شبکه: `navigator.onLine !== false && saved.network !== false`
 *
 * درصد = `Math.round(x / 7 * 100)`؛ نوار ۱۰۰ ⇒ زمردی، ≥۶۰ ⇒ فیروزه‌ای، وگرنه کهربایی. هیچ چیز نوشته یا درخواست نمی‌شود.
 */
object PermissionsPageRules {
    const val PAGE_TITLE = "مدیریت دسترسی‌ها"
    const val SUMMARY_LABEL = "وضعیت کلی مجوزها"
    const val PRIVACY_LABEL = "امنیت و حریم خصوصی: "
    const val PRIVACY_TEXT = "تمامی داده‌های شما آفلاین و کاملاً محلی در حافظه امن گوشی نگهداری شده و دسترسی به اطلاعات شخصی شما ناممکن است."
    const val GRANTED = "✓ مجاز"
    const val DENIED = "غیرفعال"
    const val DETAILS = "توضیحات و دلیل نیاز به این دسترسی"
    const val WHY_LABEL = "علت استفاده: "
    const val PRIVACY_NOTE_LABEL = "حریم خصوصی: "
    const val RESET = "بازنشانی پیش‌فرض"
    const val GRANT_ALL = "اعطای همه"
    const val CONFIRM = "تأیید و ذخیره"

    private class Spec(
        val key: PermissionKey,
        val title: String,
        val subtitle: String,
        val badge: String,
        val why: String,
        val privacy: String,
        val critical: Boolean,
    )

    private val specs = listOf(
        Spec(PermissionKey.STORAGE, "حافظه و ذخیره‌سازی فایل‌ها", "ذخیره پایگاه‌داده محلی، فایل‌های پشتیبان و خروجی اکسل/CSV", "ضروری سیستم", "برای ذخیره امن تراکنش‌ها، اسناد مالی، سرفصل‌ها و ایجاد فایل‌های خروجی اکسل و نسخه پشتیبان بر روی حافظه دستگاه.", "کلیه داده‌ها فقط در فضای اختصاصی برنامه ذخیره شده و هیچ دسترسی به سایر فایل‌های شخصی شما وجود ندارد.", true),
        Spec(PermissionKey.SMS, "پیامک‌ها (پیامبانک بانکی)", "خواندن و استخراج خودکار مبالغ واریز و برداشت از پیامک‌های بانکی عضو شتاب", "هوشمند", "جهت تشخیص فوری تراکنش‌های بانکی، پر کردن خودکار فرم‌های هزینه/درآمد و ویجت پیامبانک در صفحه اول.", "تنها پیامک‌های ارسالی از سرشماره‌های رسمی بانک‌های عضو شتاب پردازش شده و هیچ پیامک شخصی خوانده نمی‌شود.", false),
        Spec(PermissionKey.NOTIFICATIONS, "اعلان‌ها و نوتیفیکیشن", "دریافت هشدارهای سررسید چک صیادی، اقساط وام و یادآور روزانه ثبت هزینه", "یادآوری", "برای یادآوری موعد وصول یا پرداخت چک‌ها، موعد پرداخت اقساط و ثبت روزانه حساب‌ها حتی زمانی که برنامه بسته است.", "اعلان‌ها کاملاً به صورت محلی در داخل دستگاه شما زمان‌بندی می‌شوند و از هیچ سرور واسطی ارسال نمی‌گردند.", false),
        Spec(PermissionKey.CAMERA, "دوربین و اسکن رسیدها", "عکسبرداری مستقیم از فاکتورها، برگه چک صیادی و رسیدهای بانکی", "پیوست اسناد", "برای عکس گرفتن سریع از برگه چک یا رسیدهای فیزیکی خرید و پیوست کردن مستقیم آن به سند مالی.", "تصاویر ثبت‌شده فقط در پوشه اختصاصی My Money روی دستگاه شما قرار گرفته و به جایی آپلود نمی‌شوند.", false),
        Spec(PermissionKey.BIOMETRICS, "سنسور اثر انگشت و بیومتریک", "ورود فوق‌سریع و ایمن با اثر انگشت یا تشخیص چهره دستگاه", "امنیت پیشرفته", "جهت احراز هویت سریع و حفاظت از حریم خصوصی مالی شما بدون نیاز به تایپ مداوم رمز ۴ رقمی.", "اطلاعات بیومتریک مستقیماً توسط سیستم‌عامل امن دستگاه پردازش شده و My Money هرگز به اثر انگشت دسترسی ندارد.", false),
        Spec(PermissionKey.CLIPBOARD, "کلیپ‌بورد و حافظه موقت متن", "امکان چسباندن سریع متن پیامک بانک یا شماره کارت و شبا", "سرعت عمل", "برای اینکه با زدن دکمه «چسباندن متن» در ویجت پیامبانک یا فرم تراکنش، متن کپی‌شده فوراً آنالیز شود.", "برنامه تنها زمانی به کلیپ‌بورد دسترسی پیدا می‌کند که خودتان صریحاً دکمه چسباندن را فشار دهید.", false),
        Spec(PermissionKey.NETWORK, "شبکه و ارتباط اینترنتی", "پشتیبان‌گیری ابری و دریافت به‌روزرسانی‌های نرم‌افزار", "ابری و آنلاین", "جهت اتصال به سرویس‌های ذخیره‌سازی ابری، بک‌آپ دوره‌ای و دریافت نرخ‌های مرجع یا نسخه‌های جدید.", "برنامه به صورت کامل آفلاین عمل می‌کند و استفاده از اینترنت کاملاً اختیاری و تحت کنترل شماست.", false),
    )

    /** عنوان کارت [key] (`ub[].title`؛ همان نامی که پیام‌های کوتاه C-8c در «…» می‌آورند). */
    fun title(key: PermissionKey): String = specs.first { it.key == key }.title

    /** نتیجهٔ `B4` برای هر هفت دسترسی. */
    fun granted(source: PermissionsPageSource): Map<PermissionKey, Boolean> {
        val saved = source.stored.flags
        fun notFalse(key: String) = saved[key] != false
        fun isTrue(key: String) = saved[key] == true
        val device = source.device
        val biometricRaw = source.stored.biometricRaw
        return mapOf(
            PermissionKey.STORAGE to (device.storage && notFalse("storage")),
            PermissionKey.SMS to (device.sms && notFalse("sms") && source.stored.smsRaw != "false"),
            PermissionKey.NOTIFICATIONS to (device.notifications && notFalse("notifications")),
            PermissionKey.CAMERA to (device.camera && notFalse("camera")),
            PermissionKey.BIOMETRICS to (if (biometricRaw != null) biometricRaw == "true" else isTrue("biometrics")),
            PermissionKey.CLIPBOARD to (isTrue("clipboardGranted") && notFalse("clipboard")),
            PermissionKey.NETWORK to (source.online && notFalse("network")),
        )
    }

    /** `Math.round(x / u * 100)`. */
    fun percent(granted: Int, total: Int): Int = kotlin.math.floor(granted.toDouble() / total * 100 + 0.5).toInt()

    fun tone(percent: Int): PermissionBarTone = when {
        percent == 100 -> PermissionBarTone.EMERALD
        percent >= 60 -> PermissionBarTone.CYAN
        else -> PermissionBarTone.AMBER
    }

    fun view(source: PermissionsPageSource): PermissionsPageView {
        val state = granted(source)
        val cards = specs.map {
            PermissionCard(
                key = it.key,
                title = it.title,
                subtitle = it.subtitle,
                granted = state.getValue(it.key),
                criticalBadge = if (it.critical) it.badge else null,
                whyNeeded = it.why,
                privacyNote = it.privacy,
            )
        }
        val count = cards.count { it.granted }
        val total = cards.size
        val pct = percent(count, total)
        return PermissionsPageView(
            title = PAGE_TITLE,
            summaryLabel = SUMMARY_LABEL,
            grantedCount = count,
            total = total,
            countText = "(" + fa(count) + " از " + fa(total) + " فعال)",
            percent = pct,
            percentText = "٪" + fa(pct),
            barTone = tone(pct),
            privacyLabel = PRIVACY_LABEL,
            privacyText = PRIVACY_TEXT,
            cards = cards,
        )
    }

    private fun fa(n: Int): String = JalaliCalendar.toPersianDigits(n.toString())
}
