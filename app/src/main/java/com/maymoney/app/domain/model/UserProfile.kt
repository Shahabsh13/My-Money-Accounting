package com.maymoney.app.domain.model

/**
 * پروفایل کاربر (یک شیء واحد).
 *
 * منبع در نسخهٔ WebView: `hesabno:user_profile`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class UserProfile(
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
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)
