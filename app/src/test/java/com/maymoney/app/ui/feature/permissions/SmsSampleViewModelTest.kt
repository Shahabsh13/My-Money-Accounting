package com.maymoney.app.ui.feature.permissions

import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.NotificationEntry
import com.maymoney.app.domain.model.SettingsPageSource
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.StoredPermissions
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.SuspiciousSms
import com.maymoney.app.domain.repository.BankSmsPageRepository
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.NotificationCenterRepository
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.repository.SmsCaptureRepository
import com.maymoney.app.domain.repository.SmsPatternRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase
import com.maymoney.app.domain.usecase.payambank.BankSmsWriteRules
import com.maymoney.app.domain.usecase.payambank.SmsCaptureRules
import com.maymoney.app.domain.usecase.payambank.SmsCaptureUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId

/** «آموزش پیامک بانک» (B179): باز شدن از مقصد `sms-sample:<id>`، پیام بی انتخاب، ذخیرهٔ نمونه و کنار گذاشتن. */
@OptIn(ExperimentalCoroutinesApi::class)
class SmsSampleViewModelTest {
    private val body = "بلو\nانتقال وجه\nمقدار ۳۵۰٬۰۰۰ از حساب شما کم شد\nزمان ۱۲:۳۰"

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

    private class Store(var suspicious: List<SuspiciousSms>) : SmsCaptureRepository {
        override fun rememberedAccount(key: String): String? = null
        override fun rememberAccount(keys: Collection<String>, ref: String) = Unit
        override fun senders() = emptyMap<String, String>()
        override fun setSender(sender: String, bankId: String) = Unit
        override fun suspicious() = suspicious
        override fun saveSuspicious(items: List<SuspiciousSms>) { suspicious = items }
    }

    private val inbox = Inbox()
    private val patterns = Patterns()
    private val store = Store(listOf(SuspiciousSms("sus-1", "BLUBANK", body, 1767100000000L, "بلوبانک")))
    private val vm by lazy {
        val page = object : BankSmsPageRepository {
            override suspend fun getMessages(): List<BankSmsRecord> = inbox.items.map {
                BankSmsRecord(it.position, BankSmsWriteRules.key(it), it.bankName, it.rawText, it.type, it.amount?.toString(), false, null, it.description, it.receivedAt, false)
            }
            override suspend fun getAccounts() = listOf(BankSmsBankAccount("بلوبانک - ۱۲۳۴۵۶", "bank", "بلوبانک", id = "11", active = true))
        }
        val settings = object : SettingsPageRepository {
            override suspend fun getSettingsSource() = SettingsPageSource()
            override suspend fun getStoredPermissions() = StoredPermissions()
        }
        val center = object : NotificationCenterRepository {
            var entries = listOf<NotificationEntry>()
            override suspend fun list() = entries
            override suspend fun save(entries: List<NotificationEntry>) { this.entries = entries }
        }
        val values = object : StoredValueRepository {
            override suspend fun get(storageKey: String): StoredValue? = null
            override suspend fun getAll(): List<StoredValue> = emptyList()
            override suspend fun save(value: StoredValue) = Unit
        }
        val use = SmsCaptureUseCase(
            inbox, patterns, page, settings, NotificationCenterUseCase(center), store,
            newSmsId = { "sms-new" }, newNoticeId = { "n" }, now = { 1767100000000L }, zone = { ZoneId.of("Asia/Tehran") },
        )
        SmsSampleViewModel(use, values)
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun opensTheSampleAndSavesAPattern() {
        vm.open(SmsCaptureRules.sampleTarget("sus-1"))
        val s = vm.state.value
        assertTrue(s.loaded)
        assertEquals(body, s.body)
        assertEquals("BLUBANK", s.sender)
        assertEquals(listOf("۳۵۰,۰۰۰"), s.choices)
        assertEquals("بلو", s.selectedBank)
        vm.save()
        assertEquals(SmsCaptureRules.TEACH_PICK, vm.state.value.message)
        vm.selectAmount(0)
        vm.selectType("expense")
        assertNull(vm.state.value.message)
        vm.save()
        assertEquals(SmsCaptureRules.TEACH_SAVED_ADDED, vm.state.value.done)
        assertEquals(1, vm.state.value.added)
        assertEquals(1, patterns.list.size)
        assertEquals(350_000L, inbox.items.single().amount)
        vm.consumeDone()
        assertNull(vm.state.value.done)
    }

    @Test
    fun dismissForgetsTheSample() {
        vm.open("sus-1")
        assertTrue(vm.visible.value)
        vm.dismissSample()
        assertEquals(SmsSampleViewModel.DISMISSED, vm.state.value.done)
        assertTrue(store.suspicious.isEmpty())
        vm.close()
        assertEquals(false, vm.visible.value)
    }
}
