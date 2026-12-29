package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.SettingsPageSource
import com.maymoney.app.domain.model.SettingsPageView
import com.maymoney.app.domain.model.SettingsRow
import com.maymoney.app.domain.model.SettingsRowKind
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import java.math.BigDecimal

/**
 * قواعد خالص صفحهٔ «تنظیمات پایه» (بند ۵، `Rq` + ردیف `Ql` در `067-inline.js`). مرجع: `settings/settings-reference.json`.
 *
 * - «قفل امنیتی»: «فعال» فقط وقتی `hesabno:lock === "true"` **و** `hesabno:pin` دقیقاً چهار رقم لاتین است — همان قاعدهٔ
 *   دروازهٔ قفل هنگام شروع WebView (`hnLockOpen`) که قفل بی‌PIN معتبر را خاموش می‌کند (اصلاح ۱ ممیزی بند ۵).
 * - «اعلان‌ها»: `reminder !== "false"` ⇒ ساعت (`reminderTime || "21:00"`) وگرنه «خاموش»؛ سپس « · چک وام و قسط N روز» با
 *   `Number(checkAlertDays) || 3`؛ ارقام با `te` فارسی.
 * - جداسازی ارقام: `numFormat || number_format`، فقط slash/space/standard/comma وگرنه comma — **B154:** ردیف دیگر ساخته نمی‌شود
 *   (سه ردیف؛ جداکننده همیشه «,»)؛ [numberFormat]/[numberFormatRow] فقط سند.
 * - **تصمیم الزام‌آور صاحب پروژه (۱۴۰۵/۰۹/۲۱):** ردیف «واحد پول و جداسازی ارقام» WebView در Native بی‌گزینهٔ ریال/تومان است:
 *   عنوان «جداسازی ارقام»، زیرنویس «تفکیک ارقام» و نشان فقط قالب ارقام ([numberFormatRow]). متن WebView با
 *   [webViewCurrencyFormatRow] فقط به‌عنوان سند در آزمون می‌ماند؛ `hesabno:currency` خوانده نمی‌شود.
 */
object SettingsPageRules {
    const val PAGE_TITLE = "تنظیمات پایه"
    const val ACTIVE = "فعال"
    const val INACTIVE = "غیرفعال"
    const val REMINDER_OFF = "خاموش"
    const val DEFAULT_REMINDER_TIME = "21:00"
    const val DEFAULT_ALERT_DAYS = 3.0

    const val HOME_TITLE = "تنظیمات صفحه اول"
    const val HOME_SUBTITLE = "چیدمان ویجت‌ها و نمودارها"
    const val HOME_BADGE = "شخصی‌سازی"
    const val SECURITY_TITLE = "قفل امنیتی"
    const val SECURITY_SUBTITLE = "رمز عبور و اثر انگشت"
    const val NOTIFICATIONS_TITLE = "اعلان‌ها"
    const val NOTIFICATIONS_SUBTITLE = "یادآوری هزینه‌ها و سررسید چک وام و قسط"

    /** عنوان/زیرنویس ردیف قالب ارقام در Native (تصمیم صاحب پروژه: بدون «واحد پول»/«ریال، تومان»). */
    const val NUMBER_FORMAT_TITLE = "جداسازی ارقام"
    const val NUMBER_FORMAT_SUBTITLE = "تفکیک ارقام"

    /** متن WebView ردیف «واحد پول و جداسازی ارقام» (فقط سند؛ در Native ساخته نمی‌شود). */
    const val WEBVIEW_CURRENCY_TITLE = "واحد پول و جداسازی ارقام"
    const val WEBVIEW_CURRENCY_SUBTITLE = "ریال، تومان و تفکیک ارقام"

    private val pinPattern = Regex("^[0-9]{4}$")
    private val formats = setOf("slash", "space", "standard", "comma")

    fun view(source: SettingsPageSource): SettingsPageView = SettingsPageView(
        title = PAGE_TITLE,
        rows = listOf(
            SettingsRow(SettingsRowKind.HOME_WIDGETS, HOME_TITLE, HOME_SUBTITLE, HOME_BADGE),
            SettingsRow(
                SettingsRowKind.SECURITY, SECURITY_TITLE, SECURITY_SUBTITLE,
                if (lockEnabled(source.lockRaw, source.pinRaw)) ACTIVE else INACTIVE,
            ),
            SettingsRow(SettingsRowKind.NOTIFICATIONS, NOTIFICATIONS_TITLE, NOTIFICATIONS_SUBTITLE, notificationsBadge(source)),
            // B154 (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴): ردیف «جداسازی ارقام» حذف شد؛ برنامه همه‌جا «,» را می‌کشد.
            // [numberFormatRow] فقط سند ردیف C-8 و WebView می‌ماند.
        ),
    )

