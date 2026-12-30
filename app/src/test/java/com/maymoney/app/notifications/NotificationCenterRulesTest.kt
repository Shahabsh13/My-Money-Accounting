package com.maymoney.app.notifications

import com.maymoney.app.data.repository.NotificationCenterRepositoryImpl
import com.maymoney.app.domain.usecase.notifications.NotificationCenterRules
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** صندوق «مرکز اعلان‌ها و یادآوری‌ها» (`000b-notification-center.js`): `add`/`read`/`readAll`/`readNative` و قالب ذخیره. */
class NotificationCenterRulesTest {
    private val tehran = ZoneId.of("Asia/Tehran")
    private fun at(h: Int, d: Int = 7) = ZonedDateTime.of(2026, 12, d, h, 0, 0, 0, tehran).toInstant().toEpochMilli()

    @Test
    fun addDeduplicatesByTitleBodyTargetAndUtcDay() {
        // ساعت ۲ بامداد تهران = روز قبل به UTC (`toISOString().slice(0, 10)`).
        assertEquals("ع|م|home|2026-12-06", NotificationCenterRules.key("ع", "م", "home", at(2)))
        val (one, a) = NotificationCenterRules.add(emptyList(), "یادآوری سررسید چک", "امروز • چک", "checks", at(21), "n1")
        assertEquals("n1", a!!.id)
        assertEquals(listOf("n1"), a.nativeIds)
        assertEquals(false, a.read)
        // همان اعلان دوباره با شناسهٔ سیستمی تازه ⇒ فقط nativeIds.
        val (two, b) = NotificationCenterRules.add(one, "یادآوری سررسید چک", "امروز • چک", "checks", at(22), "n2")
        assertEquals(1, two.size)
        // مثل 000b: `old.nativeIds = aliases(old).concat(id)` و aliases خود `nativeId` را هم دارد ⇒ «n1» دو بار (قالب ذخیرهٔ یکسان با WebView).
        assertEquals(listOf("n1", "n1", "n2"), b!!.nativeIds)
        assertEquals("n1", b.id)
        // بی شناسهٔ سیستمی: id = key.
        val (three, c) = NotificationCenterRules.add(two, "یادآوری ثبت روزانه", "وقتشه", "home", at(20, 8))
        assertEquals(c!!.key, c.id)
        assertNull(c.nativeId)
        assertEquals(listOf(c.id, "n1"), three.map { it.id })
        // عنوان خالی ⇒ هیچ.
        val (same, none) = NotificationCenterRules.add(three, "  ", "x", "home", at(9))
        assertNull(none)
        assertSame(three, same)
    }

    @Test
    fun readReadAllReadNativeAndUnread() {
        var list = NotificationCenterRules.add(emptyList(), "الف", "۱", "checks", at(9), "n1").first
        list = NotificationCenterRules.add(list, "ب", "۲", "loans", at(10), "n2").first
        assertEquals(2, NotificationCenterRules.unread(list))
        assertEquals(1, NotificationCenterRules.unread(NotificationCenterRules.read(list, "n2")))
        assertEquals(1, NotificationCenterRules.unread(NotificationCenterRules.readNative(list, "n1")!!))
        assertNull(NotificationCenterRules.readNative(list, "zz"))
        assertEquals(0, NotificationCenterRules.unread(NotificationCenterRules.readAll(list)))
    }

    @Test
    fun storageFormatKeepsOnlyValidEntriesAndRoundTrips() {
        val raw = """[{"nativeId":"n1","nativeIds":["n1"],"id":"n1","key":"k","title":"t","body":"b","target":"checks","createdAt":1765000000000,"read":false},
            {"id":"x","key":"k2","title":"t","body":"b","target":"home","createdAt":"1","read":false},
            {"id":"y","key":"k3","title":"t","body":"b","target":"home","createdAt":5,"read":"no"},
            {"nativeId":null,"nativeIds":[],"id":"z","key":"z","title":"ت","body":"","target":"home","createdAt":1765000000000.5,"read":true}]"""
        val list = NotificationCenterRepositoryImpl.parse(raw)
        assertEquals(listOf("n1", "z"), list.map { it.id })
        assertEquals(list, NotificationCenterRepositoryImpl.parse(NotificationCenterRepositoryImpl.write(list)))
        assertEquals(emptyList<Any>(), NotificationCenterRepositoryImpl.parse("{bad"))
        assertEquals(emptyList<Any>(), NotificationCenterRepositoryImpl.parse(null))
        assertEquals(
            """[{"nativeId":"n1","nativeIds":["n1"],"id":"n1","key":"k","title":"t","body":"b","target":"checks","createdAt":1765000000000,"read":false}]""",
            NotificationCenterRepositoryImpl.write(list.take(1)),
        )
    }
}
