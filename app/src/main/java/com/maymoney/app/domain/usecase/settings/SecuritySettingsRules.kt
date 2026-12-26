package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.model.PinConfirmMessage
import com.maymoney.app.domain.model.PinConfirmTone
import com.maymoney.app.domain.model.SecurityDraft
import com.maymoney.app.domain.model.SecuritySaveResult
import com.maymoney.app.domain.model.SecuritySettingsSource

/**
 * قواعد خالص پنجرهٔ «قفل امنیتی برنامه» (فاز C، برش C-8؛ `b === "security"` در `Rq` اسکریپت 067). مرجع تفاضلی:
 * `settings/js-settings-write-fixtures.json` (کد واقعی 067 با رندرکنندهٔ کوچک، `tools/js/native-settings-write-fixtures.cjs`).
 *
 * - باز شدن: قفل = `hesabno:lock === "true"`، اثر انگشت = `hesabno:biometric === "true"`، PIN = `hesabno:pin || ""`، تکرار خالی.
 * - کادر PIN/تکرار: ارقام فارسی ← لاتین، هر نویسهٔ غیررقمی حذف، حداکثر چهار رقم؛ تایپ PIN تکرار را خالی می‌کند.
 * - «آماده» (`hnSecurityPinReady`): PIN چهاررقمی و برابر PIN ذخیره‌شده یا تکرار. اثر انگشت فقط وقتی آماده روشن می‌شود
 *   (**قاعدهٔ مالک: بیومتریک بدون PIN معتبر مسدود**)؛ روشن کردن قفل بی آمادگی اثر انگشت را خاموش می‌کند.
 * - «ذخیره»: PIN کوتاه ⇒ خطا روی PIN؛ PIN ≠ تکرار ⇒ خطا روی تکرار؛ وگرنه PIN (فقط با قفل روشن)، قفل، `lock && biometric` و
 *   `permissions.biometrics` نوشته و پنجره بسته می‌شود.
 *
 * اصلاح‌های فقط Native (ممیزی «فاز C — C-8»): **B114** بستن با «×» چیزی در صفحه نگه نمی‌دارد (در [open] همیشه از ذخیره خوانده
 * می‌شود؛ نشان ردیف هم فقط از ذخیره)، **B115** PIN ذخیره‌شدهٔ معتبرِ دست‌نخورده تکرار نمی‌خواهد، **B116** ارقام عربی-هندی هم
 * پذیرفته می‌شوند، **B117** PIN ذخیره‌شدهٔ نامعتبر (مثل «12a4») «آماده» نیست.
 */
object SecuritySettingsRules {
    const val TITLE = "قفل امنیتی برنامه"
    const val LOCK_TITLE = "فعال‌سازی قفل ورود"
    const val LOCK_SUBTITLE = "درخواست رمز هنگام ورود به نرم‌افزار"
    const val PIN_LABEL = "رمز عبور ۴ رقمی (PIN)"
    const val CONFIRM_LABEL = "تکرار رمز ۴ رقمی برای تأیید"
    const val CONFIRM_HINT = "برای فعال‌سازی، رمز را یک‌بار دیگر وارد کنید"
    const val BIOMETRIC_TITLE = "حسگر اثر انگشت (بیومتریک)"
    const val BIOMETRIC_READY = "بازگشایی سریع با اسکنر اثر انگشت دستگاه"
    const val BIOMETRIC_BLOCKED = "ابتدا رمز ۴ رقمی را وارد و تأیید کنید"
    const val SAVE = "ذخیره تنظیمات"
    const val SHOW_PIN = "نمایش PIN"
    const val HIDE_PIN = "پنهان کردن PIN"

    const val TOAST_LOCK_ON = "قفل امنیتی فعال شد."
    const val TOAST_LOCK_OFF = "قفل امنیتی غیرفعال شد."
    const val TOAST_PIN_SHORT = "⚠️ لطفاً رمز عبور ۴ رقمی (PIN) را کامل وارد کنید"
    const val TOAST_MISMATCH = "⚠️ رمزها یکسان نیستند؛ لطفاً رمز را دوباره بررسی کنید"
    const val TOAST_SAVED_ON = "قفل امنیتی برنامه ذخیره و فعال شد 🔒"
    const val TOAST_SAVED_OFF = "قفل امنیتی غیرفعال شد"

    const val MSG_INCOMPLETE = "رمز را کامل وارد کنید"
    const val MSG_MATCH = "✓ رمزها مطابقت دارند"
    const val MSG_MISMATCH = "✕ رمزها مطابقت ندارند"

    private val validPin = Regex("^[0-9]{4}$")
    private const val PERSIAN = "۰۱۲۳۴۵۶۷۸۹"
    private const val ARABIC = "٠١٢٣٤٥٦٧٨٩"

    /** وضعیت آغازین پنجره از مقدارهای ذخیره‌شده (B114: هرگز از state پیشین صفحه). */
    fun open(source: SecuritySettingsSource): SecurityDraft = SecurityDraft(
        lock = source.lockRaw == "true",
        biometric = source.biometricRaw == "true",
        pin = source.pinRaw ?: "",
        storedPin = source.pinRaw ?: "",
    )

