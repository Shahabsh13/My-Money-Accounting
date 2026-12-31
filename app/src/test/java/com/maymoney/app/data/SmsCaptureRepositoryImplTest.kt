package com.maymoney.app.data

import com.maymoney.app.data.repository.SmsCaptureRepositoryImpl
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.model.SuspiciousSms
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B175–B179: حالت «دریافت پیامک با برنامهٔ بسته» فقط در `device_preferences` (بی جدول/migration تازه، بیرون از پشتیبان): حساب به خاطر
 * سپرده، شماره‌فرستنده‌ها و پیامک‌های نامفهوم رفت‌وبرگشت می‌شوند و متن خراب خالی خوانده می‌شود.
 */
class SmsCaptureRepositoryImplTest {
    private class Prefs : DevicePreferenceRepository {
        val map = linkedMapOf<String, String>()
        override fun get(key: String) = map[key]
        override fun put(values: Map<String, String>) { map.putAll(values) }
        override fun remove(keys: Collection<String>) { keys.forEach { map.remove(it) } }
    }

    @Test
    fun roundTripsEverythingInDevicePreferences() {
        val prefs = Prefs()
        val repo = SmsCaptureRepositoryImpl(prefs)
        assertNull(repo.rememberedAccount("bank:بلو"))
        repo.rememberAccount(listOf("bank:بلو", "bank:بلو#1234"), "id:13")
        assertEquals("id:13", repo.rememberedAccount("bank:بلو"))
        assertEquals("id:13", prefs.map[DevicePreferenceKey.SMS_ACCOUNT_PREFIX + "bank:بلو#1234"])

        repo.setSender("+9890001111", "blu")
        repo.setSender("bmi", "melli")
        assertEquals(mapOf("+9890001111" to "blu", "bmi" to "melli"), repo.senders())

        val items = listOf(SuspiciousSms("sus-1", "BLUBANK", "بلو\n\"مقدار\" ۳۵۰", 1767100000000L, "بلوبانک"))
        repo.saveSuspicious(items)
        assertEquals(items, SmsCaptureRepositoryImpl(prefs).suspicious())
        repo.saveSuspicious(emptyList())
        assertFalse(prefs.map.containsKey(DevicePreferenceKey.SMS_SUSPICIOUS))
        // همهٔ کلیدها در فضای نام «sms_capture» (هیچ کلید برنامه/پشتیبان).
        assertTrue(prefs.map.keys.all { it.startsWith("sms_capture") })
    }

    @Test
    fun brokenTextReadsAsEmpty() {
        val prefs = Prefs()
        prefs.map[DevicePreferenceKey.SMS_SENDERS] = "{oops"
        prefs.map[DevicePreferenceKey.SMS_SUSPICIOUS] = "[{\"id\":1},{\"id\":\"a\",\"body\":\"x\"}]"
        val repo = SmsCaptureRepositoryImpl(prefs)
        assertTrue(repo.senders().isEmpty())
        assertEquals(listOf(SuspiciousSms("a", "", "x", 0L, "")), repo.suspicious())
    }

    /** N29: پسوندهای آموخته و نادیده‌ها هم فقط در `device_preferences`؛ خالی ⇒ کلید پاک؛ متن خراب ⇒ خالی. */
    @Test
    fun learnedAndIgnoredRoundTrip() {
        val prefs = Prefs()
        val repo = SmsCaptureRepositoryImpl(prefs)
        assertTrue(repo.learned().isEmpty())
        val learned = listOf(
            com.maymoney.app.domain.model.SmsLearnedAccount("ملی", "45004", "id:2"),
            com.maymoney.app.domain.model.SmsLearnedAccount("ملی", "10000", "name:ملی شهاب"),
        )
        repo.saveLearned(learned)
        assertEquals(learned, SmsCaptureRepositoryImpl(prefs).learned())
        val ignored = com.maymoney.app.domain.model.SmsIgnoreState(setOf("ملی#45004"), setOf("کشاورزی"))
        repo.saveIgnored(ignored)
        assertEquals(ignored, SmsCaptureRepositoryImpl(prefs).ignored())
        repo.saveLearned(emptyList())
        repo.saveIgnored(com.maymoney.app.domain.model.SmsIgnoreState())
        assertFalse(prefs.map.containsKey(DevicePreferenceKey.SMS_LEARNED))
        assertFalse(prefs.map.containsKey(DevicePreferenceKey.SMS_IGNORED))
        prefs.map[DevicePreferenceKey.SMS_LEARNED] = "{bad"
        prefs.map[DevicePreferenceKey.SMS_IGNORED] = "[1]"
        assertTrue(repo.learned().isEmpty())
        assertEquals(com.maymoney.app.domain.model.SmsIgnoreState(), repo.ignored())
    }
}
