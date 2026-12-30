package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.DeviceSms
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.model.SmsFetch
import com.maymoney.app.domain.model.SmsNotice
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.DeviceSmsRepository
import com.maymoney.app.domain.repository.PermissionsWriteRepository
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.repository.SmsPatternRepository
import com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase
import com.maymoney.app.domain.usecase.settings.PermissionsWriteRules
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId

/**
 * «پیامک گوشی» در «پیامبانک» (گام ۷ نقشهٔ راه؛ برگردان `HnBridge.readBankSmsInboxJson`/`requestSmsPermission`، گیرندهٔ
 * `SMS_RECEIVED` و کد ۱۰۰۳ `MainActivity` با `i$`/`__hesabnoSyncDeviceBankSms`/`__hesabnoSendSmsNotification` در `067-inline.js`):
 * پیامک‌های بانکی گوشی در صندوق `bank_sms` (همان قالب `hesabno:payambank:inbox`) و برای هر پیامک تازه یک ردیف «مرکز اعلان‌ها»
 * (قاعده‌ها در [BankSmsIngestRules]). اعلان سیستمی را میزبان با [SmsNotice.nativeId] می‌فرستد.
 *
 * - **B171 (فقط Native):** هیچ پیامکی خوانده یا افزوده نمی‌شود وقتی «پیامک‌ها» در «مدیریت دسترسی‌ها» خاموش است
 *   (`saved.sms === false` یا `hesabno:sms === "false"`)؛ WebView فقط مجوز اندروید را می‌سنجید.
 * - **B172 (فقط Native):** «دریافت از گوشی» بی مجوز هر دو مجوز (READ_SMS + RECEIVE_SMS) را در یک پنجره می‌خواهد؛ WebView فقط
 *   READ_SMS را می‌خواست و سپس پیام «… هر دو مجوز پیامک لازم است» می‌داد و دریافت زنده روشن نمی‌شد.
 * - **B173 (فقط Native):** با «اعلان‌ها»ی خاموش در «مدیریت دسترسی‌ها» (`saved.notifications === false`) اعلان پیامک تازه نه فرستاده و
 *   نه در «مرکز اعلان‌ها» ثبت می‌شود (همان قاعدهٔ B168 یادآورها)؛ WebView می‌فرستاد.
 */
