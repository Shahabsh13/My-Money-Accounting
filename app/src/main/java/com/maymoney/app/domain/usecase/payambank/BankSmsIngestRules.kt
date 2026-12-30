package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.BankSmsRegistration
import com.maymoney.app.domain.model.DeviceSms
import com.maymoney.app.domain.model.SmsIngest
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.TransactionTemplate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * قاعده‌های خالص «پیامک گوشی» در «پیامبانک» (گام ۷ نقشهٔ راه؛ برگردان `MainActivity` + `067-inline.js`):
 * - [isLikelyBankSms] = `MainActivity.isLikelyBankSms` (صافی پیامک‌های صندوق و رسیدهٔ زنده پیش از پردازش)؛
 * - [ingest] = `i$` (`__hesabnoIngestNativeSmsJson`): پردازش با `T1(body, vk(), address)` ([BankSmsParser.analyze])، کنار گذاشتن بی‌مبلغ
 *   و تکراری (هم‌شناسه یا هم‌متن با صندوق یا افزوده‌های همین بار)، شناسهٔ `native-sms-…` (خالی ⇒ شناسهٔ تازهٔ `sms-…`)، «تاریخ دریافت»
 *   `toLocaleDateString("fa-IR")` و افزودن به ابتدای صندوق؛
 * - [notice] = `__hesabnoBuildSmsNotification`؛ [NOTIFY_MAX] = نخستین پنج پیامک تازه اعلان می‌گیرند؛
 * - پیام‌های «دریافت از گوشی» (`__hesabnoSyncDeviceBankSms`/`__hesabnoOnNativeSmsFetched`) و پیام‌های Java پس از پنجرهٔ مجوز؛
 * - [findForNotification] = `__hesabnoOpenSmsFromNotification` و [notificationForm] = `__hesabnoOpenAddFromSms` (با B174).
 * مرجع تفاضلی: `tools/js/native-device-sms-fixtures.cjs` (کد واقعی WebView) ⇒ `BankSmsIngestRulesTest`.
 */
object BankSmsIngestRules {
    /** `readBankSmsInboxJson(120)` / `queryBankSmsFromDevice(120)`. */
    const val DEVICE_LIMIT = 120
    const val NOTIFY_MAX = 5
    const val NOTICE_TITLE = "پیامکش اومد؛ ثبتش نمیکنی؟"
    const val DEFAULT_BANK = "بانک شتاب"
    const val TOAST_ALL_RECEIVED = "همه پیامک‌های بانکی گوشی قبلاً دریافت شده‌اند ✓"
    const val TOAST_NONE_ON_PHONE = "پیامک بانکی جدیدی در گوشی یافت نشد."
    const val TOAST_NONE_IN_INBOX = "پیامک بانکی جدیدی در صندوق گوشی یافت نشد."
    const val TOAST_ASK_PERMISSION = "لطفاً مجوز دسترسی به پیامک را در پنجره اندروید تأیید کنید."
    /** Java کد ۱۰۰۳: یکی از دو مجوز. */
    const val TOAST_PARTIAL = "برای فعال‌شدن کامل دریافت پیامک بانکی، هر دو مجوز پیامک لازم است"
    /** Java کد ۱۰۰۳: هیچ‌کدام. */
    const val TOAST_DENIED = "برای خواندن خودکار پیامک‌های بانکی، مجوز پیامک لازم است"
    /**
     * **B171 (فقط Native):** دسترسی «پیامک‌ها» در «مدیریت دسترسی‌ها» خاموش است (`saved.sms === false` یا `hesabno:sms === "false"`)
     * ولی مجوز اندروید داده شده؛ WebView باز هم می‌خواند و می‌افزود.
     */
    const val TOAST_SETTING_OFF = "دسترسی «پیامک‌ها (پیامبانک بانکی)» در «مدیریت دسترسی‌ها» خاموش است."

    private val words = listOf("بانک", "مبلغ", "واریز", "برداشت", "مانده", "حساب", "کارت", "بستانکار", "بدهکار", "بلو", "خرید")

    /** `isLikelyBankSms`: دست‌کم ۱۰ نویسه، یکی از واژه‌های بانکی و دست‌کم یک رقم لاتین/فارسی/عربی. */
    fun isLikelyBankSms(body: String?): Boolean {
        if (body == null || body.length < 10) return false
        if (words.none { body.contains(it) }) return false
        return body.any { it in '0'..'9' || it in '۰'..'۹' || it in '٠'..'٩' }
    }

    /** شناسهٔ پیامک صندوق گوشی (`"native-sms-" + (id != null ? id : date)`). */
    fun inboxId(rowId: String?, date: Long): String = "native-sms-" + (rowId ?: date.toString())

    /** شناسهٔ پیامک رسیدهٔ زنده (`native-sms-${ts||Date.now()}`). */
    fun receivedId(timestamp: Long): String = "native-sms-$timestamp"

    private val anchorJalali = JalaliDate(1400, 1, 1)
    private val anchorEpochDay: Long = JalaliCalendar.toGregorian(anchorJalali).let { LocalDate.of(it.year, it.month, it.day).toEpochDay() }

