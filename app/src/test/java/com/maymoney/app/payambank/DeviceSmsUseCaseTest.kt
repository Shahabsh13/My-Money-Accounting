package com.maymoney.app.payambank

import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.DeviceSms
import com.maymoney.app.domain.model.NotificationEntry
import com.maymoney.app.domain.model.SettingsPageSource
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.StoredPermissions
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.DeviceSmsRepository
import com.maymoney.app.domain.repository.NotificationCenterRepository
import com.maymoney.app.domain.repository.PermissionsWriteRepository
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.repository.SmsPatternRepository
import com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase
import com.maymoney.app.domain.usecase.payambank.BankSmsIngestRules
import com.maymoney.app.domain.usecase.payambank.DeviceSmsUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/**
 * جریان «پیامک گوشی» ([DeviceSmsUseCase]) با مخزن‌های ساختگی: «دریافت از گوشی» (پیام‌های `__hesabnoSyncDeviceBankSms`)، پاسخ پنجرهٔ
 * مجوز (کد ۱۰۰۳)، دریافت زنده، ردیف «مرکز اعلان‌ها» و اصلاح‌های فقط Native: **B171** (دسترسی خاموش ⇒ هیچ خواندن)، **B172** (پنجرهٔ
 * مجوز هر دو مجوز را می‌خواهد ⇒ `requestPermission` و نوشتن `{sms, smsGranted}` از هر دو)، **B173** (اعلان‌های خاموش ⇒ بی اعلان).
 */
class DeviceSmsUseCaseTest {
    private val melli = "بانک ملی ایران\nواریز به حساب: ۶۰۳۷\nمبلغ: ۶۵,۰۰۰,۰۰۰ ریال\nمانده: ۸۴,۰۰۰,۰۰۰ ریال"
    private val mellat = "بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال\nمانده: ۲۵,۸۰۰,۰۰۰ ریال"

