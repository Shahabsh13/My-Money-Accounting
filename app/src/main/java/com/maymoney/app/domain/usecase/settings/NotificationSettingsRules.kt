package com.maymoney.app.domain.usecase.settings

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.CheckAlertOption
import com.maymoney.app.domain.model.NotificationDraft
import com.maymoney.app.domain.model.SettingsPageSource

/**
 * قواعد خالص پنجرهٔ «اعلان‌ها» (فاز C، برش C-8): `b === "reminder"` در `Rq` (067) با زبانه‌های «یادآوری ثبت» / «چک وام و قسط»
 * اسکریپت 075 و فهرست درون‌خطی روزهای اسکریپت 076 (پنجرهٔ جدای `checkAlert` در WebView پنهان می‌ماند؛ «تأیید» 076 آن را با
 * `visibility: hidden` باز می‌کند، گزینه و «تأیید» واقعی را می‌زند). مرجع تفاضلی: `settings/js-settings-write-fixtures.json`.
 *
 * - کلید یادآوری و ساعت **همان لحظه** نوشته می‌شوند (`hesabno:reminder` = "true"/"false"، `hesabno:reminderTime`)، مثل WebView؛
 *   «ذخیره اعلان‌ها» فقط پنجره را می‌بندد و پیام می‌دهد (زمان‌بندی اعلان اندروید `HnBridge.saveDailyReminderConfig` و درخواست
 *   مجوز اعلان در این برش وصل نیستند — ممیزی C-8).
 * - روزهای هشدار فقط با «تأیید» زبانهٔ چک نوشته می‌شوند (`hesabno:checkAlertDays` = "1"/"2"/"3"/"5"/"7").
 * - **B118:** گزینهٔ آغازین فهرست از مقدار ذخیره‌شده (برابر یکی از گزینه‌ها، وگرنه «۳ روز (پیش‌فرض)»)، نه جست‌وجوی زیررشتهٔ متن
 *   ردیف ([webViewSelection]: «۱۱ روز» ⇒ «۱ روز»).
 */
object NotificationSettingsRules {
    const val TITLE = "اعلان‌ها"
    const val TAB_DAILY = "یادآوری ثبت"
    const val TAB_CHECKS = "چک وام و قسط"
    const val REMINDER_TITLE = "یادآوری ثبت روزانه هزینه‌ها"
    const val REMINDER_SUBTITLE = "ارسال نوتیفیکیشن شبانه جهت فراموش نشدن دخل‌وخرج"
    const val TIME_LABEL = "ساعت یادآوری روزانه"
    const val SAVE = "ذخیره اعلان‌ها"
    const val CHECKS_TITLE = "چک وام و قسط"
    const val CHECKS_TEXT = "چند روز قبل از موعد سررسید چک، وام و قسط هشدار داده شود؟"
    const val CONFIRM = "تأیید"
    const val TOAST_SAVED = "تنظیمات اعلان‌ها ذخیره شد."
    const val TOAST_CHECK_SAVED = "تنظیمات هشدار چک وام و قسط ذخیره شد."
    const val DEFAULT_DAYS = "3"

    val OPTIONS: List<CheckAlertOption> = listOf(
        CheckAlertOption("1", "۱ روز قبل از سررسید"),
        CheckAlertOption("2", "۲ روز قبل از سررسید"),
        CheckAlertOption("3", "۳ روز قبل از سررسید (پیش‌فرض)"),
        CheckAlertOption("5", "۵ روز قبل از سررسید"),
        CheckAlertOption("7", "۱ هفته قبل از سررسید"),
    )

    fun open(source: SettingsPageSource): NotificationDraft = NotificationDraft(
        reminderOn = SettingsPageRules.reminderOn(source.reminderRaw),
        time = SettingsPageRules.reminderTime(source.reminderTimeRaw),
        checksTab = false,
        selectedDays = selection(source.checkAlertDaysRaw),
    )

    /** B118: `Number(checkAlertDays) || 3` برابر یکی از گزینه‌ها ⇒ همان، وگرنه "3". */
    fun selection(checkAlertDaysRaw: String?): String {
        val text = SettingsPageRules.jsNumberText(SettingsPageRules.checkAlertDays(checkAlertDaysRaw))
        return if (OPTIONS.any { it.value == text }) text else DEFAULT_DAYS
    }

    /** قاعدهٔ 076 روی متن ردیف «اعلان‌ها» (فقط سند B118). */
    fun webViewSelection(rowText: String): String = when {
        rowText.contains("۱ روز") -> "1"
        rowText.contains("۲ روز") -> "2"
        rowText.contains("۵ روز") -> "5"
        rowText.contains("۷ روز") || rowText.contains("۱ هفته") -> "7"
        else -> "3"
    }

    /** ساعت `input type=time` به صورت HH:mm. */
    fun timeText(hour: Int, minute: Int): String = "%02d:%02d".format(java.util.Locale.ROOT, hour, minute)

    /** [hour, minute] از متن ذخیره‌شده؛ نامعتبر ⇒ ۲۱:۰۰. */
    fun parseTime(time: String): Pair<Int, Int> {
        val m = Regex("^(\\d{1,2}):(\\d{2})").find(time) ?: return 21 to 0
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        return if (h in 0..23 && min in 0..59) h to min else 21 to 0
    }

    /** ساعت پنجره با ارقام لاتین مثل مقدار ذخیره‌شده (کادر `font-mono`). */
    fun timeLabel(time: String): String = time

    /** ساعت با ارقام فارسی (نشان ردیف). */
    fun persianTime(time: String): String = JalaliCalendar.toPersianDigits(time)
}
