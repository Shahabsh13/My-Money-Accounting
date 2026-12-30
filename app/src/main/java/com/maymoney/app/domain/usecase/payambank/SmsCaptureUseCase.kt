package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BankSmsRegistration
import com.maymoney.app.domain.model.DeviceSms
import com.maymoney.app.domain.model.SmsAmountChoice
import com.maymoney.app.domain.model.SmsFetch
import com.maymoney.app.domain.model.SmsNotice
import com.maymoney.app.domain.model.SmsSampleSource
import com.maymoney.app.domain.model.SmsTeachResult
import com.maymoney.app.domain.model.SuspiciousSms
import com.maymoney.app.domain.repository.BankSmsPageRepository
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.repository.SmsCaptureRepository
import com.maymoney.app.domain.repository.SmsPatternRepository
import com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId

/**
 * «دریافت پیامک بانکی با برنامهٔ بسته» (تأیید مالک ۲۰۲۶-۱۲-۳۰؛ رفتار تازه بیرون از هم‌ارزی WebView؛ قاعده‌ها در [SmsCaptureRules]):
 * گیرندهٔ `SMS_RECEIVED` نسخهٔ نصبی (برنامه بسته یا باز) [receive] را صدا می‌زند؛ لمس اعلان پیامک [form]؛ ثبت سند از پیامک
 * [remember]؛ صفحهٔ «آموزش پیامک بانک» [sample]/[teach]/[dismiss].
 *
 * - **B175** پیامک رسیده با برنامهٔ بسته در صندوق `bank_sms` (همان `i$`: کنار گذاشتن بی‌مبلغ، هم‌شناسه و هم‌متن) و یک اعلان برای هر
 *   پیامک تازه؛ «پیامک‌ها»ی خاموش در «مدیریت دسترسی‌ها» ⇒ هیچ (B171)؛ «اعلان‌ها»ی خاموش ⇒ ذخیره بی اعلان و بی ردیف «مرکز اعلان‌ها»
 *   (B173)؛ بی `POST_NOTIFICATIONS` اندروید ۱۳+ اعلان سیستمی را میزبان نمی‌فرستد.
 * - **B176** فقط بانک‌هایی که کاربر حساب بانکی‌شان را تعریف کرده.
 * - **B179** پیامک نامفهوم بانک کاربر ⇒ نگه‌داری و اعلان کم‌صدا (بی ردیف «مرکز اعلان‌ها»).
 */
