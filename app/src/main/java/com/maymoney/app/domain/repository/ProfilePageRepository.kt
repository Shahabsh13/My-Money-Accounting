package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.UserProfile

/**
 * خواندن فقط-خواندنی دادهٔ صفحهٔ «ویرایش پروفایل» (بند ۸). هیچ متد نوشتنی ندارد: نه `joinDate` هنگام باز شدن (B7)، نه
 * ذخیرهٔ فرم (فاز A). فقط `user_profile` و `hesabno:theme` خوانده می‌شوند؛ `hesabno:currency` هرگز.
 */
interface ProfilePageRepository {
    /** سطر یکتای `user_profile` یا null. */
    suspend fun profile(): UserProfile?

    /** مقدار خام `hesabno:theme`. */
    suspend fun theme(): String?
}