    /** پاک‌سازی کادر رمز Native: ارقام فارسی و (B116) عربی-هندی ← لاتین، غیررقمی حذف، چهار رقم اول. */
    fun sanitize(input: String): String = buildString {
        for (ch in input) {
            val d = when {
                ch in '0'..'9' -> ch
                PERSIAN.indexOf(ch) >= 0 -> '0' + PERSIAN.indexOf(ch)
                ARABIC.indexOf(ch) >= 0 -> '0' + ARABIC.indexOf(ch)
                else -> null
            }
            if (d != null && length < 4) append(d)
        }
    }

    /** پاک‌سازی WebView (`replace(/[۰-۹]/g,…).replace(/\D/g,"").slice(0,4)`)؛ فقط سند B116 در آزمون. */
    fun webViewSanitize(input: String): String =
        input.map { ch -> PERSIAN.indexOf(ch).let { if (it >= 0) '0' + it else ch } }.filter { it in '0'..'9' }.joinToString("").take(4)

    fun isValidPin(pin: String): Boolean = validPin.matches(pin)

    /** «آماده» Native: PIN چهار رقم لاتین و (PIN ذخیره‌شدهٔ معتبر و برابر، یا برابر تکرار). B117. */
    fun pinReady(d: SecurityDraft): Boolean =
        isValidPin(d.pin) && ((isValidPin(d.storedPin) && d.pin == d.storedPin) || d.pin == d.confirm)

    /** `hnSecurityPinReady` WebView (فقط سند B117): طول ۴ و برابر PIN ذخیره‌شده یا تکرار. */
    fun webViewPinReady(d: SecurityDraft): Boolean = d.pin.length == 4 && (d.pin == d.storedPin || d.pin == d.confirm)

    /** کادر اثر انگشت غیرفعال (`disabled: !ready && !B`). */
    fun biometricDisabled(d: SecurityDraft): Boolean = !pinReady(d) && !d.biometric

    fun biometricSubtitle(d: SecurityDraft): String = if (pinReady(d)) BIOMETRIC_READY else BIOMETRIC_BLOCKED

    /** پیام زیر «تکرار رمز» (فقط وقتی تکرار خالی نیست). */
    fun confirmMessage(d: SecurityDraft): PinConfirmMessage? = when {
        d.confirm.isEmpty() -> null
        d.confirm.length < 4 -> PinConfirmMessage(MSG_INCOMPLETE, PinConfirmTone.AMBER, alert = false)
        d.confirm == d.pin -> PinConfirmMessage(MSG_MATCH, PinConfirmTone.EMERALD, alert = false)
        else -> PinConfirmMessage(MSG_MISMATCH, PinConfirmTone.ROSE, alert = true)
    }

    /** کلید «فعال‌سازی قفل ورود»: قفل روشن بی آمادگی ⇒ اثر انگشت خاموش؛ پیام کوتاه مثل WebView (هنوز ذخیره نشده). */
    fun toggleLock(d: SecurityDraft, enabled: Boolean): Pair<SecurityDraft, String> {
        val next = d.copy(lock = enabled, biometric = if (enabled && !pinReady(d)) false else d.biometric)
        return next to (if (enabled) TOAST_LOCK_ON else TOAST_LOCK_OFF)
    }

    fun typePin(d: SecurityDraft, input: String): SecurityDraft = d.copy(pin = sanitize(input), confirm = "", pinInvalid = false)

    fun typeConfirm(d: SecurityDraft, input: String): SecurityDraft = d.copy(confirm = sanitize(input), confirmInvalid = false)

    /** اثر انگشت: روشن کردن بی آمادگی بی‌اثر (قاعدهٔ مالک)؛ خاموش کردن همیشه. */
    fun toggleBiometric(d: SecurityDraft, checked: Boolean): SecurityDraft {
        if (checked && (biometricDisabled(d) || !pinReady(d))) return d
        return d.copy(biometric = checked)
    }

    /** «ذخیره تنظیمات». B115: PIN ذخیره‌شدهٔ معتبرِ دست‌نخورده تکرار نمی‌خواهد. */
    fun save(d: SecurityDraft): SecuritySaveResult {
        if (d.lock && d.pin.length < 4) return SecuritySaveResult(saved = false, toast = TOAST_PIN_SHORT, invalidPin = true)
        val unchangedStored = isValidPin(d.storedPin) && d.pin == d.storedPin
        if (d.lock && d.pin != d.confirm && !unchangedStored) {
            return SecuritySaveResult(saved = false, toast = TOAST_MISMATCH, invalidConfirm = true)
        }
        return SecuritySaveResult(
            saved = true,
            toast = if (d.lock) TOAST_SAVED_ON else TOAST_SAVED_OFF,
            lock = d.lock,
            pin = if (d.lock) d.pin else null,
            biometric = d.lock && d.biometric && isValidPin(d.pin),
        )
    }

    /** پس از «ذخیره» ناموفق: علامت خطای کادر. */
    fun markInvalid(d: SecurityDraft, r: SecuritySaveResult): SecurityDraft =
        d.copy(pinInvalid = d.pinInvalid || r.invalidPin, confirmInvalid = d.confirmInvalid || r.invalidConfirm)
}
