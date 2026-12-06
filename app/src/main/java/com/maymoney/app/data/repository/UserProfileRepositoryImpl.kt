package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.UserProfileDao
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.UserProfileRepository

/** پیاده‌سازی Room برای [UserProfileRepository]. */
class UserProfileRepositoryImpl(private val dao: UserProfileDao) : UserProfileRepository {
    override suspend fun get(): UserProfile? = dao.get()?.toDomain()

    override suspend fun save(profile: UserProfile) = dao.upsert(profile.toEntity())
}
