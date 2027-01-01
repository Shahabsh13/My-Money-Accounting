package com.maymoney.app.payambank

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.NotificationEntry
import com.maymoney.app.domain.model.SettingsPageSource
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.StoredPermissions
import com.maymoney.app.domain.model.SuspiciousSms
import com.maymoney.app.domain.repository.BankSmsPageRepository
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.NotificationCenterRepository
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.repository.SmsCaptureRepository
import com.maymoney.app.domain.repository.SmsPatternRepository
import com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase
import com.maymoney.app.domain.usecase.payambank.BankSmsWriteRules
import com.maymoney.app.domain.usecase.payambank.SmsCaptureRules
import com.maymoney.app.domain.usecase.payambank.SmsCaptureUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/**
 * جریان «دریافت پیامک بانکی با برنامهٔ بسته» ([SmsCaptureUseCase]) با مخزن‌های ساختگی: **B175** ذخیره در صندوق با دیدن تکراری‌ها،
 * دسترسی‌های «پیامک‌ها»/«اعلان‌ها» (B171/B173)؛ **B176** فقط بانک حساب‌دار؛ **B177** حساب به خاطر سپرده پس از ثبت؛ **B178** اعلان و
 * فرم پیش‌پر؛ **B179** پیامک نامفهوم، آموزش نمونه و شمارهٔ فرستنده.
 */
class SmsCaptureUseCaseTest {
    private val blu = "-۱٬۲۰۰٬۰۰۰ ریال — بلو کارت **** موجودی: ۱۲۳٬۸۰۰٬۰۰۰ ریال"
    private val mellat = "بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال\nمانده: ۲۵,۸۰۰,۰۰۰ ریال"
    private val changed = "بلو\nانتقال وجه\nمقدار ۳۵۰٬۰۰۰ از حساب شما کم شد\nزمان ۱۲:۳۰"
    private val ts = 1767100000000L

