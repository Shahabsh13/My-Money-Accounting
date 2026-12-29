package com.maymoney.app.settings

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.StoredPermissionsMapper
import com.maymoney.app.data.repository.SettingsPageRepositoryImpl
import com.maymoney.app.domain.model.SettingsPageSource
import com.maymoney.app.domain.model.StoredPermissions
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.model.DevicePermissionState
import com.maymoney.app.domain.repository.DevicePermissionRepository
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * مرجع WebView بند ۵ (`settings/settings-reference.json`: `Rq`/`Ql` و `oq`/`ub`/`B4` در Chromium ۳۹۳×۸۷۳؛ سناریوهای
 * `bridge*` با `HnBridge.has*Permission` تزریق‌شده یعنی حالت اندروید) و جعلی‌های فقط-خواندنی.
 */
object SettingsTestData {
    val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            SettingsTestData::class.java.getResourceAsStream("/settings/settings-reference.json")!!
                .bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    fun settings(name: String): JsonObject = fixture["settings"]!!.jsonObject[name]!!.jsonObject
    fun permissions(name: String): JsonObject = fixture["permissions"]!!.jsonObject[name]!!.jsonObject
    val settingsNames: Set<String> get() = fixture["settings"]!!.jsonObject.keys
    val permissionNames: Set<String> get() = fixture["permissions"]!!.jsonObject.keys

    /** مقدار localStorage مثل `boot.cjs`: رشته همان‌طور، بقیه `JSON.stringify`. */
    fun raw(seed: JsonObject?, key: String): String? =
        seed?.get(key)?.let { if (it is JsonPrimitive && it.isString) it.content else it.toString() }

    /** مقدارهای ذخیره‌شدهٔ یک سناریوی تنظیمات: کلیدهای پایه + `seed` + `post` (پس از شروع). */
    fun settingsValues(name: String): Map<String, String> {
        val sc = settings(name)
        val out = linkedMapOf("hesabno:currency" to "rial")
        for (part in listOf("seed", "post")) {
            val obj = sc[part]?.takeIf { it !is JsonNull }?.jsonObject ?: continue
            for (k in obj.keys) out[k] = raw(obj, k)!!
        }
        return out
    }

    fun permissionValues(name: String): Map<String, String> {
        val seed = permissions(name)["seed"]!!.jsonObject
        return seed.keys.associateWith { raw(seed, it)!! }
    }

    fun bridge(name: String): DevicePermissionState? {
        val b = permissions(name)["bridge"]?.takeIf { it !is JsonNull }?.jsonObject ?: return null
        fun f(k: String) = b[k]!!.jsonPrimitive.boolean
        return DevicePermissionState(notifications = f("notifications"), sms = f("sms"), camera = f("camera"), storage = f("storage"))
    }

    /** `StoredValueDao` جعلی که هر کلید خوانده‌شده و هر نوشتن را ثبت می‌کند. */
    class Dao(private val values: Map<String, String>) : StoredValueDao {
        val requested = mutableListOf<String>()
        var writes = 0
        override suspend fun upsert(value: StoredValueEntity) { writes++ }
        override suspend fun upsertAll(values: List<StoredValueEntity>) { writes++ }
        override suspend fun get(storageKey: String): StoredValueEntity? {
            requested += storageKey
            return values[storageKey]?.let { StoredValueEntity(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValueEntity> = error("getAll must not be used")
        override suspend fun count(): Int = values.size
        override suspend fun deleteAll() { writes++ }
        override suspend fun delete(storageKey: String) { writes++ }
    }

    class Device(private val state: DevicePermissionState) : DevicePermissionRepository {
        var reads = 0
        override fun current(): DevicePermissionState { reads++; return state }
    }

    /**
     * مخزن جعلی هم‌رفتار [SettingsPageRepositoryImpl] (همان کلیدها و همان نگاشت‌گر) ولی بی‌`Dispatchers.IO`، تا ViewModel با
     * `UnconfinedTestDispatcher` همزمان بارگذاری شود؛ خواندن‌ها و نوشتن‌ها در همان [Dao] ثبت می‌شوند.
     */
    class Repo(private val dao: Dao) : SettingsPageRepository {
        private suspend fun raw(key: String) = dao.get(key)?.rawValue
        override suspend fun getSettingsSource() = SettingsPageSource(
            lockRaw = raw(SettingsPageRepositoryImpl.KEY_LOCK),
            pinRaw = raw(SettingsPageRepositoryImpl.KEY_PIN),
            reminderRaw = raw(SettingsPageRepositoryImpl.KEY_REMINDER),
            reminderTimeRaw = raw(SettingsPageRepositoryImpl.KEY_REMINDER_TIME),
            checkAlertDaysRaw = raw(SettingsPageRepositoryImpl.KEY_CHECK_ALERT_DAYS),
            numFormatRaw = raw(SettingsPageRepositoryImpl.KEY_NUM_FORMAT),
            numberFormatRaw = raw(SettingsPageRepositoryImpl.KEY_NUMBER_FORMAT),
        )
        override suspend fun getStoredPermissions() = StoredPermissions(
            flags = StoredPermissionsMapper.flags(raw(SettingsPageRepositoryImpl.KEY_PERMISSIONS)),
            smsRaw = raw(SettingsPageRepositoryImpl.KEY_SMS),
            biometricRaw = raw(SettingsPageRepositoryImpl.KEY_BIOMETRIC),
        )
    }

    fun uiRepository(values: Map<String, String>): Pair<Repo, Dao> {
        val dao = Dao(values)
        return Repo(dao) to dao
    }

    fun repository(values: Map<String, String>): Pair<SettingsPageRepositoryImpl, Dao> {
        val dao = Dao(values)
        return SettingsPageRepositoryImpl(dao) to dao
    }
}
