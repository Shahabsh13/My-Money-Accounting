package com.maymoney.app.payambank

import com.maymoney.app.domain.usecase.payambank.SmsInboxScanRules
import com.maymoney.app.domain.usecase.payambank.SmsInboxScanRules.NoticeMode
import com.maymoney.app.domain.usecase.payambank.SmsInboxScanRules.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** B218–B220: نشانگر خواندن صندوق، سقف‌ها، یکتایی مشترک گیرنده/صندوق و اعلان ساده ([SmsInboxScanRules]). */
class SmsInboxScanRulesTest {
    private val now = 1_767_200_000_000L
    private fun row(id: Long, body: String? = "بانک مبلغ ۱۰۰", date: Long = now - 60_000) = Row(id, "BANK", body, date)

    @Test
    fun firstRunOnlySetsTheMarkerAndNeverAnnouncesOldSms() {
        val p = SmsInboxScanRules.plan(marker = null, latestId = 420, rows = listOf(row(419), row(420)), now = now)
        assertTrue(p.process.isEmpty())
        assertEquals(420L, p.nextMarker)
        // صندوق خالی در اجرای اول ⇒ نشانگر صفر (پیامک بعدی شمارهٔ ۱ پردازش می‌شود).
        assertEquals(0L, SmsInboxScanRules.plan(null, null, emptyList(), now).nextMarker)
        assertNull(SmsInboxScanRules.plan(5, null, emptyList(), now).nextMarker)
    }

    @Test
    fun newRowsAfterTheMarkerInOrderWithAgeAndCountCaps() {
        val rows = listOf(row(12), row(11), row(13, date = now - SmsInboxScanRules.MAX_AGE_MS - 1), row(14, body = " "), row(9))
        val p = SmsInboxScanRules.plan(marker = 10, latestId = 14, rows = rows, now = now)
        assertEquals(listOf(11L, 12L), p.process.map { it.id })
        assertEquals(14L, p.nextMarker)
        val many = (101L..200L).map { row(it) }
        val capped = SmsInboxScanRules.plan(100, 200, many, now)
        assertEquals(SmsInboxScanRules.MAX_ROWS, capped.process.size)
        assertEquals(100L + SmsInboxScanRules.MAX_ROWS, capped.nextMarker)
        assertNull(SmsInboxScanRules.plan(14, 14, emptyList(), now).nextMarker)
    }

    @Test
    fun renumberedInboxResetsTheMarker() {
        val p = SmsInboxScanRules.plan(marker = 900, latestId = 30, rows = listOf(row(30)), now = now)
        assertTrue(p.process.isEmpty())
        assertEquals(30L, p.nextMarker)
        assertNull(SmsInboxScanRules.parseMarker("x"))
        assertEquals(7L, SmsInboxScanRules.parseMarker(" 7 "))
    }

    @Test
    fun sharedHandledKeysDedupeReceiverAndScan() {
        val a = SmsInboxScanRules.key(" متن پیامک ")
        assertEquals(a, SmsInboxScanRules.key("متن پیامک"))
        assertNotEquals(a, SmsInboxScanRules.key("متن دیگر"))
        var text: String? = null
        assertFalse(SmsInboxScanRules.isHandled(text, a))
        text = SmsInboxScanRules.markFallback(text, a)
        assertTrue(SmsInboxScanRules.fallbackShown(text, a))
        assertFalse(SmsInboxScanRules.isHandled(text, a))
        text = SmsInboxScanRules.markHandled(text, a)
        assertTrue(SmsInboxScanRules.isHandled(text, a))
        assertFalse(SmsInboxScanRules.fallbackShown(text, a))
        // پردازش‌شده دیگر «اعلان ساده» نمی‌گیرد.
        assertEquals(text, SmsInboxScanRules.markFallback(text, a))
        var many: String? = null
        repeat(SmsInboxScanRules.HANDLED_MAX + 20) { many = SmsInboxScanRules.markHandled(many, "k$it") }
        assertFalse(SmsInboxScanRules.isHandled(many, "k0"))
        assertTrue(SmsInboxScanRules.isHandled(many, "k${SmsInboxScanRules.HANDLED_MAX + 19}"))
        assertEquals(SmsInboxScanRules.HANDLED_MAX, many!!.split('\n').size)
    }

    @Test
    fun fallbackNotificationIsNeverDoubled() {
        assertEquals(NoticeMode.POST, SmsInboxScanRules.noticeMode(fallbackShown = false, fallbackActive = false))
        assertEquals(NoticeMode.REPLACE_FALLBACK, SmsInboxScanRules.noticeMode(fallbackShown = true, fallbackActive = true))
        assertEquals(NoticeMode.REPLACE_FALLBACK, SmsInboxScanRules.noticeMode(fallbackShown = false, fallbackActive = true))
        assertEquals(NoticeMode.SKIP, SmsInboxScanRules.noticeMode(fallbackShown = true, fallbackActive = false))
        assertTrue(SmsInboxScanRules.needsFallback("بلوبانک", finished = false, posted = false))
        assertFalse(SmsInboxScanRules.needsFallback(null, finished = false, posted = false))
        assertFalse(SmsInboxScanRules.needsFallback("بلوبانک", finished = true, posted = false))
        assertFalse(SmsInboxScanRules.needsFallback("بلوبانک", finished = false, posted = true))
        val id = SmsInboxScanRules.fallbackNotificationId(SmsInboxScanRules.key("x"))
        assertTrue(id > 0)
        assertEquals("پیامک بانکی تازه — بلوبانک", SmsInboxScanRules.fallbackTitle(" بلوبانک "))
        assertEquals("پیامک بانکی تازه — بانک شتاب", SmsInboxScanRules.fallbackTitle(""))
    }
}
