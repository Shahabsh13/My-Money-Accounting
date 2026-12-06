package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.UserProfileEntity
import com.maymoney.app.domain.model.UserProfile

/** تبدیل سطر Room به مدل دامنه. */
fun UserProfileEntity.toDomain(): UserProfile = UserProfile(
    fullName = fullName,
    firstName = firstName,
    lastName = lastName,
    mobile = mobile,
    email = email,
    accountType = accountType,
    businessName = businessName,
    nationalId = nationalId,
    businessPhone = businessPhone,
    jobTitle = jobTitle,
    avatarColor = avatarColor,
    avatarEmoji = avatarEmoji,
    joinDate = joinDate,
    userCode = userCode,
    plan = plan,
    bio = bio,
    syncStatus = syncStatus,
    lastBackupDate = lastBackupDate,
    extraJson = extraJson,
)

/** تبدیل مدل دامنه به سطر Room (rowId تازه؛ برای جایگزینی کامل جدول). */
fun UserProfile.toEntity(): UserProfileEntity = UserProfileEntity(
    fullName = fullName,
    firstName = firstName,
    lastName = lastName,
    mobile = mobile,
    email = email,
    accountType = accountType,
    businessName = businessName,
    nationalId = nationalId,
    businessPhone = businessPhone,
    jobTitle = jobTitle,
    avatarColor = avatarColor,
    avatarEmoji = avatarEmoji,
    joinDate = joinDate,
    userCode = userCode,
    plan = plan,
    bio = bio,
    syncStatus = syncStatus,
    lastBackupDate = lastBackupDate,
    extraJson = extraJson,
)
