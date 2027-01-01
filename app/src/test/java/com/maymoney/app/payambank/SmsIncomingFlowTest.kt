package com.maymoney.app.payambank

import com.maymoney.app.domain.model.SmsFetch
import com.maymoney.app.domain.model.SmsNotice
import com.maymoney.app.domain.model.SmsQuickProfile
import com.maymoney.app.domain.model.SmsReceiveLogEntry
import com.maymoney.app.domain.model.SmsReceivePath
import com.maymoney.app.domain.model.SmsReceiveResult
import com.maymoney.app.domain.model.SmsSkipReason
import com.maymoney.app.domain.usecase.payambank.SmsCaptureRules
import com.maymoney.app.domain.usecase.payambank.SmsIncomingFlow
import com.maymoney.app.domain.usecase.payambank.SmsReceiveLogRules
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B233: مسیر گیرندهٔ پیامک با «اعلان اول» ([SmsIncomingFlow]) — اعلان پیش از هر کار پایگاه، انتظار لغوشدنی (کار مسدود مهلت را
 * نمی‌بلعد)، جایگزینی/برداشتن اعلان اول پس از پردازش، اعلان سادهٔ B218 بی خلاصه، و یک ردیف «گزارش دریافت پیامک» برای هر رویداد.
 */
class SmsIncomingFlowTest {
    private val mellat = "بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال\nمانده: ۲۵,۸۰۰,۰۰۰ ریال"
    private val personal = "سلام، ساعت ۸ می‌بینمت"
    private val mellatKey = SmsCaptureRules.bankKey("بانک ملت")!!
    private val profile = SmsQuickProfile(smsOn = true, notificationsOn = true, banks = setOf(mellatKey))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After fun tearDown() = scope.cancel()

    private class Host(var profile: SmsQuickProfile?, val process: suspend (Boolean) -> SmsIncomingFlow.Processed) : SmsIncomingFlow.Host {
        val events = mutableListOf<String>()
        val logs = mutableListOf<SmsReceiveLogEntry>()
        var quickTitle: String? = null
        override fun profile() = profile.also { events += "profile" }
        override fun postQuick(title: String, key: String): Boolean { events += "quick"; quickTitle = title; return true }
        override fun markShown(key: String) { events += "mark" }
        override fun cancelQuick(key: String) { events += "cancel" }
        override fun postFallback(bank: String?, key: String): Boolean { events += "fallback:$bank"; return true }
        override suspend fun process(
            sender: String?, body: String, ts: Long, key: String, quickShown: Boolean, onRecognized: suspend (String) -> Unit,
        ): SmsIncomingFlow.Processed {
            synchronized(events) { events += "process:$quickShown" }
            return process(quickShown)
        }
        override fun log(entry: SmsReceiveLogEntry) { logs += entry }
        override fun now() = 1767100000000L
    }

    private val notice = SmsNotice("ملت — برداشت", "حساب: ملت", "sms:1", "1", "n1", capture = true)

    @Test
    fun quickNotificationGoesOutBeforeAnyDatabaseWorkAndTheFullOneReplacesIt() = runBlocking {
        val host = Host(profile) { SmsIncomingFlow.Processed(SmsFetch(null, notices = listOf(notice), added = 1, parsed = true, bank = "بانک ملت"), posted = true) }
        val out = SmsIncomingFlow(host, 2_000).run(scope, "+98700", mellat, 1L, cold = true)
        assertEquals(listOf("profile", "quick", "mark", "process:true"), host.events)
        assertEquals("ملت — برداشت ۱,۴۵۰,۰۰۰ ریال", host.quickTitle)
        val e = host.logs.single()
        assertEquals(SmsReceivePath.RECEIVER, e.path)
        assertEquals(SmsReceiveResult.NOTIFIED, e.result)
        assertTrue(e.cold)
        assertTrue(e.senderMatched)
        assertTrue(e.parsed)
        assertEquals(SmsReceiveLogRules.REASON_QUICK_THEN_FULL, e.reason)
        assertEquals(e, out.entry)
    }

    @Test
    fun aBlockedDatabaseNoLongerSwallowsTheNotification() = runBlocking {
        // پایگاه مسدود (مثل باز کردن سرد Room روی HyperOS): انتظار با مهلت لغو می‌شود و اعلان اول می‌ماند.
        val never = CompletableDeferred<SmsIncomingFlow.Processed>()
        val host = Host(profile) { never.await() }
        val started = System.nanoTime()
        SmsIncomingFlow(host, 150).run(scope, "+98700", mellat, 1L, cold = true)
        assertTrue((System.nanoTime() - started) / 1_000_000 < 2_000)
        assertTrue("quick" in host.events)
        assertFalse(host.events.any { it == "cancel" || it.startsWith("fallback") })
        val e = host.logs.single()
        assertEquals(SmsReceiveResult.TIMEOUT, e.result)
        assertEquals(SmsReceiveLogRules.REASON_QUICK_KEPT, e.reason)
    }

    @Test
    fun withoutAProfileATimeoutStillGivesThePlainB218Notification() = runBlocking {
        val never = CompletableDeferred<SmsIncomingFlow.Processed>()
        val host = Host(null) { never.await() }
        SmsIncomingFlow(host, 100).run(scope, "+98700", mellat, 1L, cold = false)
        assertFalse("quick" in host.events)
        assertTrue(host.events.any { it.startsWith("fallback:") })
        assertEquals(SmsReceiveLogRules.REASON_FALLBACK, host.logs.single().reason)
        assertFalse(host.logs.single().cold)
    }

    @Test
    fun aDuplicateOrAStaleProfileTakesTheQuickNotificationBack() = runBlocking {
        val dup = Host(profile) { SmsIncomingFlow.Processed(null, posted = false) }
        SmsIncomingFlow(dup, 2_000).run(scope, null, mellat, 1L, cold = false)
        assertTrue("cancel" in dup.events)
        assertEquals(SmsReceiveResult.DUPLICATE, dup.logs.single().result)

        val stale = Host(profile) { SmsIncomingFlow.Processed(SmsFetch(null, skip = SmsSkipReason.IGNORED, bank = "بانک ملت"), posted = false) }
        SmsIncomingFlow(stale, 2_000).run(scope, null, mellat, 1L, cold = false)
        assertTrue("cancel" in stale.events)
        assertEquals(SmsReceiveResult.IGNORED, stale.logs.single().result)
        assertEquals(SmsReceiveLogRules.skipText(SmsSkipReason.IGNORED), stale.logs.single().reason)
    }

    @Test
    fun aPersonalSmsGetsNoQuickNotificationButIsLogged() = runBlocking {
        val host = Host(profile) { SmsIncomingFlow.Processed(SmsFetch(null, skip = SmsSkipReason.NOT_BANK), posted = false) }
        SmsIncomingFlow(host, 2_000).run(scope, "+98912", personal, 1L, cold = true)
        assertFalse("quick" in host.events)
        val e = host.logs.single()
        assertEquals(SmsReceiveResult.IGNORED, e.result)
        assertFalse(e.senderMatched)
        assertEquals(null, e.bank)
    }

    @Test
    fun aFailureIsLoggedAsAnErrorAndTheQuickNotificationStays() = runBlocking {
        val host = Host(profile) { throw IllegalStateException("db closed") }
        SmsIncomingFlow(host, 2_000).run(scope, null, mellat, 1L, cold = true)
        assertFalse("cancel" in host.events)
        val e = host.logs.single()
        assertEquals(SmsReceiveResult.ERROR, e.result)
        assertTrue(e.reason!!.startsWith("IllegalStateException: db closed"))
    }
}
