package com.maymoney.app.domain.model

/**
 * یک رنگ آواتار از جدول `mb` در `067-inline.js` (۹ رنگ؛ همان جدول `Jj` سربرگ خانه).
 *
 * @property id کلید ذخیره‌شده در `avatarColor`.
 * @property name عنوان فارسی (`title` دکمهٔ رنگ).
 * @property from رنگ شروع گرادیان `bg-gradient-to-tr` به نام Tailwind (مثلاً `emerald-600`).
 * @property to رنگ پایان گرادیان (مثلاً `teal-500`).
 */
data class ProfileAvatarColor(
    val id: String,
    val name: String,
    val from: String,
    val to: String,
) {
    /** کلاس گرادیان همان‌طور که WebView می‌نویسد (`from-emerald-600 to-teal-500`). */
    val gradientClass: String get() = "from-$from to-$to"
}
