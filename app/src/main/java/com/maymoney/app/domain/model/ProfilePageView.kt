package com.maymoney.app.domain.model

/**
 * نمای آغازین صفحهٔ «ویرایش پروفایل» (بند ۸) که از [ProfilePageSource] ساخته می‌شود.
 *
 * @property headerTitle عنوان سربرگ و نام کارت (`fullName || "کاربر"`).
 * @property userCode کد کاربر نمایشی (خالی/null ⇒ `HN-84920`).
 * @property userCodeText متن دکمهٔ کپی (`کد کاربر: …`).
 * @property membershipDate تاریخ عضویت با ارقام فارسی (`te(joinDate)`).
 * @property membershipDateIsToday تاریخ عضویت ذخیره نشده بود و «امروز» فقط در حافظه نشان داده می‌شود (B8، تصمیم ۷).
 * @property avatarColor رنگ آواتار حل‌شده.
 * @property form فرم آغازین.
 * @property prefilledFromFullName نام و نام خانوادگی از `fullName` قدیمی پر شدند (B1، تصمیم ۲).
 * @property isLight تم روشن (`hesabno:theme == "light"`).
 */
data class ProfilePageView(
    val headerTitle: String,
    val userCode: String,
    val userCodeText: String,
    val membershipDate: String,
    val membershipDateIsToday: Boolean,
    val avatarColor: ProfileAvatarColor,
    val form: ProfileForm,
    val prefilledFromFullName: Boolean,
    val isLight: Boolean,
)
