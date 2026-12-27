package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.UserProfileDao
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.ProfileWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject

/**
 * «ذخیره و تأیید» پروفایل (فاز C، C-8c) در `user_profile` پایگاه پیش‌نمایش Native (یک سطر، `upsert`)؛ هرگز `kv_store`.
 */
class ProfileWriteRepositoryImpl(
    private val dao: UserProfileDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ProfileWriteRepository {
    override suspend fun profile(): UserProfile? = withContext(io) { dao.get()?.toDomain() }

    override suspend fun save(profile: UserProfile, changedKeys: List<String>) = withContext(io) {
        dao.upsert(profile.copy(extraJson = withoutKeys(profile.extraJson, changedKeys)).toEntity())
    }

    /** `extraJson` بی [keys]؛ شیء خالی ⇒ null. JSON نامعتبر/غیرشیء دست نمی‌خورد. */
    private fun withoutKeys(extra: String?, keys: List<String>): String? {
        if (extra.isNullOrBlank() || keys.isEmpty()) return extra
        val obj = runCatching { LegacyJson.parseToJsonElement(extra) }.getOrNull() as? JsonObject ?: return extra
        val kept = obj.filterKeys { it !in keys }
        return if (kept.isEmpty()) null else JsonObject(kept).toString()
    }
}
