package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.SmsAccountMatch
import com.maymoney.app.domain.model.SmsBankSettings
import com.maymoney.app.domain.model.SmsLearnedAccount
import com.maymoney.app.domain.model.BankSmsRegistration
import com.maymoney.app.domain.model.DeviceSms
import com.maymoney.app.domain.model.SmsAmountChoice
import com.maymoney.app.domain.model.SmsFetch
import com.maymoney.app.domain.model.SmsNotice
import com.maymoney.app.domain.model.SmsSampleSource
import com.maymoney.app.domain.model.SmsSkipReason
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
    /** N31: صندوق پیامک گوشی (بی `READ_SMS` خالی) برای «آخرین پیامک پیدا‌شده» و فرستندهٔ متن چسبانده؛ null ⇒ فقط صندوق پیامبانک. */
    private val deviceInbox: (suspend () -> List<com.maymoney.app.domain.model.DeviceSms>)? = null,
) {
    /** «پیامک‌ها» در «مدیریت دسترسی‌ها» خاموش نیست (B171). */
    suspend fun settingOn(): Boolean {
        val s = settings.getStoredPermissions()
        return s.flags["sms"] != false && s.smsRaw != "false"
    }

    private suspend fun notificationsOn(): Boolean = settings.getStoredPermissions().flags["notifications"] != false

    private fun banks() = SmsBankCatalog.withSenders(store.senders())

    /** N31: کتابخانهٔ بانک‌ها با شماره‌فرستنده‌هایی که کاربر گذاشته (تشخیص خودکار فرم الگو). */
    fun bankProfiles(): List<com.maymoney.app.domain.model.SmsBankProfile> = banks()

    private suspend fun device(): List<com.maymoney.app.domain.model.DeviceSms> =
        deviceInbox?.let { runCatching { it() }.getOrNull() }.orEmpty()

    /** N31: فرستندهٔ همین متن در صندوق گوشی (یا پیامک‌های نامفهوم)؛ نبود ⇒ null. */
    suspend fun senderOf(text: String): String? {
        val body = BankSmsParser.normalize(text)
        if (body.isEmpty()) return null
        device().firstOrNull { BankSmsParser.normalize(it.body) == body }?.address?.takeIf { it.isNotBlank() }?.let { return it }
        return store.suspicious().firstOrNull { BankSmsParser.normalize(it.body) == body }?.sender?.takeIf { it.isNotBlank() }
    }

    /**
     * N31: «افزودن شماره» برای بانک [bankKey]: شمارهٔ فرستنده (بی فاصله) در همان تنظیم‌های همین دستگاه (`sms_capture_senders`)؛ پیامک‌های آن
     * شماره هم به همین بانک نسبت داده می‌شود. false ⇒ شماره یا بانک نامعتبر.
     */
    fun addSender(bankKey: String, sender: String): Boolean {
        val clean = sender.trim().replace(Regex("[\\s\u200C]+"), "")
        if (clean.isEmpty() || clean.length > 24) return false
        val profile = SmsBankCatalog.banks.firstOrNull { SmsCaptureRules.bankKey(it.name) == bankKey } ?: return false
        store.setSender(clean, profile.id)
        return true
    }

    /** N31: آخرین پیامک پیدا‌شدهٔ هر بانک (کلید بانک ⇒ پیامک). */
    private suspend fun latestByBank(catalog: List<com.maymoney.app.domain.model.SmsBankProfile>): Map<String, com.maymoney.app.domain.model.SmsLatest> {
        val out = mutableMapOf<String, com.maymoney.app.domain.model.SmsLatest>()
        fun offer(key: String?, item: com.maymoney.app.domain.model.SmsLatest) {
            if (key == null) return
            val old = out[key]
            if (old == null || (old.timestamp ?: Long.MIN_VALUE) < (item.timestamp ?: Long.MIN_VALUE)) out[key] = item
        }
        for (sms in device()) {
            val body = sms.body ?: continue
            if (!SmsCaptureRules.looksLikeTransaction(body) || BankSmsParser.isOtp(body)) continue
            val bank = BankSmsParser.identify(body, sms.address, catalog) ?: continue
            offer(SmsCaptureRules.bankKey(bank.name), com.maymoney.app.domain.model.SmsLatest(sms.address, sms.date?.takeIf { it > 0 }, null, body))
        }
        for (s in store.suspicious()) offer(SmsCaptureRules.bankKey(s.bankName), com.maymoney.app.domain.model.SmsLatest(s.sender, s.timestamp, null, s.body))
        // صندوق پیامبانک (تازه‌ترین اول) فقط برای بانکی که از گوشی چیزی ندارد.
        for (r in page.getMessages()) {
            val key = SmsCaptureRules.bankKey(r.bankName) ?: continue
            val body = r.rawText?.takeIf { it.isNotBlank() } ?: continue
            if (key !in out) out[key] = com.maymoney.app.domain.model.SmsLatest(null, SmsCaptureRules.receivedMillis(r.key), r.receivedAt, body)
        }
        return out
    }

    private suspend fun visiblePatterns() = BankSmsWriteRules.visiblePatterns(patterns.getAll())

    /**
     * پیامک رسیده (گیرندهٔ manifest یا خواندن دوره‌ای صندوق B219/B220). اعلان‌ها را میزبان می‌فرستد ([SmsNotice.capture]/[SmsNotice.quiet]).
     * B218: [onRecognized] (اختیاری) با نام بانک صدا زده می‌شود به محض این‌که پیامک از بانک حساب‌دار کاربر، نه «نادیده»، تراکنش‌مانند و با
     * «اعلان‌ها»ی روشن تشخیص داده شد — پیش از کار سنگین صندوق؛ گیرنده اگر کار در مهلت تمام نشد با آن اعلان ساده می‌دهد.
     */
    suspend fun receive(sender: String?, body: String, timestamp: Long, onRecognized: (suspend (String) -> Unit)? = null): SmsFetch {
        if (body.isBlank()) return SmsFetch(null, skip = SmsSkipReason.NOT_BANK)
        if (!settingOn()) return SmsFetch(null, skip = SmsSkipReason.SETTING_OFF)
        val banks = banks()
        val visible = visiblePatterns()
        val parsed = BankSmsParser.analyze(body, visible, sender, banks)
        val identified = BankSmsParser.identify(body, sender, banks)
        val bankName = parsed?.bankName?.takeIf { SmsCaptureRules.bankKey(it) != null } ?: identified?.name
        val amountOk = parsed != null && parsed.amount != 0L
        val key = SmsCaptureRules.bankKey(bankName) ?: return SmsFetch(null, skip = SmsSkipReason.NOT_BANK, parsed = amountOk)
        val accounts = page.getAccounts()
        if (SmsCaptureRules.definedAccounts(key, accounts).isEmpty()) return SmsFetch(null, skip = SmsSkipReason.NO_ACCOUNT, parsed = amountOk, bank = bankName)
        val ts = if (timestamp > 0) timestamp else now()
        // N29: پیامک بانک یا پسوند نادیده ⇒ نه ذخیره، نه اعلان.
        if (SmsAccountLearning.isIgnored(key, SmsAccountLearning.suffix(body, parsed), store.ignored())) {
            return SmsFetch(null, skip = SmsSkipReason.IGNORED, parsed = amountOk, bank = bankName)
        }
        if ((parsed == null || parsed.amount == 0L) && !SmsCaptureRules.looksLikeTransaction(body)) {
            return SmsFetch(null, skip = SmsSkipReason.NOT_TRANSACTION, bank = bankName)
        }
        if (onRecognized != null && notificationsOn()) onRecognized(bankName.orEmpty())
        if (parsed == null || parsed.amount == 0L) {
            return suspicious(sender.orEmpty(), body, ts, bankName.orEmpty())
        }
        val item = DeviceSms(BankSmsIngestRules.receivedId(ts), sender.orEmpty(), body, ts)
        val result = BankSmsInboxLock.mutex.withLock {
            BankSmsIngestRules.ingest(inbox.getAll(), listOf(item), visible, zone(), banks, newSmsId).also { r -> r.inbox?.let { inbox.replaceAll(it) } }
        }
        val sms = result.added.firstOrNull() ?: return SmsFetch(null, skip = SmsSkipReason.DUPLICATE_INBOX, parsed = true, bank = bankName)
        if (!notificationsOn()) return SmsFetch(null, added = 1, skip = SmsSkipReason.NOTIFICATIONS_OFF, parsed = true, bank = bankName)
        val smsKey = BankSmsWriteRules.key(sms)
        // N29: حساب آموخته‌شده/یکتا در متن اعلان؛ چندحسابی بی آموخته ⇒ «حساب را یک بار انتخاب کنید».
        val account = (matchParsed(sms.bankName, body, parsed, accounts) as? SmsAccountMatch.Resolved)?.account
        val notice = SmsNotice(
            title = SmsCaptureRules.noticeTitle(sms.bankName, sms.type, sms.amount),
            body = SmsCaptureRules.noticeBody(account),
            target = BankSmsIngestRules.noticeTarget(smsKey),
            smsId = smsKey,
            nativeId = newNoticeId(),
            capture = true,
        )
        center.add(notice.title, notice.body, notice.target, now(), notice.nativeId)
        return SmsFetch(null, notices = listOf(notice), added = 1, parsed = true, bank = bankName)
    }

    /**
     * B233: خلاصهٔ کوچک تنظیم‌های پیامک برای «اعلان اول» گیرنده (فایل بیرون از Room): «پیامک‌ها»/«اعلان‌ها»، بانک‌های حساب‌دار، «نادیده»ها
     * و شماره‌فرستنده‌ها — همان داده‌هایی که [receive] پیش از اعلان می‌خواند.
     */
    suspend fun quickProfile(savedAt: Long = now()): com.maymoney.app.domain.model.SmsQuickProfile {
        val accounts = page.getAccounts()
        val keys = accounts.filter { it.group == "bank" && it.active != false }.mapNotNull { SmsCaptureRules.bankKey(it.bankName ?: it.name) }.toSet()
        val ignored = store.ignored()
        return com.maymoney.app.domain.model.SmsQuickProfile(
            smsOn = settingOn(),
            notificationsOn = notificationsOn(),
            banks = keys.filter { SmsCaptureRules.definedAccounts(it, accounts).isNotEmpty() }.toSet(),
            ignoredBanks = ignored.banks,
            ignoredSuffixes = ignored.suffixes,
            senders = store.senders(),
            savedAt = savedAt,
        )
    }

    private suspend fun suspicious(sender: String, body: String, ts: Long, bankName: String): SmsFetch {
        val item = SuspiciousSms("sus-$ts", sender, body, ts, bankName)
        store.saveSuspicious((listOf(item) + store.suspicious().filter { it.body != body && it.id != item.id }).take(SmsCaptureRules.SUSPICIOUS_MAX))
        if (!notificationsOn()) return SmsFetch(null, skip = SmsSkipReason.NOTIFICATIONS_OFF, bank = bankName)
        val notice = SmsNotice(
            SmsCaptureRules.suspiciousTitle(bankName), SmsCaptureRules.SUSPICIOUS_BODY, SmsCaptureRules.sampleTarget(item.id), item.id, newNoticeId(),
            quiet = true,
        )
        return SmsFetch(null, notices = listOf(notice), bank = bankName)
    }

    /**
     * B178: فرم پیش‌پر پیامک مقصد `sms:<id>` (لمس اعلان یا ردیف «مرکز اعلان‌ها»)؛ پیامک نبود ⇒ null. B215: حساب همان تطبیق N29
     * ([matchRecord]) است؛ چندحسابی بی آموخته ⇒ ردیف دوم خالی (صفحه پیش از فرم برگهٔ «کدوم حساب؟» را نشان می‌دهد، [notificationMatch]).
     */
    suspend fun form(target: String): BankSmsRegistration.Open? {
        val record = BankSmsIngestRules.findForNotification(page.getMessages(), target) ?: return null
        val account = (matchRecord(record, page.getAccounts()) as? SmsAccountMatch.Resolved)?.account
        return SmsCaptureRules.prefill(record, account, zone())
    }

    /** B215: پیامک مقصد [target] و تطبیق حسابش (برای برگهٔ «کدوم حساب؟» پیش از فرم)؛ پیامک نبود ⇒ null. */
    suspend fun notificationMatch(target: String): Pair<BankSmsRecord, SmsAccountMatch>? {
        val record = BankSmsIngestRules.findForNotification(page.getMessages(), target) ?: return null
        return record to matchRecord(record, page.getAccounts())
    }

    /** فرم پیش‌پر پیامک [record] با حساب انتخاب‌شده [account] (برگهٔ «کدوم حساب؟»). */
    fun prefill(record: BankSmsRecord, account: BankSmsBankAccount?): BankSmsRegistration.Open = SmsCaptureRules.prefill(record, account, zone())

    // ── N29: یادگیری حساب پیامک ───────────────────────────────────────────────────────────────────────────────────────────

    private fun matchParsed(bankName: String?, raw: String?, parsed: com.maymoney.app.domain.model.ParsedSms?, accounts: List<BankSmsBankAccount>): SmsAccountMatch =
        SmsAccountLearning.match(
            bankName, SmsAccountLearning.suffix(raw, parsed), parsed?.let { SmsCaptureRules.tail(it.cardNumber, it.accountNumber) },
            accounts, store.learned(), store.ignored(), store::rememberedAccount,
        )

    private suspend fun parse(raw: String?) =
        raw?.takeIf { it.isNotEmpty() }?.let { BankSmsParser.analyze(it, visiblePatterns(), null, banks()) }

    /** تطبیق حساب یک پیامک صندوق. */
    suspend fun matchRecord(record: BankSmsRecord, accounts: List<BankSmsBankAccount>): SmsAccountMatch =
        matchParsed(record.bankName, record.rawText, parse(record.rawText), accounts)

    /** تطبیق همهٔ پیامک‌های صندوق (کلید پیامک ⇒ تطبیق) برای کارت‌ها؛ پردازش هر متن یک بار. */
    suspend fun matches(messages: List<BankSmsRecord>, accounts: List<BankSmsBankAccount>): Map<String, SmsAccountMatch> {
        val visible = visiblePatterns()
        val banks = banks()
        val learned = store.learned()
        val ignored = store.ignored()
        return messages.associate { r ->
            val parsed = r.rawText?.takeIf { it.isNotEmpty() }?.let { BankSmsParser.analyze(it, visible, null, banks) }
            r.key to SmsAccountLearning.match(
                r.bankName, SmsAccountLearning.suffix(r.rawText, parsed), parsed?.let { SmsCaptureRules.tail(it.cardNumber, it.accountNumber) },
                accounts, learned, ignored, store::rememberedAccount,
            )
        }
    }

    /** «پیامک‌های بعدی با …پسوند هم همین حساب». */
    fun learn(bankKey: String, suffix: String, account: BankSmsBankAccount) {
        val ref = SmsCaptureRules.ref(account.id, account.name) ?: return
        store.saveLearned(SmsAccountLearning.learn(store.learned(), SmsLearnedAccount(bankKey, suffix, ref)))
    }

    /** حذف آموختهٔ «بانک#پسوند» (دکمهٔ حذف در زبانهٔ الگوها). */
    fun forget(bankKey: String, suffix: String) {
        val list = store.learned()
        if (list.any { it.bankKey == bankKey && it.suffix == suffix }) store.saveLearned(list.filterNot { it.bankKey == bankKey && it.suffix == suffix })
    }

    /** «نادیده گرفتن پیامک‌های …پسوند» / برگرداندن. */
    fun setSuffixIgnored(bankKey: String, suffix: String, ignored: Boolean) {
        val s = store.ignored()
        val k = SmsAccountLearning.ignoreKey(bankKey, suffix)
        store.saveIgnored(s.copy(suffixes = if (ignored) s.suffixes + k else s.suffixes - k))
    }

    /** «نادیده گرفتن همه پیامک‌های این بانک» / برگرداندن. */
    fun setBankIgnored(bankKey: String, ignored: Boolean) {
        val s = store.ignored()
        store.saveIgnored(s.copy(banks = if (ignored) s.banks + bankKey else s.banks - bankKey))
    }

    /**
     * بخش «بانک‌های شناخته‌شده» زبانهٔ «الگوهای پیامک»: بانک‌های کتابخانه که کاربر حساب بانکی‌شان را دارد (و هر بانک نادیده/آموخته‌ای)،
     * با شماره‌های فرستنده، پسوندهای آموخته‌شده (نام حساب) و نادیده‌ها.
     */
    suspend fun bankSettings(): List<SmsBankSettings> {
        val accounts = page.getAccounts()
        val learned = store.learned()
        val ignored = store.ignored()
        val catalog = banks()
        val ignoredSuffixBanks = ignored.suffixes.map { it.substringBefore('#') }.toSet()
        val keys = (SmsCaptureRules.sampleBanks(accounts, catalog).map { it.key } + learned.map { it.bankKey } + ignored.banks + ignoredSuffixBanks).distinct()
        val latest = latestByBank(catalog)
        val visible = visiblePatterns()
        return keys.mapNotNull { key ->
            val profile = catalog.firstOrNull { SmsCaptureRules.bankKey(it.name) == key } ?: return@mapNotNull null
            SmsBankSettings(
                bankKey = key,
                name = profile.name,
                logoKey = SmsBankLogos.BY_ID[profile.id],
                senders = profile.senders,
                learned = learned.filter { it.bankKey == key }.map { l -> l.suffix to (SmsCaptureRules.findRef(l.ref, accounts)?.name ?: "—") },
                ignoredSuffixes = ignored.suffixes.filter { it.substringBefore('#') == key }.map { it.substringAfter('#') },
                ignored = key in ignored.banks,
                accountCount = SmsCaptureRules.definedAccounts(key, accounts).size,
                catalogId = profile.id,
                // N31 (اصلاح تأییدشدهٔ مالک ۲۰۲۷-۰۱-۰۱): «ساخت الگو از این نمونه» فقط وقتی الگوهای کنونی این نمونه را نمی‌خوانند.
                latest = latest[key]?.let { l -> l.copy(recognized = SmsCaptureRules.recognized(l.body, l.sender, visible, catalog)) },
            )
        }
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
        // N29: در بانک چندحسابی چهار رقم آخر دیگر بی‌صدا به خاطر سپرده نمی‌شود (کاربر در برگهٔ «کدوم حساب؟» خودش می‌آموزد).
        val single = SmsCaptureRules.definedAccounts(key, page.getAccounts()).size <= 1
        store.rememberAccount(SmsCaptureRules.rememberKeys(key, if (single) tailOf(record.rawText) else null), ref)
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
