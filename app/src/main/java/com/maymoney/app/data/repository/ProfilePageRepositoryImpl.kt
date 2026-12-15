package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.dao.UserProfileDao
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.ProfilePageRepository
import com.maymoney.app.domain.usecase.profile.ProfilePageRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پیاده‌سازی Room فقط-خواندنی [ProfilePageRepository]: فقط `UserProfileDao.get` و `StoredValueDao.get("hesabno:theme")`.
 */
class ProfilePageRepositoryImpl(
    private val userProfileDao: UserProfileDao,
    private val storedValueDao: StoredValueDao,
) : ProfilePageRepository {
    override suspend fun profile(): UserProfile? = withContext(Dispatchers.IO) { userProfileDao.get()?.toDomain() }

    override suspend fun theme(): String? = withContext(Dispatchers.IO) { storedValueDao.get(ProfilePageRules.KEY_THEME)?.rawValue }
}
