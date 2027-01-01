package com.maymoney.app.notifications

import com.maymoney.app.domain.model.NotificationEntry
import com.maymoney.app.domain.usecase.notifications.NotificationGroupRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** B228: دسته‌بندی ردیف‌های «مرکز اعلان‌ها» (پیامک‌های بانکی یک بار خواندن ⇒ یک ردیف). */
class NotificationGroupRulesTest {
    private fun n(id: String, title: String, target: String, at: Long, read: Boolean = false) =
        NotificationEntry(null, emptyList(), id, id, title, "حساب: ملی جاری", target, at, read)

    @Test
    fun smsNoticesOfOneBatchAndBankBecomeOneRow() {
        val t = 1_767_000_000_000L
        val list = listOf(
            n("a", "بانک ملی ایران — برداشت ۱,۲۰۰,۰۰۰ ریال", "sms:1", t + 4_000),
            n("b", "بانک ملی ایران — واریز ۵۰۰,۰۰۰ ریال", "sms:2", t + 3_000),
            n("c", "بانک ملی ایران — برداشت ۸۰,۰۰۰ ریال", "sms:3", t + 2_000, read = true),
            n("d", "بانک ملی ایران — برداشت ۱۰,۰۰۰ ریال", "sms:4", t + 1_000),
            n("e", "بانک ملی ایران — واریز ۹۰,۰۰۰ ریال", "sms:5", t),
            n("f", "بانک ملت — واریز ۲,۵۰۰,۰۰۰ ریال", "sms:6", t - 500),
            n("g", "یادآوری سررسید چک", "checks", t - 1_000),
            n("h", "بانک ملی ایران — برداشت ۳۰۰ ریال", "sms:7", t - 10 * 60_000L),
            n("i", "بانک ملی ایران — برداشت ۴۰۰ ریال", "sms:8", t - 10 * 60_000L - 100),
        )
        val groups = NotificationGroupRules.group(list)
        assertEquals(listOf(5, 1, 1, 2), groups.map { it.entries.size })
        val batch = groups[0]
        assertTrue(batch.isBatch)
        assertEquals("بانک ملی ایران", batch.bank)
        assertEquals("group:a", NotificationGroupRules.id(batch))
        assertEquals("۵ پیامک بانکی تازه — بانک ملی ایران", NotificationGroupRules.batchTitle(batch))
        assertEquals("برداشت ۱,۲۰۰,۰۰۰ ریال، واریز ۵۰۰,۰۰۰ ریال، برداشت ۸۰,۰۰۰ ریال، …", NotificationGroupRules.batchAmounts(batch))
        // بانک دیگر و اعلان غیرپیامکی تکی می‌مانند؛ دستهٔ دوم (۱۰ دقیقه پیش) جداست.
        assertFalse(groups[1].isBatch)
        assertEquals("f", NotificationGroupRules.id(groups[1]))
        assertEquals("g", NotificationGroupRules.id(groups[2]))
        assertEquals("۲ پیامک بانکی تازه — بانک ملی ایران", NotificationGroupRules.batchTitle(groups[3]))
        assertEquals("برداشت ۳۰۰ ریال، برداشت ۴۰۰ ریال", NotificationGroupRules.batchAmounts(groups[3]))
        // ترتیب و همهٔ اعلان‌ها حفظ می‌شوند.
        assertEquals(list.map { it.id }, groups.flatMap { g -> g.entries.map { it.id } })
    }

    @Test
    fun singleOrSampleNoticesStayAlone() {
        val t = 1_767_000_000_000L
        val list = listOf(
            n("s", "پیامک بانک ملی ایران خوانده نشد", "sms-sample:x", t),
            n("a", "بانک ملی ایران — برداشت ۱,۰۰۰ ریال", "sms:1", t - 1),
        )
        val groups = NotificationGroupRules.group(list)
        assertEquals(2, groups.size)
        assertTrue(groups.none { it.isBatch })
    }
}
