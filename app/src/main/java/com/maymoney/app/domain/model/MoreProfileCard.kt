package com.maymoney.app.domain.model

/**
 * کارت پروفایل بالای صفحهٔ «بیشتر» (`jq` در `067-inline.js` + اسکریپت 078).
 *
 * @property name نام نمایشی (`fullName || "کاربر"`).
 * @property subtitle زیرنویس (نام کسب‌وکار، «همراه: …»، «پروفایل شخصی» یا متن پیش‌فرض).
 * @property avatarEmoji شکلک آواتار (`avatarEmoji || "👤"`).
 * @property avatarColor کلید رنگ گرادیان آواتار، یکی از [com.maymoney.app.domain.usecase.more.MorePageRules.AVATAR_COLORS].
 */
data class MoreProfileCard(
    val name: String,
    val subtitle: String,
    val avatarEmoji: String,
    val avatarColor: String,
)