    /** `new Date(ms).toLocaleDateString("fa-IR")`: «سال/ماه/روز» شمسی با رقم فارسی و بی صفر پیشین (در منطقهٔ زمانی گوشی). */
    fun receivedAt(millis: Long, zone: ZoneId): String {
        val day = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        val j = JalaliDays.shift(anchorJalali, ChronoUnit.DAYS.between(LocalDate.ofEpochDay(anchorEpochDay), day).toInt())
        return JalaliCalendar.toPersianDigits("${j.year}/${j.month}/${j.day}")
    }

    private fun idText(sms: BankSms): String? = sms.id?.text

    /**
     * `i$(items)`: [newId] شناسهٔ `sms-…` نتیجهٔ پردازش برای پیامک بی‌شناسه.
     */
    fun ingest(
        inbox: List<BankSms>,
        items: List<DeviceSms?>,
        patterns: List<SmsPattern>,
        zone: ZoneId,
        newId: () -> String,
    ): SmsIngest = ingest(inbox, items, patterns, zone, SmsBankCatalog.banks, newId)

    /** همان [ingest] با کتابخانهٔ [banks] (شماره‌فرستنده‌های کاربر، B179). */
    fun ingest(
        inbox: List<BankSms>,
        items: List<DeviceSms?>,
        patterns: List<SmsPattern>,
        zone: ZoneId,
        banks: List<com.maymoney.app.domain.model.SmsBankProfile>,
        newId: () -> String,
    ): SmsIngest {
        val added = mutableListOf<BankSms>()
        for (it in items) {
            val body = it?.body ?: continue
            val parsed = BankSmsParser.analyze(body, patterns, it.address, banks) ?: continue
            if (parsed.amount == 0L) continue
            val smsId = it.id?.takeIf { id -> id.isNotEmpty() } ?: newId()
            val dup = { x: BankSms -> idText(x) == smsId || x.rawText == parsed.rawText }
            if (inbox.any(dup) || added.any(dup)) continue
            var sms = BankSmsWriteRules.toSms(parsed, smsId)
            val date = it.date
            if (date != null && date != 0L) sms = sms.copy(receivedAt = receivedAt(date, zone))
            added += sms
        }
        if (added.isEmpty()) return SmsIngest(null, emptyList())
        val next = (added + inbox).mapIndexed { i, s -> if (s.position == i) s else s.copy(position = i) }
        return SmsIngest(next, added)
    }

    /** `__hesabnoBuildSmsNotification(parsed)`: عنوان، متن (نام بانک بریده، خالی ⇒ «بانک شتاب») و مقصد `sms:<id>`. */
    fun noticeBody(sms: BankSms): String = sms.bankName?.trim()?.ifEmpty { null } ?: DEFAULT_BANK

    fun noticeTarget(smsId: String): String = "sms:$smsId"

    /** پیام «دریافت از گوشی» پس از خواندن صندوق غیرخالی (`__hesabnoSyncDeviceBankSms`). */
    fun syncToast(added: Int): String = if (added > 0) fetchedToast(added) else TOAST_ALL_RECEIVED

    /** پیام پس از پاسخ پنجرهٔ مجوز (`__hesabnoOnNativeSmsFetched`). */
    fun permissionFetchedToast(added: Int): String = if (added > 0) fetchedToast(added) else TOAST_NONE_IN_INBOX

    private fun fetchedToast(n: Int) = "${JalaliCalendar.toPersianDigits(n.toString())} پیامک بانکی جدید از گوشی دریافت شد ✓"

    /**
     * `__hesabnoOpenSmsFromNotification(tid)`: پیشوند `sms:` برداشته می‌شود؛ پیامک هم‌شناسه (`String(x.id)`) یا هم‌متن؛ مقصد خالی ⇒
     * نخستین پیامک ثبت‌نشده یا نخستین پیامک صندوق؛ نبود ⇒ null (اعلان خوانده نمی‌شود).
     */
    fun findForNotification(inbox: List<BankSmsRecord>, target: String?): BankSmsRecord? {
        val tid = target.orEmpty().removePrefix("sms:")
        if (tid.isNotEmpty()) return inbox.firstOrNull { it.key == tid || it.rawText == tid }
        return inbox.firstOrNull { !it.registered } ?: inbox.firstOrNull()
    }

    /**
     * `__hesabnoOpenAddFromSms(sms)`: فرم سند تازه بی پیام؛ نوع `income` یا در غیر این صورت `expense`؛ مبلغ پیش‌پر
     * ([BankSmsWriteRules.prefillAmount]، قاعدهٔ مالک)؛ ردیف دوم = حساب منطبق (قاعدهٔ مالک (۱۰)). پیامک در انتظار = همان پیامک.
     *
     * **B174 (فقط Native):** WebView بی حساب منطبق یکتا نام بانک پیامک (مثلاً «بلوبانک») را در ردیف دوم می‌گذارد که سرفصل نیست؛
     * Native آن را خالی می‌گذارد تا کاربر حساب را خودش انتخاب کند (مثل نبود حساب در فرم).
     */
    fun notificationForm(record: BankSmsRecord, accounts: List<BankSmsBankAccount>): BankSmsRegistration.Open {
        val type = if (record.type == "income") "income" else "expense"
        val account = BankSmsPageRules.matchAccount(record.bankName, accounts)
        val template = TransactionTemplate(
            type = type, amount = BankSmsWriteRules.prefillAmount(record.amountText), to = "", from = account?.name.orEmpty(),
            description = "", name = "",
        )
        return BankSmsRegistration.Open(type, template, record.key, record.position, "")
    }
}
