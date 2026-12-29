package com.maymoney.app.profile

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.dao.UserProfileDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.local.entity.UserProfileEntity
import com.maymoney.app.data.mapper.UserProfileJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.UserProfile
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * مرجع WebView بند ۸ (`profile/profile-reference.json`: نمای باز شدن صفحه در Chromium ۳۹۳×۸۷۳ با ساعت ثابت
 * ۱۴۰۵/۰۹/۲۲؛ `profile/profile-behavior.json`: کاوش ذخیره/اعتبارسنجی/کپی) و DAOهای جعلی که خواندن و نوشتن را می‌شمارند.
 * همهٔ داده‌ها ساختگی‌اند.
 */
object ProfileTestData {
    /** امروزِ ثابت مرجع (Rt در تهران). */
    const val TODAY = "1405/09/22"

    private fun load(name: String): JsonObject = LegacyJson.parseToJsonElement(
        ProfileTestData::class.java.getResourceAsStream("/profile/$name")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject

    val reference: JsonObject by lazy { load("profile-reference.json") }
    val behavior: JsonObject by lazy { load("profile-behavior.json") }

    val scenarios: Map<String, JsonObject> by lazy { reference["scenarios"]!!.jsonObject.mapValues { it.value.jsonObject } }

    /** شیء ذخیره‌شده یا null. */
    fun storedJson(scenario: JsonObject): JsonObject? = scenario["stored"]?.takeUnless { it is JsonNull }?.jsonObject

    fun profile(json: JsonObject?): UserProfile? = json?.let(UserProfileJsonMapper::fromJson)

    fun explicitNulls(json: JsonObject?): Set<String> = json?.filterValues { it is JsonNull }?.keys.orEmpty()

    /** کلید placeholder فیلدها در مرجع ⇒ نام فیلد. */
    const val FIRST = "مثلاً علی"
    const val LAST = "مثلاً حسینی"
    const val MOBILE = "۰۹۱۲۳۴۵۶۷۸۹"
    const val EMAIL = "name@example.com"

    class ProfileDao(private val stored: UserProfile?) : UserProfileDao {
        var reads = 0
        var writes = 0
        override suspend fun upsert(profile: UserProfileEntity) { writes++ }
        override suspend fun get(): UserProfileEntity? { reads++; return stored?.toEntity() }
        override suspend fun deleteAll() { writes++ }
        override suspend fun count(): Int = if (stored == null) 0 else 1
    }

    class StoredDao(private val values: Map<String, String>) : StoredValueDao {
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
}
