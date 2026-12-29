package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.dao.UserProfileDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.OnboardingSource
import com.maymoney.app.domain.model.UserProfile
import com.maymoney.app.domain.repository.OnboardingRepository
import com.maymoney.app.domain.usecase.onboarding.OnboardingRules

/**
 * اجرای اول نسخهٔ نصبی در `stored_values` و `user_profile` پایگاه Native (پیش‌نمایش debug: پایگاه پیش‌نمایش). فقط کلیدهای
 * اجرای اول و یادآوری‌ها؛ هرگز `hesabno:currency` و هرگز `kv_store`.
 */
class OnboardingRepositoryImpl(
    private val values: StoredValueDao,
    private val profiles: UserProfileDao,
) : OnboardingRepository {
    override suspend fun source(): OnboardingSource = OnboardingSource(
        profileDoneRaw = raw(OnboardingRules.KEY_PROFILE_DONE),
        inProgressRaw = raw(OnboardingRules.KEY_IN_PROGRESS),
        introDoneRaw = raw(OnboardingRules.KEY_INTRO_DONE),
        profileFirstName = profiles.get()?.toDomain()?.firstName,
        reminderRaw = raw(OnboardingRules.KEY_REMINDER),
        reminderTimeRaw = raw(OnboardingRules.KEY_REMINDER_TIME),
        checkAlertDaysRaw = raw(OnboardingRules.KEY_CHECK_ALERT_DAYS),
    )

    override suspend fun write(values: List<Pair<String, String>>) {
        values.forEach { (key, value) -> this.values.upsert(StoredValueEntity(checked(key), value)) }
    }

    override suspend fun remove(key: String) = values.delete(checked(key))

    override suspend fun profile(): UserProfile? = profiles.get()?.toDomain()

    override suspend fun saveProfile(profile: UserProfile) = profiles.upsert(profile.toEntity())

    private suspend fun raw(key: String): String? = values.get(key)?.rawValue

    private fun checked(key: String): String {
        require(key in ALLOWED) { "onboarding never touches $key" }
        return key
    }

    private companion object {
        val ALLOWED = setOf(
            OnboardingRules.KEY_PROFILE_DONE, OnboardingRules.KEY_IN_PROGRESS, OnboardingRules.KEY_INTRO_DONE,
            OnboardingRules.KEY_REMINDER, OnboardingRules.KEY_REMINDER_TIME, OnboardingRules.KEY_CHECK_ALERT_DAYS,
        )
    }
}
