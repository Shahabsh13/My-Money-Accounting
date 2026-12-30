package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.DevicePreferenceDao
import com.maymoney.app.data.local.db.DevicePreferenceImport
import com.maymoney.app.data.local.entity.DevicePreferenceEntity
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/**
 * پیاده‌سازی Room [DevicePreferenceRepository] (فاز D، D-1). همهٔ جدول یک‌بار خوانده و در حافظه نگه داشته می‌شود؛ هر نوشتن
 * هم‌زمان روی [io] (پیش‌فرض Dispatcher پس‌زمینه، هرگز ترد اصلی) در Room و سپس در حافظه — مثل `commit()` SharedPreferences پیشین.
 */
class DevicePreferenceRepositoryImpl(
    private val dao: DevicePreferenceDao,
    private val io: (block: () -> Unit) -> Unit = { block -> runBlocking(Dispatchers.IO) { block() } },
) : DevicePreferenceRepository {
    private val lock = Any()

    @Volatile
    private var cache: Map<String, String>? = null

    private fun snapshot(): Map<String, String> = cache ?: synchronized(lock) {
        cache ?: run {
            var rows: List<DevicePreferenceEntity> = emptyList()
            io { rows = dao.getAll() }
            rows.associate { it.prefKey to it.prefValue }.also { cache = it }
        }
    }

    override fun get(key: String): String? = snapshot()[key]

    override fun put(values: Map<String, String>) {
        if (values.isEmpty()) return
        synchronized(lock) {
            val current = snapshot()
            io { dao.upsertAll(values.map { (k, v) -> DevicePreferenceEntity(k, v) }) }
            cache = current + values
        }
    }

    override fun remove(keys: Collection<String>) {
        if (keys.isEmpty()) return
        synchronized(lock) {
            val current = snapshot()
            io { dao.delete(keys.toList()) }
            cache = current - keys.toSet()
        }
    }

    /**
     * مهاجرت یک‌بارهٔ SharedPreferences ⇒ Room: فقط کلیدهایی که Room هنوز ندارد افزوده می‌شوند (مقدار Room تازه‌تر است). مقدارها با
     * [DevicePreferenceImport.encode] متن می‌شوند. برمی‌گرداند چند کلید افزوده شد.
     */
    fun importMissing(values: Map<String, *>): Int {
        val rows = DevicePreferenceImport.rows(values)
        if (rows.isEmpty()) return 0
        synchronized(lock) {
            val current = snapshot()
            val missing = rows.filter { it.prefKey !in current }
            if (missing.isEmpty()) return 0
            io { dao.insertMissing(missing) }
            cache = current + missing.associate { it.prefKey to it.prefValue }
            return missing.size
        }
    }
}
