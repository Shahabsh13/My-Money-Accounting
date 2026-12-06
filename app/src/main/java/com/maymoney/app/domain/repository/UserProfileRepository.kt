package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.UserProfile

/** مخزن پروفایل یک‌شیئی کاربر. */
interface UserProfileRepository {
    /** پروفایل ذخیره‌شده یا null اگر هنوز چیزی نیست. */
    suspend fun get(): UserProfile?

    /** ذخیره یا جایگزینی پروفایل. */
    suspend fun save(profile: UserProfile)
}