class SmsCaptureUseCase(
    private val inbox: BankSmsRepository,
    private val patterns: SmsPatternRepository,
    private val page: BankSmsPageRepository,
    private val settings: SettingsPageRepository,
    private val center: NotificationCenterUseCase,
    private val store: SmsCaptureRepository,
    private val newSmsId: () -> String,
    private val newNoticeId: () -> String,
    private val now: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    /** «پیامک‌ها» در «مدیریت دسترسی‌ها» خاموش نیست (B171). */
    suspend fun settingOn(): Boolean {
        val s = settings.getStoredPermissions()
        return s.flags["sms"] != false && s.smsRaw != "false"
    }

    private suspend fun notificationsOn(): Boolean = settings.getStoredPermissions().flags["notifications"] != false

    private fun banks() = SmsBankCatalog.withSenders(store.senders())

    private suspend fun visiblePatterns() = BankSmsWriteRules.visiblePatterns(patterns.getAll())

    /** پیامک رسیده (گیرندهٔ manifest). اعلان‌ها را میزبان می‌فرستد ([SmsNotice.capture]/[SmsNotice.quiet]). */
    suspend fun receive(sender: String?, body: String, timestamp: Long): SmsFetch {
        if (body.isBlank() || !settingOn()) return SmsFetch(null)
        val banks = banks()
        val visible = visiblePatterns()
        val parsed = BankSmsParser.analyze(body, visible, sender, banks)
        val identified = BankSmsParser.identify(body, sender, banks)
        val bankName = parsed?.bankName?.takeIf { SmsCaptureRules.bankKey(it) != null } ?: identified?.name
        val key = SmsCaptureRules.bankKey(bankName) ?: return SmsFetch(null)
        val accounts = page.getAccounts()
        if (SmsCaptureRules.definedAccounts(key, accounts).isEmpty()) return SmsFetch(null)
        val ts = if (timestamp > 0) timestamp else now()
        if (parsed == null || parsed.amount == 0L) {
            if (!SmsCaptureRules.looksLikeTransaction(body)) return SmsFetch(null)
            return suspicious(sender.orEmpty(), body, ts, bankName.orEmpty())
        }
        val item = DeviceSms(BankSmsIngestRules.receivedId(ts), sender.orEmpty(), body, ts)
        val result = BankSmsInboxLock.mutex.withLock {
            BankSmsIngestRules.ingest(inbox.getAll(), listOf(item), visible, zone(), banks, newSmsId).also { r -> r.inbox?.let { inbox.replaceAll(it) } }
        }
        val sms = result.added.firstOrNull() ?: return SmsFetch(null)
        if (!notificationsOn()) return SmsFetch(null, added = 1)
        val smsKey = BankSmsWriteRules.key(sms)
        val account = SmsCaptureRules.resolveAccount(key, SmsCaptureRules.tail(parsed.cardNumber, parsed.accountNumber), accounts, store::rememberedAccount)
        val notice = SmsNotice(
            title = SmsCaptureRules.noticeTitle(sms.bankName, sms.type, sms.amount),
            body = SmsCaptureRules.noticeBody(account),
            target = BankSmsIngestRules.noticeTarget(smsKey),
            smsId = smsKey,
            nativeId = newNoticeId(),
            capture = true,
        )
        center.add(notice.title, notice.body, notice.target, now(), notice.nativeId)
        return SmsFetch(null, notices = listOf(notice), added = 1)
    }

    private suspend fun suspicious(sender: String, body: String, ts: Long, bankName: String): SmsFetch {
        val item = SuspiciousSms("sus-$ts", sender, body, ts, bankName)
        store.saveSuspicious((listOf(item) + store.suspicious().filter { it.body != body && it.id != item.id }).take(SmsCaptureRules.SUSPICIOUS_MAX))
        if (!notificationsOn()) return SmsFetch(null)
        val notice = SmsNotice(
            SmsCaptureRules.suspiciousTitle(bankName), SmsCaptureRules.SUSPICIOUS_BODY, SmsCaptureRules.sampleTarget(item.id), item.id, newNoticeId(),
            quiet = true,
        )
        return SmsFetch(null, notices = listOf(notice))
    }

    /** B178: فرم پیش‌پر پیامک مقصد `sms:<id>` (لمس اعلان یا ردیف «مرکز اعلان‌ها»)؛ پیامک نبود ⇒ null. */
    suspend fun form(target: String): BankSmsRegistration.Open? {
        val record = BankSmsIngestRules.findForNotification(page.getMessages(), target) ?: return null
        val accounts = page.getAccounts()
        val key = SmsCaptureRules.bankKey(record.bankName)
        val account = key?.let { SmsCaptureRules.resolveAccount(it, tailOf(record.rawText), accounts, store::rememberedAccount) }
            ?: BankSmsPageRules.matchAccount(record.bankName, accounts)
        return SmsCaptureRules.prefill(record, account, zone())
    }

    private suspend fun tailOf(raw: String?): String? {
        if (raw.isNullOrEmpty()) return null
        val parsed = BankSmsParser.analyze(raw, visiblePatterns(), null, banks()) ?: return null
        return SmsCaptureRules.tail(parsed.cardNumber, parsed.accountNumber)
    }

    /**
     * B177: پس از ثبت موفق سند از پیامک [smsKey]، حساب بانکی ردیف دوم ([account]) برای بانک پیامک (و چهار رقم آخر کارت/حسابش) به
     * خاطر سپرده می‌شود. حساب غیربانکی یا ساختگی (بی جایگاه) ⇒ هیچ.
     */
    suspend fun remember(smsKey: String, account: Account?) {
        if (account == null || account.group != "bank" || account.position < 0) return
        val record = page.getMessages().firstOrNull { it.key == smsKey } ?: return
        val key = SmsCaptureRules.bankKey(record.bankName) ?: return
        val ref = SmsCaptureRules.ref(account.id?.text?.takeIf { it.isNotEmpty() }, account.name) ?: return
        store.rememberAccount(SmsCaptureRules.rememberKeys(key, tailOf(record.rawText)), ref)
    }

    /** دادهٔ صفحهٔ «آموزش پیامک بانک» برای پیامک نامفهوم [id] (null یا ناموجود ⇒ فقط شمارهٔ فرستنده). */
    suspend fun sample(id: String?): SmsSampleSource {
        val item = id?.let { i -> store.suspicious().firstOrNull { it.id == i } }
        val banks = SmsCaptureRules.sampleBanks(page.getAccounts())
        val key = SmsCaptureRules.bankKey(item?.bankName)?.takeIf { k -> banks.any { it.key == k } } ?: banks.singleOrNull()?.key
        return SmsSampleSource(item, SmsCaptureRules.amountChoices(item?.body), banks, key)
    }

    /**
     * «ذخیره»: شمارهٔ فرستنده [sender] (اگر داده شد) برای بانک [bankKey]؛ با نمونه ([sampleId]) الگوی سفارشی از مبلغ [choice] و نوع
     * [type] (اول فهرست الگوها، مثل فرم «الگوهای پیامک»)، نمونه از فهرست نامفهوم‌ها بیرون و پیامک دوباره خوانده و افزوده می‌شود.
     */
    suspend fun teach(sampleId: String?, bankKey: String?, choice: SmsAmountChoice?, type: String?, sender: String?): SmsTeachResult {
        val item = sampleId?.let { i -> store.suspicious().firstOrNull { it.id == i } }
        val bank = SmsCaptureRules.sampleBanks(page.getAccounts()).firstOrNull { it.key == bankKey }
        val cleanSender = SmsCaptureRules.normalizeSender(sender)
        if (item == null) {
            if (bank == null || cleanSender.isEmpty()) return SmsTeachResult(false, SmsCaptureRules.SENDER_PICK)
            store.setSender(cleanSender, bank.catalogId)
            return SmsTeachResult(true, SmsCaptureRules.SENDER_SAVED)
        }
        if (choice == null || (type != "income" && type != "expense")) return SmsTeachResult(false, SmsCaptureRules.TEACH_PICK)
        val bankName = bank?.name ?: item.bankName
        val pattern = SmsCaptureRules.teach(item.body, bankName, choice, type, "pat-${now()}") ?: return SmsTeachResult(false, SmsCaptureRules.TEACH_FAILED)
        if (bank != null && cleanSender.isNotEmpty()) store.setSender(cleanSender, bank.catalogId)
        patterns.saveAll(listOf(pattern) + patterns.getAll())
        dismiss(item.id)
        val added = receive(item.sender, item.body, item.timestamp).added
        return SmsTeachResult(true, if (added > 0) SmsCaptureRules.TEACH_SAVED_ADDED else SmsCaptureRules.TEACH_SAVED, added)
    }

    /** نمونهٔ نامفهوم [id] کنار گذاشته می‌شود. */
    fun dismiss(id: String) {
        val list = store.suspicious()
        if (list.any { it.id == id }) store.saveSuspicious(list.filterNot { it.id == id })
    }
}
