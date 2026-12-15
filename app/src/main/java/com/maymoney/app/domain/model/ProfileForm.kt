package com.maymoney.app.domain.model

/**
 * فرم درون‌حافظهٔ صفحهٔ پروفایل (state `x` در `Gq`). در فاز A فقط در حافظه تغییر می‌کند و هرگز نوشته نمی‌شود.
 *
 * @property firstName مقدار فیلد «نام».
 * @property lastName مقدار فیلد «نام خانوادگی».
 * @property fullName نامی که سربرگ و کارت نشان می‌دهند؛ پیش از اولین ویرایش نام همان `fullName` ذخیره‌شده است و پس از آن
 *   `"$firstName $lastName".trim()` (مثل `_`/`z` در `Gq`).
 * @property mobile مقدار فیلد «شماره تلفن همراه» همان‌طور که تایپ شده.
 * @property email مقدار فیلد «آدرس ایمیل».
 * @property avatarEmoji شکلک انتخاب‌شده.
 * @property avatarColorId کلید رنگ انتخاب‌شده (همیشه یکی از ۹ رنگ `mb`).
 * @property errors فیلدهایی که حلقهٔ خطا دارند.
 */
data class ProfileForm(
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val mobile: String,
    val email: String,
    val avatarEmoji: String,
    val avatarColorId: String,
    val errors: Set<ProfileField> = emptySet(),
)
