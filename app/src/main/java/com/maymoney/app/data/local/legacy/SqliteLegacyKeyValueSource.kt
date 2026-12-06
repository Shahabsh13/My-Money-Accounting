package com.maymoney.app.data.local.legacy

import android.database.sqlite.SQLiteDatabase
import com.maymoney.app.domain.migration.LegacyKeyValueSource
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خوانندهٔ فقط-خواندنی جدول `kv_store(k, v, updated_at)` در SQLite نسخهٔ WebView.
 *
 * فایل فقط با `OPEN_READONLY` باز می‌شود و هیچ دستور نوشتن/حذفی اجرا نمی‌شود؛ اگر فایل نباشد نتیجه خالی است.
 * کار روی Dispatcher پس‌زمینه انجام می‌شود.
 */
class SqliteLegacyKeyValueSource(private val databaseFile: File) : LegacyKeyValueSource {
    override suspend fun readAll(): Map<String, String> = withContext(Dispatchers.IO) {
        if (!databaseFile.exists()) return@withContext emptyMap()
        val db = SQLiteDatabase.openDatabase(
            databaseFile.path,
            null,
            SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
        )
        try {
            db.rawQuery("SELECT k, v FROM kv_store ORDER BY k", null).use { cursor ->
                val out = LinkedHashMap<String, String>(cursor.count)
                while (cursor.moveToNext()) out[cursor.getString(0)] = cursor.getString(1)
                out
            }
        } finally {
            db.close()
        }
    }
}