    /** قفل فعال: `lock === "true"` و PIN چهار رقم لاتین (`/^\d{4}$/` دروازهٔ شروع WebView). */
    fun lockEnabled(lockRaw: String?, pinRaw: String?): Boolean =
        lockRaw == "true" && pinRaw != null && pinPattern.matches(pinRaw)

    /** نشان WebView (`Rq`): فقط `lock === "true"`، بی‌توجه به PIN (سند اصلاح ۱). */
    fun webViewLockBadge(lockRaw: String?): String = if (lockRaw == "true") ACTIVE else INACTIVE

    /** `hesabno:reminder !== "false"`. */
    fun reminderOn(reminderRaw: String?): Boolean = reminderRaw != "false"

    /** `hesabno:reminderTime || "21:00"`. */
    fun reminderTime(raw: String?): String = if (raw.isNullOrEmpty()) DEFAULT_REMINDER_TIME else raw

    /** `Number(hesabno:checkAlertDays) || 3` (null ⇒ `Number(null)` = 0 ⇒ ۳؛ NaN و صفر ⇒ ۳). */
    fun checkAlertDays(raw: String?): Double {
        val n = if (raw == null) 0.0 else TodayTransactionRules.jsNumber(raw)
        return if (n == 0.0 || n.isNaN()) DEFAULT_ALERT_DAYS else n
    }

    /** `String(number)` جاوااسکریپت برای عددهای این صفحه. */
    fun jsNumberText(value: Double): String = when {
        value.isNaN() -> "NaN"
        value == Double.POSITIVE_INFINITY -> "Infinity"
        value == Double.NEGATIVE_INFINITY -> "-Infinity"
        value == kotlin.math.floor(value) && kotlin.math.abs(value) < 1e21 -> BigDecimal(value).toPlainString()
        kotlin.math.abs(value) >= 1e-6 && kotlin.math.abs(value) < 1e21 -> BigDecimal(value.toString()).stripTrailingZeros().toPlainString()
        else -> value.toString()
    }

    fun notificationsBadge(source: SettingsPageSource): String {
        val head = if (reminderOn(source.reminderRaw)) JalaliCalendar.toPersianDigits(reminderTime(source.reminderTimeRaw)) else REMINDER_OFF
        val days = JalaliCalendar.toPersianDigits(jsNumberText(checkAlertDays(source.checkAlertDaysRaw)))
        return "$head · چک وام و قسط $days روز"
    }

    /** `numFormat || number_format` و فقط چهار مقدار معتبر، وگرنه `comma`. */
    fun numberFormat(numFormatRaw: String?, numberFormatRaw: String?): String {
        val raw = if (!numFormatRaw.isNullOrEmpty()) numFormatRaw else numberFormatRaw
        return if (raw != null && raw in formats) raw else "comma"
    }

    fun numberFormatLabel(format: String): String = when (format) {
        "slash" -> "اسلش (/)"
        "space" -> "فاصله"
        "standard" -> "کاما انگلیسی"
        else -> "ویرگول فارسی"
    }

    /** ردیف Native: فقط قالب ارقام (تصمیم صاحب پروژه). */
    fun numberFormatRow(format: String): SettingsRow =
        SettingsRow(SettingsRowKind.NUMBER_FORMAT, NUMBER_FORMAT_TITLE, NUMBER_FORMAT_SUBTITLE, numberFormatLabel(format))

    /** ردیف WebView با واحد پول (`s === "rial" ? "ریال" : "تومان"`)؛ فقط سند در آزمون. */
    fun webViewCurrencyFormatRow(currencyRaw: String?, format: String): SettingsRow = SettingsRow(
        SettingsRowKind.NUMBER_FORMAT, WEBVIEW_CURRENCY_TITLE, WEBVIEW_CURRENCY_SUBTITLE,
        (if (currencyRaw == "rial") "ریال" else "تومان") + " · " + numberFormatLabel(format),
    )
}