    private class Inbox : BankSmsRepository {
        var items = listOf<BankSms>()
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<BankSms>) { this.items = items }
        override suspend fun count() = items.size
    }

    private class Patterns : SmsPatternRepository {
        override suspend fun getAll() = emptyList<SmsPattern>()
        override suspend fun saveAll(patterns: List<SmsPattern>) = Unit
    }

    private class Device(var read: Boolean, var receive: Boolean, var rows: List<DeviceSms> = emptyList()) : DeviceSmsRepository {
        var limit = -1
        override fun canRead() = read
        override fun canReceive() = receive
        override suspend fun inbox(limit: Int, accept: (String?) -> Boolean): List<DeviceSms> {
            this.limit = limit
            return if (read) rows.filter { accept(it.body) }.take(limit) else emptyList()
        }
    }

    private class Settings(var stored: StoredPermissions = StoredPermissions()) : SettingsPageRepository, PermissionsWriteRepository {
        val patches = mutableListOf<List<Pair<String, Boolean>>>()
        override suspend fun getSettingsSource() = SettingsPageSource()
        override suspend fun getStoredPermissions() = stored
        override suspend fun apply(patch: List<Pair<String, Boolean>>) {
            patches += patch
            stored = stored.copy(flags = stored.flags + patch)
        }
        override suspend fun reset() = Unit
    }

    private class Center : NotificationCenterRepository {
        var entries = listOf<NotificationEntry>()
        override suspend fun list() = entries
        override suspend fun save(entries: List<NotificationEntry>) { this.entries = entries }
    }

    private val inbox = Inbox()
    private val center = Center()
    private var seq = 0

    private fun use(device: Device, settings: Settings) = DeviceSmsUseCase(
        inbox, Patterns(), device, settings, settings, NotificationCenterUseCase(center),
        newSmsId = { "sms-new" }, newNoticeId = { "n-${++seq}" }, now = { 1767100000000L }, zone = { ZoneId.of("Asia/Tehran") },
    )

    private fun row(id: String, body: String) = DeviceSms(id, "", body, 1767100000000L)

    @Test
    fun fetchReadsTheInboxAddsAndAnnounces() = runBlocking {
        val device = Device(read = true, receive = true, rows = listOf(row("native-sms-2", melli), row("native-sms-1", "سلام دوست من ۱۲"), row("native-sms-0", mellat)))
        val r = use(device, Settings()).fetchFromPhone()
        assertEquals(BankSmsIngestRules.DEVICE_LIMIT, device.limit)
        assertEquals("۲ پیامک بانکی جدید از گوشی دریافت شد ✓", r.toast)
        assertEquals(listOf("native-sms-2", "native-sms-0"), inbox.items.map { it.id!!.text })
        assertEquals(listOf("۱۴۰۴/۱۰/۹", "۱۴۰۴/۱۰/۹"), inbox.items.map { it.receivedAt })
        assertEquals(listOf("sms:native-sms-2", "sms:native-sms-0"), r.notices.map { it.target })
        assertEquals(setOf("بانک ملی ایران", "بانک ملت"), center.entries.map { it.body }.toSet())
        assertEquals(r.notices.map { it.nativeId }.toSet(), center.entries.mapNotNull { it.nativeId }.toSet())
        // دوباره: همه پیش‌تر دریافت شده‌اند، بی اعلان تازه.
        val again = use(device, Settings()).fetchFromPhone()
        assertEquals(BankSmsIngestRules.TOAST_ALL_RECEIVED, again.toast)
        assertTrue(again.notices.isEmpty())
        device.rows = emptyList()
        assertEquals(BankSmsIngestRules.TOAST_NONE_ON_PHONE, use(device, Settings()).fetchFromPhone().toast)
    }

    @Test
    fun withoutReadPermissionTheDialogIsRequestedForBothPermissionsB172() = runBlocking {
        val device = Device(read = false, receive = false, rows = listOf(row("native-sms-2", melli)))
        val settings = Settings(StoredPermissions(flags = mapOf("sms" to false)))
        val use = use(device, settings)
        val r = use.fetchFromPhone()
        assertTrue(r.requestPermission)
        assertEquals(BankSmsIngestRules.TOAST_ASK_PERMISSION, r.toast)
        assertTrue(inbox.items.isEmpty())
        device.read = true
        device.receive = true
        val done = use.permissionResult()
        assertEquals(listOf("sms" to true, "smsGranted" to true), settings.patches.single())
        assertEquals("۱ پیامک بانکی جدید از گوشی دریافت شد ✓", done.toast)
        assertEquals(1, inbox.items.size)
        assertTrue(use.canReceiveLive())
    }

    @Test
    fun permissionResultTextsForPartialAndDenied() = runBlocking {
        val device = Device(read = false, receive = true)
        val settings = Settings()
        assertEquals(BankSmsIngestRules.TOAST_PARTIAL, use(device, settings).permissionResult().toast)
        assertEquals(listOf("sms" to false, "smsGranted" to false), settings.patches.last())
        device.receive = false
        assertEquals(BankSmsIngestRules.TOAST_DENIED, use(device, settings).permissionResult().toast)
        device.read = true
        assertEquals(BankSmsIngestRules.TOAST_NONE_IN_INBOX, use(device, Settings()).permissionResult().toast)
    }

    @Test
    fun switchedOffSmsAccessReadsNothingB171() = runBlocking {
        val device = Device(read = true, receive = true, rows = listOf(row("native-sms-2", melli)))
        for (stored in listOf(StoredPermissions(flags = mapOf("sms" to false)), StoredPermissions(smsRaw = "false"))) {
            val use = use(device, Settings(stored))
            assertEquals(BankSmsIngestRules.TOAST_SETTING_OFF, use.fetchFromPhone().toast)
            assertNull(use.importAfterGrant().toast)
            assertEquals(0, use.received("+98", melli, 1767100000000L).added)
            assertFalse(use.settingOn())
        }
        assertTrue(inbox.items.isEmpty())
        assertEquals(1, use(device, Settings()).importAfterGrant().added)
    }

    @Test
    fun switchedOffNotificationsAddButDoNotAnnounceB173() = runBlocking {
        val device = Device(read = true, receive = true, rows = listOf(row("native-sms-2", melli)))
        val r = use(device, Settings(StoredPermissions(flags = mapOf("notifications" to false)))).fetchFromPhone()
        assertEquals(1, r.added)
        assertTrue(r.notices.isEmpty())
        assertTrue(center.entries.isEmpty())
    }

    @Test
    fun liveSmsUsesTheTimestampIdFilterAndSessionDeduplication() = runBlocking {
        val use = use(Device(read = true, receive = true), Settings())
        assertEquals(0, use.received("+98", "کد تأیید شما 123456", 5L).added)
        val first = use.received("+98700717", melli, 1767100000000L)
        assertEquals("native-sms-1767100000000", inbox.items.single().id!!.text)
        assertEquals(1, first.notices.size)
        // همان متن با شناسهٔ دیگر تکراری است؛ پاک کردن صندوق و رسیدن دوبارهٔ همان شناسه در همین اجرا اعلان دوم ندارد (`_firedSmsNotifs`).
        assertEquals(0, use.received("+98700717", melli, 1767100001000L).added)
        inbox.items = emptyList()
        val again = use.received("+98700717", melli, 1767100000000L)
        assertEquals(1, again.added)
        assertTrue(again.notices.isEmpty())
    }

    @Test
    fun notificationTargetsAreOpenableOnlyWhenTheMessageExists() = runBlocking {
        val use = use(Device(read = true, receive = true, rows = listOf(row("native-sms-2", melli))), Settings())
        assertFalse(use.notificationOpenable("sms:"))
        use.fetchFromPhone()
        assertTrue(use.notificationOpenable("sms:native-sms-2"))
        assertTrue(use.notificationOpenable("sms:$melli"))
        assertTrue(use.notificationOpenable("sms:"))
        assertFalse(use.notificationOpenable("sms:missing"))
    }
}
