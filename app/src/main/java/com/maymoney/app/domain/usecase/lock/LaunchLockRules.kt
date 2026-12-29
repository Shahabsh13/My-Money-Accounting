package com.maymoney.app.domain.usecase.lock

import com.maymoney.app.domain.model.LaunchLockPress
import com.maymoney.app.domain.model.LaunchLockSource
import com.maymoney.app.domain.model.LaunchLockStart

/**
 * قواعد خالص قفل شروع (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸)، برگردان دقیق `hnLockOpen`/`hnHandlePinDigit`/
 * `__hesabnoOnBiometricAuthResult` در 067 WebView:
 * - باز شدن برنامه: `lock === "true"` و PIN دقیقاً ۴ رقم لاتین (`/^\d{4}$/`) ⇒ قفل؛ `lock === "true"` با PIN نامعتبر ⇒
 *   `lock = "false"`، `biometric = "false"` و بی قفل ([repairWrites]).
 * - رقم: تا ۴ رقم؛ رقم چهارم برابر PIN ذخیره‌شده (مقایسهٔ رشته‌ای) ⇒ باز؛ وگرنه خطا و پاک شدن ورودی. «⌫»: حذف آخرین و پاک شدن خطا.
 * - دکمهٔ اثر انگشت فقط با `biometric === "true"`؛ نتیجهٔ ناموفق یا لغو ⇒ خطا (ورودی دست نمی‌خورد).
 * قفل فقط هنگام باز شدن برنامه است (WebView `__hesabnoLockApp` را جای دیگری صدا نمی‌زند).
 */
object LaunchLockRules {
    const val KEY_LOCK = "hesabno:lock"
    const val KEY_PIN = "hesabno:pin"
    const val KEY_BIOMETRIC = "hesabno:biometric"
    const val BACK = "back"
    const val PIN_LENGTH = 4

    const val TITLE = "قفل امنیتی برنامه"
    const val SUBTITLE = "رمز عبور ۴ رقمی خود را وارد کنید"
    const val ERROR = "تأیید نشد؛ دوباره تلاش کنید یا رمز ۴ رقمی را وارد کنید"
    const val BIOMETRIC_BUTTON = "بازگشایی با اثر انگشت"

    /** پنجرهٔ سیستم `HnBridge.authenticateBiometric` در `MainActivity`. */
    const val PROMPT_TITLE = "بازگشایی قفل My Money"
    const val PROMPT_SUBTITLE = "اثر انگشت خود را برای ورود لمس کنید"
    const val PROMPT_NEGATIVE = "استفاده از رمز ۴ رقمی"

    /** کلیدهای صفحه‌کلید به ترتیب شبکهٔ ۳ستونهٔ LTR (شناسه، برچسب)؛ خانهٔ دهم خالی است. */
    val KEYS: List<Pair<String, String>> = listOf(
        "1" to "۱", "2" to "۲", "3" to "۳", "4" to "۴", "5" to "۵", "6" to "۶", "7" to "۷", "8" to "۸", "9" to "۹",
        "" to "", "0" to "۰", BACK to "⌫",
    )

    private val PIN = Regex("^[0-9]{4}$")

    fun validPin(pin: String?): Boolean = pin != null && PIN.matches(pin)

    fun start(source: LaunchLockSource): LaunchLockStart {
        val enabled = source.lockRaw == "true"
        val locked = enabled && validPin(source.pinRaw ?: "")
        return LaunchLockStart(locked = locked, biometric = locked && source.biometricRaw == "true")
    }

    /** `lock === "true"` با PIN نامعتبر: همان دو نوشتن 067؛ وگرنه هیچ. */
    fun repairWrites(source: LaunchLockSource): List<Pair<String, String>> =
        if (source.lockRaw == "true" && !validPin(source.pinRaw ?: "")) listOf(KEY_LOCK to "false", KEY_BIOMETRIC to "false") else emptyList()

    /** `hnHandlePinDigit(key)` با ورودی فعلی [entered] و PIN ذخیره‌شده [savedPin] (`String(... || "")`). */
    fun press(entered: String, key: String, savedPin: String?): LaunchLockPress {
        if (key == BACK) return LaunchLockPress(entered.dropLast(1), error = false, unlocked = false)
        val next = (entered + key).take(PIN_LENGTH)
        if (next.length == PIN_LENGTH) {
            return if (next == (savedPin ?: "")) LaunchLockPress("", error = false, unlocked = true) else LaunchLockPress("", error = true, unlocked = false)
        }
        return LaunchLockPress(next, error = false, unlocked = false)
    }
}
