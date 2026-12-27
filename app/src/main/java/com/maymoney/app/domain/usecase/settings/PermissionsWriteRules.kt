package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.model.PermissionKey

/**
 * قواعد خالص نوشتنی «مدیریت دسترسی‌ها» (فاز C، C-8c): `m` (کلید هر دسترسی)، `b` («بازنشانی پیش‌فرض»)، `p` («اعطای همه»)،
 * `__hesabnoOnNativePermissionResult` و `__hesabnoRequestDevicePermission` در `067-inline.js`، با اصلاح‌های فقط-Native:
 * - **B124** (قاعدهٔ مالک): بیومتریک فقط با قفل روشن و PIN معتبر ذخیره‌شده (`hesabno:lock` = "true" و `^[0-9]{4}$`)؛ WebView کلید و
 *   «اعطای همه» را بی هیچ شرطی می‌پذیرد ([webViewBiometricAllowed]).
 * - **B125**: نوشتن بی ادغام پیش‌فرض‌های `vu` و بی بازسازی `hesabno:sms`/`hesabno:biometric` از کلیدهای دیگر (در مخزن).
 * - **B126**: «اعطای همه» همهٔ مجوزهای اندرویدی را در یک پنجره می‌خواهد (در use case).
 * - **B127**: کلیپ‌بورد اندروید مجوز زمان اجرا ندارد ⇒ بی‌درنگ فعال (شاخهٔ `if(br)` خود WebView)؛ WebView اول
 *   `navigator.clipboard.readText` را می‌آزماید که در APK رد می‌شود.
 */
object PermissionsWriteRules {
    /** `vu`: پیش‌فرض‌ها به همان ترتیب. */
    val DEFAULTS: List<Pair<String, Boolean>> = listOf(
        "storage" to true, "sms" to false, "notifications" to false, "camera" to false, "biometrics" to false, "clipboard" to false,
        "network" to true,
    )

    /** ترتیب `p` («اعطای همه»). */
    val GRANT_ALL_ORDER: List<PermissionKey> = listOf(
        PermissionKey.STORAGE, PermissionKey.NOTIFICATIONS, PermissionKey.SMS, PermissionKey.CAMERA, PermissionKey.CLIPBOARD,
        PermissionKey.BIOMETRICS, PermissionKey.NETWORK,
    )

    /** دسترسی‌هایی که مجوز واقعی اندروید پشتشان است (`HnBridge.hasXPermission`/`requestXPermission`). */
    val DEVICE_BACKED: Set<PermissionKey> = setOf(PermissionKey.STORAGE, PermissionKey.NOTIFICATIONS, PermissionKey.SMS, PermissionKey.CAMERA)

    const val TOAST_RESET = "مجوزهای دسترسی به حالت پیش‌فرض بازنشانی شدند."
    const val TOAST_GRANT_ALL = "درخواست مجوزهای مورد نیاز به گوشی ارسال شد."

    /** B124: متن Native (WebView چنین پیامی ندارد). */
    const val TOAST_BIOMETRIC_BLOCKED = "برای فعال‌سازی اثر انگشت، ابتدا قفل امنیتی را با رمز ۴ رقمی در «تنظیمات پایه» ذخیره کنید."

    fun toastOff(key: PermissionKey) = "دسترسی «${PermissionsPageRules.title(key)}» غیرفعال شد."

    fun toastGranted(key: PermissionKey) = "دسترسی «${PermissionsPageRules.title(key)}» فعال شد ✓"

    fun toastPending(key: PermissionKey) = "درخواست مجوز «${PermissionsPageRules.title(key)}» به گوشی ارسال شد؛ لطفاً آن را تأیید کنید."

    /** پیام رویداد `hn-permissions-updated` (`onPerm` در `oq`). */
    fun toastDeviceResult(key: PermissionKey, granted: Boolean) =
        if (granted) "دسترسی «${PermissionsPageRules.title(key)}» در گوشی تأیید و فعال شد ✓"
        else "مجوز دسترسی «${PermissionsPageRules.title(key)}» در گوشی تأیید نشد."

    /** `db({[g]: false})` کلید روشن. */
    fun offPatch(key: PermissionKey): List<Pair<String, Boolean>> = listOf(key.key to false)

    /** `__hesabnoOnNativePermissionResult(key, granted)`: `{[key]: ok}` + `smsGranted`/`cameraGranted`/`clipboardGranted`. */
    fun resultPatch(key: PermissionKey, granted: Boolean): List<Pair<String, Boolean>> = buildList {
        add(key.key to granted)
        when (key) {
            PermissionKey.SMS -> add("smsGranted" to granted)
            PermissionKey.CAMERA -> add("cameraGranted" to granted)
            PermissionKey.CLIPBOARD -> add("clipboardGranted" to granted)
            else -> Unit
        }
    }

    /** B124: بیومتریک فقط با قفل روشن و PIN معتبر ذخیره‌شده (همان شرط «ذخیره تنظیمات» قفل: `V && B` با PIN آماده). */
    fun biometricAllowed(lockRaw: String?, pinRaw: String?): Boolean =
        lockRaw == "true" && SecuritySettingsRules.isValidPin(pinRaw.orEmpty())

    // ---- رفتار دقیق WebView (مستندسازی) ----

    /** B124: WebView روشن کردن بیومتریک را از این صفحه همیشه می‌پذیرد (شاخهٔ پایانی `__hesabnoRequestDevicePermission`). */
    @Suppress("UNUSED_PARAMETER")
    fun webViewBiometricAllowed(lockRaw: String?, pinRaw: String?): Boolean = true

    /** B125: کلیدهای شیء نوشته‌شدهٔ WebView = `{...vu, ...saved, ...patch}` (نخستین نوشتن همهٔ پیش‌فرض‌ها را می‌افزاید). */
    fun webViewMergedKeys(saved: List<String>, patch: List<String>): List<String> =
        (DEFAULTS.map { it.first } + saved + patch).distinct()
}
