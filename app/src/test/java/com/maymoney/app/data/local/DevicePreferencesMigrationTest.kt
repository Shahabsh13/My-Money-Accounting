package com.maymoney.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.maymoney.app.data.local.db.AppDatabase
import com.maymoney.app.data.local.db.AppDatabaseMigrations
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.DevicePreferenceRepositoryImpl
import com.maymoney.app.di.AppContainer
import com.maymoney.app.domain.model.DevicePreferenceKey
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/**
 * فاز D (D-1) روی SQLite واقعی اندروید (Robolectric) با Room واقعی:
 * - پایگاه نسخهٔ ۳ (دقیقاً از `3.json`، مثل `maymoney.db` نصب‌شده) با [AppDatabaseMigrations.MIGRATION_3_4] باز می‌شود، شِمای حاصل با
 *   شِمای کامپایل‌شدهٔ نسخهٔ ۴ سنجیده می‌شود و هیچ سطر موجودی از بین نمی‌رود.
 * - `AppContainer.devicePreferences` مقدارهای SharedPreferences پیشین (`hesabno_cloud_prefs`، `maymoney_native_reminders`) را یک‌بار به
 *   Room می‌آورد و فایل‌ها را پاک می‌کند؛ مقدار تازه‌تر Room بازنویسی نمی‌شود.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@ConscryptMode(ConscryptMode.Mode.OFF)
class DevicePreferencesMigrationTest {
    private val context = RuntimeEnvironment.getApplication()
    private lateinit var file: File
    private var room: AppDatabase? = null

    @Before fun setUp() {
        file = context.getDatabasePath("phase-d1-migration.db")
        file.parentFile?.mkdirs()
        file.delete()
        DevicePreferenceKey.LEGACY_FILES.forEach { context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit() }
    }

    @After fun tearDown() {
        room?.close()
        file.delete()
    }

    private fun schema(version: Int): JsonObject {
        val path = "com.maymoney.app.data.local.db.AppDatabase/$version.json"
        val text = listOf("schemas", "app/schemas").map { File(it, path) }.first { it.exists() }.readText()
        return LegacyJson.parseToJsonElement(text).jsonObject["database"]!!.jsonObject
    }

    private fun createVersion3() {
        val v3 = schema(3)
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        for (e in v3["entities"]!!.jsonArray.map { it.jsonObject }) {
            val table = e["tableName"]!!.jsonPrimitive.content
            db.execSQL(e["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            for (i in e["indices"]?.jsonArray.orEmpty()) db.execSQL(i.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
        }
        for (q in v3["setupQueries"]!!.jsonArray) db.execSQL(q.jsonPrimitive.content)
        db.execSQL("INSERT INTO stored_values (storageKey, rawValue) VALUES ('hesabno:theme', 'dark'), ('hesabno:reminder', 'true')")
        db.version = 3
        db.close()
    }

    @Test
    fun version3DatabaseMigratesTo4WithoutLosingRowsAndTheTableWorks() {
        createVersion3()
        val db = Room.databaseBuilder(context, AppDatabase::class.java, file.path).addMigrations(*AppDatabaseMigrations.ALL).build().also { room = it }
        db.openHelper.writableDatabase // مهاجرت + بررسی شِمای Room نسخهٔ ۴
        assertEquals(4, db.openHelper.readableDatabase.version)
        val stored = runBlocking { db.storedValueDao().getAll() }.associate { it.storageKey to it.rawValue }
        assertEquals(mapOf("hesabno:reminder" to "true", "hesabno:theme" to "dark"), stored)
        val repo = DevicePreferenceRepositoryImpl(db.devicePreferenceDao())
        repo.put(mapOf(DevicePreferenceKey.CLOUD_DRIVE_URI to "content://drive/x"))
        assertEquals("content://drive/x", DevicePreferenceRepositoryImpl(db.devicePreferenceDao()).get(DevicePreferenceKey.CLOUD_DRIVE_URI))
        // تنظیم دستگاه در stored_values (پشتیبان JSON) نمی‌آید.
        assertEquals(2, runBlocking { db.storedValueDao().getAll() }.size)
    }

    @Test
    fun containerMovesSharedPreferencesIntoRoomOnceAndClearsThem() {
        context.getSharedPreferences(DevicePreferenceKey.LEGACY_CLOUD_PREFS, Context.MODE_PRIVATE).edit()
            .putString(DevicePreferenceKey.CLOUD_DRIVE_URI, "content://drive/backup")
            .putString(DevicePreferenceKey.CLOUD_DRIVE_NAME, "MyMoney-GoogleDrive-Backup.json")
            .putString(DevicePreferenceKey.CLOUD_DRIVE_LAST_SYNC, "2026/12/29 21:40")
            .commit()
        context.getSharedPreferences(DevicePreferenceKey.LEGACY_REMINDER_PREFS, Context.MODE_PRIVATE).edit()
            .putLong(DevicePreferenceKey.LAST_APP_OPEN, 1767000000000L)
            .putLong(DevicePreferenceKey.DELIVERED_DAY, 20816L)
            .putStringSet(DevicePreferenceKey.DELIVERED_IDS, setOf("inst-3", "check-9"))
            .commit()
        val container = AppContainer(context, file.name)
        val prefs = container.devicePreferences
        assertEquals("content://drive/backup", prefs.get(DevicePreferenceKey.CLOUD_DRIVE_URI))
        assertEquals("2026/12/29 21:40", prefs.get(DevicePreferenceKey.CLOUD_DRIVE_LAST_SYNC))
        assertEquals("1767000000000", prefs.get(DevicePreferenceKey.LAST_APP_OPEN))
        assertEquals("20816", prefs.get(DevicePreferenceKey.DELIVERED_DAY))
        assertEquals(setOf("check-9", "inst-3"), DevicePreferenceKey.splitSet(prefs.get(DevicePreferenceKey.DELIVERED_IDS)))
        assertEquals(true, container.cloudDriveStatusRepository.current().connected)
        DevicePreferenceKey.LEGACY_FILES.forEach { assertTrue(context.getSharedPreferences(it, Context.MODE_PRIVATE).all.isEmpty()) }

        // اجرای بعد: Room تازه‌تر می‌ماند حتی اگر فایل قدیمی دوباره چیزی داشته باشد.
        prefs.put(mapOf(DevicePreferenceKey.CLOUD_DRIVE_URI to "content://drive/newer"))
        context.getSharedPreferences(DevicePreferenceKey.LEGACY_CLOUD_PREFS, Context.MODE_PRIVATE).edit()
            .putString(DevicePreferenceKey.CLOUD_DRIVE_URI, "content://drive/stale").commit()
        val again = AppContainer(context, file.name).devicePreferences
        assertEquals("content://drive/newer", again.get(DevicePreferenceKey.CLOUD_DRIVE_URI))
    }
}
