package com.maymoney.app.data.local

import com.maymoney.app.data.local.dao.DevicePreferenceDao
import com.maymoney.app.data.local.db.AppDatabaseMigrations
import com.maymoney.app.data.local.db.DevicePreferenceImport
import com.maymoney.app.data.local.entity.DevicePreferenceEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.DevicePreferenceRepositoryImpl
import com.maymoney.app.domain.model.DevicePreferenceKey
import java.io.File
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * فاز D (D-1): تنظیم‌های همین دستگاه در Room (`device_preferences`) به‌جای SharedPreferences — JVM خالص با DAO ساختگی (همتای Robolectric:
 * [DevicePreferencesMigrationTest]).
 */
class DevicePreferenceRepositoryImplTest {
    private class FakeDao(initial: Map<String, String> = emptyMap()) : DevicePreferenceDao {
        val rows = linkedMapOf<String, String>().apply { putAll(initial) }
        var reads = 0
        override fun getAll(): List<DevicePreferenceEntity> { reads++; return rows.toSortedMap().map { (k, v) -> DevicePreferenceEntity(k, v) } }
        override fun upsertAll(values: List<DevicePreferenceEntity>) { values.forEach { rows[it.prefKey] = it.prefValue } }
        override fun insertMissing(values: List<DevicePreferenceEntity>) { values.forEach { rows.putIfAbsent(it.prefKey, it.prefValue) } }
        override fun delete(keys: List<String>) { keys.forEach { rows.remove(it) } }
    }

    private fun repo(dao: FakeDao) = DevicePreferenceRepositoryImpl(dao) { it() }

    @Test
    fun putGetRemoveWriteThroughToRoomAndReadTheTableOnce() {
        val dao = FakeDao()
        val repo = repo(dao)
        assertNull(repo.get(DevicePreferenceKey.CLOUD_DRIVE_URI))
        repo.put(mapOf(DevicePreferenceKey.CLOUD_DRIVE_URI to "content://drive/1", DevicePreferenceKey.CLOUD_DRIVE_NAME to "MyMoney-GoogleDrive-Backup.json"))
        assertEquals("content://drive/1", repo.get(DevicePreferenceKey.CLOUD_DRIVE_URI))
        assertEquals("content://drive/1", dao.rows[DevicePreferenceKey.CLOUD_DRIVE_URI])
        repo.put(mapOf(DevicePreferenceKey.CLOUD_DRIVE_LAST_SYNC to "2026/12/30 10:00"))
        repo.remove(listOf(DevicePreferenceKey.CLOUD_DRIVE_URI, DevicePreferenceKey.CLOUD_DRIVE_NAME, DevicePreferenceKey.CLOUD_DRIVE_LAST_SYNC))
        assertNull(repo.get(DevicePreferenceKey.CLOUD_DRIVE_URI))
        assertTrue(dao.rows.isEmpty())
        assertEquals(1, dao.reads)
    }

    @Test
    fun oneTimeImportKeepsNewerRoomValuesAndEncodesSharedPreferencesTypes() {
        val dao = FakeDao(mapOf(DevicePreferenceKey.CLOUD_DRIVE_URI to "content://room/newer"))
        val repo = repo(dao)
        val legacy = mapOf(
            DevicePreferenceKey.CLOUD_DRIVE_URI to "content://prefs/older",
            DevicePreferenceKey.CLOUD_DRIVE_NAME to "پشتیبان.json",
            DevicePreferenceKey.LAST_APP_OPEN to 1767081600000L,
            DevicePreferenceKey.DELIVERED_DAY to 20817L,
            DevicePreferenceKey.DELIVERED_IDS to setOf("loan-7", "check-12", ""),
            "unsupported" to null,
        )
        assertEquals(4, repo.importMissing(legacy))
        assertEquals("content://room/newer", repo.get(DevicePreferenceKey.CLOUD_DRIVE_URI))
        assertEquals("پشتیبان.json", repo.get(DevicePreferenceKey.CLOUD_DRIVE_NAME))
        assertEquals(1767081600000L, repo.get(DevicePreferenceKey.LAST_APP_OPEN)!!.toLong())
        assertEquals("20817", dao.rows[DevicePreferenceKey.DELIVERED_DAY])
        assertEquals(setOf("check-12", "loan-7"), DevicePreferenceKey.splitSet(repo.get(DevicePreferenceKey.DELIVERED_IDS)))
        assertEquals("check-12\nloan-7", dao.rows[DevicePreferenceKey.DELIVERED_IDS])
        assertNull(dao.rows["unsupported"])
        // دوباره (مثلاً پاک شدن فایل SharedPreferences ناموفق بود) ⇒ هیچ تغییری.
        assertEquals(0, repo.importMissing(legacy))
    }

    @Test
    fun encodeAndSetRoundTrip() {
        assertEquals("true", DevicePreferenceImport.encode(true))
        assertEquals("1.5", DevicePreferenceImport.encode(1.5f))
        assertNull(DevicePreferenceImport.encode(listOf("x")))
        assertEquals(emptySet<String>(), DevicePreferenceKey.splitSet(null))
        assertEquals(setOf("a", "b"), DevicePreferenceKey.splitSet(DevicePreferenceKey.joinSet(setOf("b", "a"))))
    }

    @Test
    fun schema3To4CreatesExactlyTheRoomTableOfSchema4() {
        val path = "com.maymoney.app.data.local.db.AppDatabase/4.json"
        val text = listOf("schemas", "app/schemas").map { File(it, path) }.first { it.exists() }.readText()
        val database = LegacyJson.parseToJsonElement(text).jsonObject["database"]!!.jsonObject
        assertEquals(4, database["version"]!!.jsonPrimitive.content.toInt())
        val entity = database["entities"]!!.jsonArray.map { it.jsonObject }.first { it["tableName"]!!.jsonPrimitive.content == "device_preferences" }
        val createSql = entity["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", "device_preferences")
        assertEquals(listOf(createSql), AppDatabaseMigrations.SCHEMA_3_4)
        // ۳ ⇒ ۴ فقط همین جدول را می‌افزاید: جدول‌های دیگر شِمای ۴ عیناً همان شِمای ۳اند.
        val v3 = LegacyJson.parseToJsonElement(listOf("schemas", "app/schemas").map { File(it, path.replace("4.json", "3.json")) }.first { it.exists() }.readText())
            .jsonObject["database"]!!.jsonObject["entities"]!!.jsonArray.map { it.jsonObject }
        val v4Others = database["entities"]!!.jsonArray.map { it.jsonObject }.filter { it["tableName"]!!.jsonPrimitive.content != "device_preferences" }
        assertEquals(v3, v4Others)
    }
}
