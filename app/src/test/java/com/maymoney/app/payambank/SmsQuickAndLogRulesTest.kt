package com.maymoney.app.payambank

import com.maymoney.app.data.repository.SmsQuickProfileRepositoryImpl
import com.maymoney.app.data.repository.SmsReceiveLogRepositoryImpl
import com.maymoney.app.domain.model.SmsQuickProfile
import com.maymoney.app.domain.model.SmsReceiveLogEntry
import com.maymoney.app.domain.model.SmsReceivePath
import com.maymoney.app.domain.model.SmsReceiveResult
import com.maymoney.app.domain.model.SmsSkipReason
import com.maymoney.app.domain.usecase.payambank.SmsCaptureRules
import com.maymoney.app.domain.usecase.payambank.SmsQuickRules
import com.maymoney.app.domain.usecase.payambank.SmsReceiveLogRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.time.ZoneId

/** B233: تصمیم «اعلان اول» از حافظه، فایل خلاصه و «گزارش دریافت پیامک» (۳۰ رویداد، بی متن پیامک). */
class SmsQuickAndLogRulesTest {
    private val mellat = "بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال\nمانده: ۲۵,۸۰۰,۰۰۰ ریال"
    private val key = SmsCaptureRules.bankKey("بانک ملت")!!
    private val base = SmsQuickProfile(smsOn = true, notificationsOn = true, banks = setOf(key))

    @Test
    fun decisionFollowsTheReceiveRulesWithoutTheDatabase() {
        val notify = SmsQuickRules.decide("+98700", mellat, base)
        assertTrue(notify is SmsQuickRules.Decision.Notify)
        assertEquals("ملت — برداشت ۱,۴۵۰,۰۰۰ ریال", (notify as SmsQuickRules.Decision.Notify).title)
        assertEquals(SmsSkipReason.NO_ACCOUNT, (SmsQuickRules.decide(null, mellat, base.copy(banks = emptySet())) as SmsQuickRules.Decision.Silent).reason)
        assertEquals(SmsSkipReason.IGNORED, (SmsQuickRules.decide(null, mellat, base.copy(ignoredBanks = setOf(key))) as SmsQuickRules.Decision.Silent).reason)
        assertEquals(SmsSkipReason.SETTING_OFF, (SmsQuickRules.decide(null, mellat, base.copy(smsOn = false)) as SmsQuickRules.Decision.Silent).reason)
        assertEquals(SmsSkipReason.NOTIFICATIONS_OFF, (SmsQuickRules.decide(null, mellat, base.copy(notificationsOn = false)) as SmsQuickRules.Decision.Silent).reason)
        assertEquals(SmsSkipReason.NOT_BANK, (SmsQuickRules.decide("+98912", "سلام، فردا ساعت ۸", base) as SmsQuickRules.Decision.Silent).reason)
        val unknown = SmsQuickRules.decide(null, mellat, null) as SmsQuickRules.Decision.Unknown
        assertEquals("بانک ملت", unknown.bank)
        assertTrue(unknown.transactionLike)
    }

    @Test
    fun profileFileRoundTripsAndRejectsGarbage() {
        val p = base.copy(ignoredSuffixes = setOf("$key#4921"), senders = mapOf("B.QMEHRIRAN" to "mehr"), savedAt = 42L)
        assertEquals(p, SmsQuickRules.decode(SmsQuickRules.encode(p)))
        assertNull(SmsQuickRules.decode("v=9\nsms=1"))
        assertNull(SmsQuickRules.decode(""))
        val dir = Files.createTempDirectory("quick").toFile()
        val repo = SmsQuickProfileRepositoryImpl(dir)
        assertNull(repo.profile())
        repo.save(p)
        assertEquals(p, SmsQuickProfileRepositoryImpl(dir).profile())
        assertFalse(repo.wasShown("k1"))
        repo.markShown("k1")
        assertTrue(SmsQuickProfileRepositoryImpl(dir).wasShown("k1"))
    }

    private fun entry(i: Int) = SmsReceiveLogEntry(
        1767100000000L + i * 1000L, SmsReceivePath.RECEIVER, i % 2 == 0, true, true, SmsReceiveResult.NOTIFIED, "بانک ملت", "دلیل|با\nخط",
    )

    @Test
    fun logKeepsTheNewestThirtyOnlyLocallyWithoutSmsText() {
        var list = emptyList<SmsReceiveLogEntry>()
        repeat(35) { list = SmsReceiveLogRules.append(list, entry(it)) }
        assertEquals(30, list.size)
        assertEquals(entry(34).time, list.first().time)
        val text = SmsReceiveLogRules.encode(list)
        val back = SmsReceiveLogRules.decode(text)
        assertEquals(30, back.size)
        assertEquals("دلیل/با خط", back.first().reason)
        assertEquals(list.first().copy(reason = "دلیل/با خط"), back.first())
        assertEquals(emptyList<SmsReceiveLogEntry>(), SmsReceiveLogRules.decode("garbage\n2|x"))

        val file = java.io.File(Files.createTempDirectory("log").toFile(), SmsReceiveLogRepositoryImpl.FILE_NAME)
        val repo = SmsReceiveLogRepositoryImpl(file)
        repeat(32) { repo.add(entry(it)) }
        assertEquals(30, SmsReceiveLogRepositoryImpl(file).entries().size)
        assertFalse(file.readText().contains("۱,۴۵۰,۰۰۰"))
        repo.clear()
        assertTrue(repo.entries().isEmpty())
    }

    @Test
    fun labelsAndPaths() {
        assertEquals(SmsReceivePath.APP_OPEN_SCAN, SmsReceiveLogRules.scanPath("app-open"))
        assertEquals(SmsReceivePath.BOOT_SCAN, SmsReceiveLogRules.scanPath("boot"))
        assertEquals(SmsReceivePath.PERIODIC_SCAN, SmsReceiveLogRules.scanPath("periodic"))
        assertEquals("۱۴۰۴/۱۰/۰۹ · ۱۶:۳۶:۴۰", SmsReceiveLogRules.timeLabel(1767100000000L, ZoneId.of("Asia/Tehran")))
        val d = SmsReceiveLogRules.detail(entry(0))
        assertTrue(d, d.startsWith("گیرندهٔ پیامک · برنامه بسته بود · بانک ملت · مبلغ خوانده شد"))
    }
}