class DeviceSmsUseCase(
    private val inbox: BankSmsRepository,
    private val patterns: SmsPatternRepository,
    private val device: DeviceSmsRepository,
    private val settings: SettingsPageRepository,
    private val permissionsWrite: PermissionsWriteRepository,
    private val center: NotificationCenterUseCase,
    private val newSmsId: () -> String,
    private val newNoticeId: () -> String,
    private val now: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    /** `_firedSmsNotifs`: شناسه‌هایی که در این اجرای برنامه اعلان گرفته‌اند. */
    private val fired = mutableSetOf<String>()

    /** «پیامک‌ها» در «مدیریت دسترسی‌ها» خاموش نیست (B171). */
    suspend fun settingOn(): Boolean {
        val s = settings.getStoredPermissions()
        return s.flags["sms"] != false && s.smsRaw != "false"
    }

    private suspend fun notificationsOn(): Boolean = settings.getStoredPermissions().flags["notifications"] != false

    /** دریافت زنده با گیرندهٔ `SMS_RECEIVED` فقط با هر دو مجوز (`hasCompleteSmsPermission`). */
    fun canReceiveLive(): Boolean = device.canRead() && device.canReceive()

    /** `i$` + `__hesabnoSendSmsNotification` برای نخستین پنج پیامک تازه. */
    private suspend fun ingest(items: List<DeviceSms?>, notify: Boolean = true): Pair<Int, List<SmsNotice>> {
        val visible = BankSmsWriteRules.visiblePatterns(patterns.getAll())
        // B175: یک خواندن-و-نوشتن صندوق در هر لحظه (گیرندهٔ پیامک با برنامهٔ بسته هم همین صندوق را می‌نویسد).
        val result = BankSmsInboxLock.mutex.withLock {
            BankSmsIngestRules.ingest(inbox.getAll(), items, visible, zone(), newSmsId).also { r -> r.inbox?.let { inbox.replaceAll(it) } }
        }
        if (!notify || result.added.isEmpty() || !notificationsOn()) return result.added.size to emptyList()
        val notices = mutableListOf<SmsNotice>()
        for (sms in result.added.take(BankSmsIngestRules.NOTIFY_MAX)) {
            val smsId = sms.id?.text ?: continue
            if (!fired.add(smsId)) continue
            val notice = SmsNotice(
                BankSmsIngestRules.NOTICE_TITLE, BankSmsIngestRules.noticeBody(sms), BankSmsIngestRules.noticeTarget(smsId), smsId, newNoticeId(),
            )
            center.add(notice.title, notice.body, notice.target, now(), notice.nativeId)
            notices += notice
        }
        return result.added.size to notices
    }

    private suspend fun readDevice(): List<DeviceSms> = device.inbox(BankSmsIngestRules.DEVICE_LIMIT, BankSmsIngestRules::isLikelyBankSms)

    /** «دریافت از گوشی» (`__hesabnoSyncDeviceBankSms(toast)`). */
    suspend fun fetchFromPhone(): SmsFetch {
        // بی مجوز خواندن: پنجرهٔ مجوز (هر دو مجوز، B172) و پیام «لطفاً مجوز …» مثل `readBankSmsInboxJson` ⇒ "[]".
        if (!device.canRead()) return SmsFetch(BankSmsIngestRules.TOAST_ASK_PERMISSION, requestPermission = true)
        if (!settingOn()) return SmsFetch(BankSmsIngestRules.TOAST_SETTING_OFF)
        val rows = readDevice()
        if (rows.isEmpty()) return SmsFetch(BankSmsIngestRules.TOAST_NONE_ON_PHONE)
        val (n, notices) = ingest(rows)
        return SmsFetch(BankSmsIngestRules.syncToast(n), notices = notices, added = n)
    }

    /**
     * پاسخ پنجرهٔ مجوز «دریافت از گوشی» (کد ۱۰۰۳): `{sms, smsGranted}` با پذیرفته شدن هر دو مجوز نوشته می‌شود
     * (`__hesabnoOnNativePermissionResult`)، سپس با مجوز خواندن صندوق خوانده می‌شود (`__hesabnoOnNativeSmsFetched`) وگرنه پیام Java.
     */
    suspend fun permissionResult(): SmsFetch {
        val read = device.canRead()
        val receive = device.canReceive()
        val granted = read && receive
        // B171 با تنظیم پیش از این پنجره: `{sms: false}` همین پاسخ (یک مجوز از دو) دسترسی را «خاموش» نمی‌کند؛ Java با READ_SMS
        // صندوق را می‌خواند (`deliverSmsBatchToWeb`). با هر دو مجوز `{sms: true}` تنظیم را روشن می‌کند (B172).
        val wasOn = settingOn()
        permissionsWrite.apply(PermissionsWriteRules.resultPatch(PermissionKey.SMS, granted))
        if (read && (if (granted) settingOn() else wasOn)) {
            val (n, notices) = ingest(readDevice())
            return SmsFetch(BankSmsIngestRules.permissionFetchedToast(n), notices = notices, added = n)
        }
        return SmsFetch(if (read || receive) BankSmsIngestRules.TOAST_PARTIAL else BankSmsIngestRules.TOAST_DENIED)
    }

    /**
     * پس از دادن مجوز پیامک از «مدیریت دسترسی‌ها»، «اعطای همه» یا گام دسترسی‌های اجرای اول (کد ۱۰۰۳ ⇒ `deliverSmsBatchToWeb` بی
     * پیام): صندوق گوشی بی‌صدا افزوده می‌شود (اعلان‌ها مثل WebView فرستاده می‌شوند).
     */
    suspend fun importAfterGrant(): SmsFetch {
        if (!device.canRead() || !settingOn()) return SmsFetch(null)
        val (n, notices) = ingest(readDevice())
        return SmsFetch(null, notices = notices, added = n)
    }

    /**
     * `navigate("sms:<id>")` در 000b فقط وقتی موفق است که `__hesabnoOpenSmsFromNotification` پیامکی پیدا کند
     * ([BankSmsIngestRules.findForNotification])؛ وگرنه اعلان خوانده نمی‌شود.
     */
    suspend fun notificationOpenable(target: String): Boolean {
        val tid = target.removePrefix("sms:")
        val all = inbox.getAll()
        return if (tid.isEmpty()) all.isNotEmpty() else all.any { BankSmsWriteRules.key(it) == tid || it.rawText == tid }
    }

    /** پیامک رسیدهٔ زنده (`deliverIncomingSmsToWeb` ⇒ `__hesabnoOnNativeSmsReceived`)؛ صافی `isLikelyBankSms` پیش از این. */
    suspend fun received(sender: String?, body: String, timestamp: Long): SmsFetch {
        if (!BankSmsIngestRules.isLikelyBankSms(body) || !settingOn()) return SmsFetch(null)
        val ts = if (timestamp > 0) timestamp else now()
        val (n, notices) = ingest(listOf(DeviceSms(BankSmsIngestRules.receivedId(ts), sender.orEmpty(), body, ts)))
        return SmsFetch(null, notices = notices, added = n)
    }
}
