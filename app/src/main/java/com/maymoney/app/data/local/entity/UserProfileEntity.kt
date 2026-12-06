package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.UserProfile]؛ شناسه‌های عدد/رشته با ستون `...IsNumber` نوعشان را نگه می‌دارند. */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val fullName: String?,
    val firstName: String?,
    val lastName: String?,
    val mobile: String?,
    val email: String?,
    val accountType: String?,
    val businessName: String?,
    val nationalId: String?,
    val businessPhone: String?,
    val jobTitle: String?,
    val avatarColor: String?,
    val avatarEmoji: String?,
    val joinDate: String?,
    val userCode: String?,
    val plan: String?,
    val bio: String?,
    val syncStatus: String?,
    val lastBackupDate: String?,
    val extraJson: String?,
) {
    companion object {
        /** پروفایل فقط یک سطر دارد. */
        const val SINGLETON_ID = 1
    }
}