    private class Inbox : BankSmsRepository {
        var items = listOf<BankSms>()
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<BankSms>) { this.items = items }
        override suspend fun count() = items.size
    }

    private class Patterns : SmsPatternRepository {
        var list = listOf<SmsPattern>()
        override suspend fun getAll() = list
        override suspend fun saveAll(patterns: List<SmsPattern>) { list = patterns }
    }

    private class Settings(var stored: StoredPermissions = StoredPermissions()) : SettingsPageRepository {
        override suspend fun getSettingsSource() = SettingsPageSource()
        override suspend fun getStoredPermissions() = stored
    }

    private class Center : NotificationCenterRepository {
        var entries = listOf<NotificationEntry>()
        override suspend fun list() = entries
        override suspend fun save(entries: List<NotificationEntry>) { this.entries = entries }
    }

    private class Store : SmsCaptureRepository {
        val memory = mutableMapOf<String, String>()
        var senders = mapOf<String, String>()
        var suspicious = listOf<SuspiciousSms>()
        override fun rememberedAccount(key: String) = memory[key]
        override fun rememberAccount(keys: Collection<String>, ref: String) { keys.forEach { memory[it] = ref } }
        override fun senders() = senders
        override fun setSender(sender: String, bankId: String) { senders = senders + (sender to bankId) }
        override fun suspicious() = suspicious
        override fun saveSuspicious(items: List<SuspiciousSms>) { suspicious = items }
        var learnedList = listOf<com.maymoney.app.domain.model.SmsLearnedAccount>()
        var ignoredState = com.maymoney.app.domain.model.SmsIgnoreState()
        override fun learned() = learnedList
        override fun saveLearned(items: List<com.maymoney.app.domain.model.SmsLearnedAccount>) { learnedList = items }
        override fun ignored() = ignoredState
        override fun saveIgnored(state: com.maymoney.app.domain.model.SmsIgnoreState) { ignoredState = state }
    }

    private class Page(private val inbox: Inbox, var accounts: List<BankSmsBankAccount>) : BankSmsPageRepository {
        override suspend fun getMessages(): List<BankSmsRecord> = inbox.items.map {
            BankSmsRecord(
                it.position, BankSmsWriteRules.key(it), it.bankName, it.rawText, it.type, it.amount?.toString(), it.balance != null,
                it.balance?.toString(), it.description, it.receivedAt, it.isRegistered == true,
            )
        }
        override suspend fun getAccounts() = accounts
    }

    private val blu1 = BankSmsBankAccount("بلوبانک - ۱۲۳۴۵۶", "bank", "بلوبانک", id = "11", active = true)
    private val blu2 = BankSmsBankAccount("بلوبانک (پس‌انداز)", "bank", "بلوبانک", id = "13", active = true)
    private val inbox = Inbox()
    private val patterns = Patterns()
    private val center = Center()
    private val store = Store()
    private val settings = Settings()
    private val page = Page(inbox, listOf(blu1, BankSmsBankAccount("صندوق", "cash", null, id = "41")))
    private var seq = 0

    private val use = SmsCaptureUseCase(
        inbox, patterns, page, settings, NotificationCenterUseCase(center), store,
        newSmsId = { "sms-new" }, newNoticeId = { "n-${++seq}" }, now = { ts }, zone = { ZoneId.of("Asia/Tehran") },
    )

    private fun account(id: String, name: String) = Account(
        sourceKey = "hesabno:accounts_v5", position = 3, id = LegacyId(id, true), group = "bank", code = "12001", name = name, picture = null,
        parentId = null, active = true, pinned = null, system = null, locked = null, initialBalance = 0, nature = null, extraJson = null,
    )

    @Test
    fun definedBankSmsIsSavedOnceAndAnnouncedB175B178() = runBlocking {
        val r = use.receive("BLUBANK", blu, ts)
        assertEquals(1, r.added)
        val notice = r.notices.single()
        assertTrue(notice.capture)
        assertFalse(notice.quiet)
        assertEquals("بلوبانک — برداشت ۱,۲۰۰,۰۰۰ ریال", notice.title)
        assertEquals("حساب: بلوبانک - ۱۲۳۴۵۶", notice.body)
        assertEquals("sms:native-sms-$ts", notice.target)
        assertEquals(listOf("native-sms-$ts"), inbox.items.map { it.id!!.text })
        assertEquals(1_200_000L, inbox.items.single().amount)
        assertEquals(listOf(notice.title), center.entries.map { it.title })
        assertEquals(notice.nativeId, center.entries.single().nativeId)
        // همان متن دوباره (مثلاً پس از «دریافت از گوشی») ⇒ تکراری، بی اعلان.
        val again = use.receive("BLUBANK", blu, ts + 5_000)
        assertEquals(0, again.added)
        assertTrue(again.notices.isEmpty())
        assertEquals(1, inbox.items.size)
    }

    @Test
    fun smsOfBanksWithoutAnAccountAndOtherSendersAreIgnoredB176() = runBlocking {
        assertEquals(0, use.receive("+98200000", mellat, ts).added)
        assertEquals(0, use.receive("+989121234567", "سلام، فردا ساعت ۱۰ جلسه داریم", ts).added)
        assertEquals(0, use.receive("+98200000", "رمز یکبار مصرف شما ۱۲۳۴۵۶ - بانک ملت", ts).added)
        assertTrue(inbox.items.isEmpty())
        assertTrue(center.entries.isEmpty())
        assertTrue(store.suspicious.isEmpty())
    }

    @Test
    fun permissionSwitchesB171B173() = runBlocking {
        settings.stored = StoredPermissions(flags = mapOf("sms" to false))
        assertEquals(0, use.receive("BLUBANK", blu, ts).added)
        settings.stored = StoredPermissions(smsRaw = "false")
        assertEquals(0, use.receive("BLUBANK", blu, ts).added)
        assertTrue(inbox.items.isEmpty())
        // «اعلان‌ها» خاموش ⇒ ذخیره، بی اعلان و بی ردیف «مرکز اعلان‌ها».
        settings.stored = StoredPermissions(flags = mapOf("notifications" to false))
        val r = use.receive("BLUBANK", blu, ts)
        assertEquals(1, r.added)
        assertTrue(r.notices.isEmpty())
        assertTrue(center.entries.isEmpty())
        assertTrue(use.receive("BLUBANK", changed, ts + 1).notices.isEmpty())
        assertEquals(1, store.suspicious.size)
    }

    @Test
    fun formIsPrefilledAndTheChosenAccountIsRememberedB177B178() = runBlocking {
        page.accounts = listOf(blu1, blu2)
        use.receive("BLUBANK", blu, ts)
        val first = use.form("sms:native-sms-$ts")!!
        assertEquals("", first.template.from)
        assertEquals("1200000", first.template.amount)
        assertEquals("expense", first.type)
        assertEquals("بلوبانک - برداشت", first.template.description)
        assertEquals("16:36:40", first.template.time)
        assertEquals("1404/10/09", first.template.date)
        assertEquals(SmsCaptureRules.NOTICE_BODY_PICK, center.entries.single().body)
        // کاربر حساب دوم را انتخاب و سند را ثبت کرد ⇒ بار بعد همان حساب.
        use.remember("native-sms-$ts", account("13", "بلوبانک (پس‌انداز)"))
        assertEquals("بلوبانک (پس‌انداز)", use.form("sms:native-sms-$ts")!!.template.from)
        val next = use.receive("BLUBANK", blu.replace("۱٬۲۰۰٬۰۰۰", "۲٬۰۰۰٬۰۰۰"), ts + 60_000)
        assertEquals("حساب: بلوبانک (پس‌انداز)", next.notices.single().body)
        // حساب غیربانکی یا ساختگی (بی جایگاه) به خاطر سپرده نمی‌شود.
        val before = store.memory.toMap()
        use.remember("native-sms-$ts", account("41", "صندوق").copy(group = "cash"))
        use.remember("native-sms-$ts", account("-999", "بلوبانک").copy(position = -1))
        assertEquals(before, store.memory)
        assertNull(use.form("sms:missing"))
    }

    @Test
    fun unparsableSmsOfADefinedBankIsKeptAndCanBeTaughtB179() = runBlocking {
        val r = use.receive("BLUBANK", changed, ts)
        assertEquals(0, r.added)
        val notice = r.notices.single()
        assertTrue(notice.quiet)
        assertEquals("پیامک بلوبانک خوانده نشد", notice.title)
        assertTrue(notice.target.startsWith(SmsCaptureRules.SAMPLE_TARGET_PREFIX))
        assertTrue(center.entries.isEmpty())
        val sample = use.sample(notice.target.removePrefix(SmsCaptureRules.SAMPLE_TARGET_PREFIX))
        assertEquals(changed, sample.item!!.body)
        assertEquals(listOf(350_000L), sample.choices.map { it.value })
        assertEquals(listOf("blu"), sample.banks.map { it.catalogId })
        // بی انتخاب مبلغ/نوع ⇒ پیام، بی نوشتن.
        assertFalse(use.teach(sample.item!!.id, sample.bankKey, null, null, "").ok)
        assertTrue(patterns.list.isEmpty())
        val taught = use.teach(sample.item!!.id, sample.bankKey, sample.choices.single(), "expense", "")
        assertTrue(taught.ok)
        assertEquals(SmsCaptureRules.TEACH_SAVED_ADDED, taught.message)
        assertEquals("مقدار", patterns.list.single().amountPrefix)
        assertTrue(store.suspicious.isEmpty())
        assertEquals(350_000L, inbox.items.single().amount)
        // پیامک بعدی با همان قالب مستقیم پذیرفته می‌شود.
        val later = use.receive("BLUBANK", changed.replace("۳۵۰٬۰۰۰", "۴۲۰٬۰۰۰"), ts + 60_000)
        assertEquals(1, later.added)
        assertEquals("بلوبانک — برداشت ۴۲۰,۰۰۰ ریال", later.notices.single().title)
    }

    @Test
    fun senderNumberMakesUnknownSendersBelongToTheBankB179() = runBlocking {
        val text = "مقدار ۳۵۰,۰۰۰ ریال برداشت شد\nموجودی ۹۰۰,۰۰۰ ریال"
        assertEquals(0, use.receive("+98 9000 1111", text, ts).added)
        assertFalse(use.teach(null, null, null, null, "+98 9000 1111").ok)
        val saved = use.teach(null, SmsCaptureRules.bankKey("بلوبانک"), null, null, "+98 9000 1111")
        assertTrue(saved.ok)
        assertEquals(SmsCaptureRules.SENDER_SAVED, saved.message)
        assertEquals(mapOf("+9890001111" to "blu"), store.senders)
        val r = use.receive("+98 9000 1111", text, ts)
        assertEquals(1, r.added)
        assertEquals("بلوبانک", inbox.items.single().bankName)
    }

    @Test
    fun dismissedSampleIsForgotten() = runBlocking {
        use.receive("BLUBANK", changed, ts)
        val id = store.suspicious.single().id
        use.dismiss(id)
        assertTrue(store.suspicious.isEmpty())
        assertNull(use.sample(id).item)
    }

    /** N29/B215: بانک چندحسابی ⇒ «کدوم حساب؟» با پسوند؛ پس از آموختن، اعلان و فرم حساب را دارند؛ نادیده ⇒ نه ذخیره نه اعلان. */
    @Test
    fun multiAccountBankAsksLearnsAndIgnoresN29() = runBlocking {
        val m1 = BankSmsBankAccount("ملی شهاب", "bank", "بانک ملی ایران", id = "m1", active = true)
        val m2 = BankSmsBankAccount("ملی حقوق", "bank", "بانک ملی ایران", id = "m2", active = true)
        page.accounts = listOf(m1, m2, blu1)
        val melli = "بانك ملي ايران\nبرداشت:500,000-\nحساب:45004\nمانده:23,488,359\n0705-20:46"
        val r = use.receive("BMI", melli, ts)
        assertEquals(1, r.added)
        assertEquals(SmsCaptureRules.NOTICE_BODY_PICK, r.notices.single().body)
        val (record, match) = use.notificationMatch("sms:native-sms-$ts")!!
        match as com.maymoney.app.domain.model.SmsAccountMatch.Ambiguous
        assertEquals("45004", match.suffix)
        assertEquals(listOf("ملی شهاب", "ملی حقوق"), match.candidates.map { it.name })
        assertEquals("", use.form("sms:native-sms-$ts")!!.template.from)
        // برگه: «ملی حقوق» + «پیامک‌های بعدی با …45004 هم همین حساب».
        val chosen = use.prefill(record, m2)
        assertEquals("ملی حقوق", chosen.template.from)
        assertEquals("m2", chosen.template.fromId)
        use.learn(match.bankKey, "45004", m2)
        assertEquals("ملی حقوق", use.form("sms:native-sms-$ts")!!.template.from)
        val cards = use.matches(page.getMessages(), page.accounts)
        assertTrue((cards["native-sms-$ts"] as com.maymoney.app.domain.model.SmsAccountMatch.Resolved).learned)
        val next = use.receive("BMI", melli.replace("500,000", "700,000"), ts + 60_000)
        assertEquals("حساب: ملی حقوق", next.notices.single().body)
        val settingsRow = use.bankSettings().first { it.bankKey == match.bankKey }
        assertEquals(listOf("45004" to "ملی حقوق"), settingsRow.learned)
        assertTrue(settingsRow.senders.contains("BMI"))
        // نادیده گرفتن پسوند ⇒ پیامک تازهٔ همان پسوند ذخیره و اعلان نمی‌شود؛ صندوق آن‌ها را «Ignored» می‌بیند.
        use.setSuffixIgnored(match.bankKey, "45004", true)
        assertEquals(0, use.receive("BMI", melli.replace("500,000", "900,000"), ts + 120_000).added)
        assertEquals(com.maymoney.app.domain.model.SmsAccountMatch.Ignored, use.matches(page.getMessages(), page.accounts)["native-sms-$ts"])
        use.setSuffixIgnored(match.bankKey, "45004", false)
        use.setBankIgnored(match.bankKey, true)
        assertEquals(0, use.receive("BMI", melli.replace("حساب:45004", "حساب:10000"), ts + 180_000).added)
        use.forget(match.bankKey, "45004")
        assertTrue(store.learnedList.isEmpty())
    }

    /** B218: نام بانک پیش از کار صندوق فقط برای پیامک بانک حساب‌دار، نه نادیده، با «اعلان‌ها»ی روشن (پایهٔ اعلان ساده). */
    @Test
    fun onRecognizedOnlyForAnnounceableBankSmsB218() = runBlocking {
        val seen = mutableListOf<String>()
        val r = use.receive("BLUBANK", blu, ts) { seen += it }
        assertEquals(listOf("بلوبانک"), seen)
        assertEquals(1, r.notices.size)
        // بانک بی حساب، پیامک غیربانکی و رمز یکبار مصرف ⇒ هرگز.
        use.receive("+98200000", mellat, ts) { seen += it }
        use.receive("+989121234567", "سلام، فردا ساعت ۱۰ جلسه داریم", ts) { seen += it }
        assertEquals(1, seen.size)
        // «اعلان‌ها» خاموش ⇒ هیچ (اعلان ساده هم نه).
        settings.stored = StoredPermissions(flags = mapOf("notifications" to false))
        use.receive("BLUBANK", blu.replace("۱٬۲۰۰", "۱٬۳۰۰"), ts + 1) { seen += it }
        assertEquals(1, seen.size)
        // بانک نادیده ⇒ هیچ.
        settings.stored = StoredPermissions()
        use.setBankIgnored(SmsCaptureRules.bankKey("بلوبانک")!!, true)
        use.receive("BLUBANK", blu.replace("۱٬۲۰۰", "۱٬۴۰۰"), ts + 2) { seen += it }
        assertEquals(1, seen.size)
    }

    /** N31: «آخرین پیامک پیدا‌شده» هر بانک (صندوق گوشی، تازه‌ترین)، فرستندهٔ متن چسبانده و «افزودن شماره». */
    @Test
    fun latestSmsPerBankSenderLookupAndAddSenderN31() = runBlocking {
        val device = listOf(
            com.maymoney.app.domain.model.DeviceSms("native-sms-1", "BLUBANK", blu, ts - 60_000),
            com.maymoney.app.domain.model.DeviceSms("native-sms-2", "BLUBANK", blu.replace("۱٬۲۰۰", "۲٬۵۰۰"), ts),
            com.maymoney.app.domain.model.DeviceSms("native-sms-3", "+98912", "سلام، فردا ساعت ۱۰ جلسه داریم", ts + 1),
        )
        val withDevice = SmsCaptureUseCase(
            inbox, patterns, page, settings, NotificationCenterUseCase(center), store,
            newSmsId = { "sms-new" }, newNoticeId = { "n-${++seq}" }, now = { ts }, zone = { ZoneId.of("Asia/Tehran") },
            deviceInbox = { device },
        )
        val b = withDevice.bankSettings().single { it.name == "بلوبانک" }
        assertEquals("blu", b.catalogId)
        assertEquals("BLUBANK", b.latest!!.sender)
        assertEquals(ts, b.latest!!.timestamp)
        assertTrue(b.latest!!.body.contains("۲٬۵۰۰"))
        // N31 (اصلاح ۲۰۲۷-۰۱-۰۱): نمونهٔ بلوبانک با الگوهای کنونی خوانده می‌شود ⇒ «ساخت الگو از این نمونه» پنهان.
        assertTrue(b.latest!!.recognized)
        assertFalse(SmsCaptureRules.recognized("سلام، فردا ساعت ۱۰ جلسه داریم", "+98912", emptyList(), com.maymoney.app.domain.usecase.payambank.SmsBankCatalog.banks))
        assertFalse(SmsCaptureRules.recognized("  ", "BLUBANK", emptyList(), com.maymoney.app.domain.usecase.payambank.SmsBankCatalog.banks))
        assertEquals("BLUBANK", withDevice.senderOf(" " + blu + "\n"))
        assertNull(withDevice.senderOf("متن دیگر"))
        // «افزودن شماره»: در همان تنظیم‌های فرستندهٔ کاربر؛ بانک بی کتابخانه یا شمارهٔ خالی ⇒ نه.
        assertTrue(withDevice.addSender(SmsCaptureRules.bankKey("بلوبانک")!!, " +98 3000 0606 "))
        assertEquals("blu", store.senders["+9830000606"])
        assertFalse(withDevice.addSender(SmsCaptureRules.bankKey("بلوبانک")!!, "  "))
        assertTrue(withDevice.bankSettings().single { it.name == "بلوبانک" }.senders.contains("+9830000606"))
        // بی صندوق گوشی ⇒ از صندوق پیامبانک (بی فرستنده).
        use.receive("BLUBANK", blu, ts)
        val fromInbox = use.bankSettings().single { it.name == "بلوبانک" }.latest!!
        assertNull(fromInbox.sender)
        assertEquals(ts, fromInbox.timestamp)
        assertEquals("۱۴۰۴/۱۰/۰۹ · ۱۶:۳۶", SmsCaptureRules.latestLabel(ts, null, ZoneId.of("Asia/Tehran")))
    }

    @Test
    fun b233ReceiveSaysWhyNoNotificationAndBuildsTheQuickProfile() = runBlocking {
        val notBank = use.receive("+98912", "سلام، فردا ساعت ۸ می‌بینمت", ts)
        assertEquals(com.maymoney.app.domain.model.SmsSkipReason.NOT_BANK, notBank.skip)
        val noAccount = use.receive("+98700", mellat, ts)
        assertEquals(com.maymoney.app.domain.model.SmsSkipReason.NO_ACCOUNT, noAccount.skip)
        assertEquals("بانک ملت", noAccount.bank)
        val ok = use.receive("BLUBANK", blu, ts)
        assertEquals(null, ok.skip)
        assertTrue(ok.parsed)
        val again = use.receive("BLUBANK", blu, ts)
        assertEquals(com.maymoney.app.domain.model.SmsSkipReason.DUPLICATE_INBOX, again.skip)

        store.ignoredState = com.maymoney.app.domain.model.SmsIgnoreState(banks = setOf(SmsCaptureRules.bankKey("بلوبانک")!!))
        store.senders = mapOf("B.QMEHRIRAN" to "mehr")
        val p = use.quickProfile(7L)
        assertEquals(setOf(SmsCaptureRules.bankKey("بلوبانک")!!), p.banks)
        assertEquals(store.ignoredState.banks, p.ignoredBanks)
        assertEquals(mapOf("B.QMEHRIRAN" to "mehr"), p.senders)
        assertTrue(p.smsOn)
        assertTrue(p.notificationsOn)
        assertEquals(7L, p.savedAt)
    }
}
