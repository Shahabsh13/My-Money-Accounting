package com.maymoney.app.domain.model

/**
 * نتیجهٔ خالص «ذخیره و تأیید» (قواعد بند ۸-۱). در فاز A به هیچ نوشتنی وصل نیست؛ فاز C آن را اجرا می‌کند.
 */
sealed interface ProfileSavePlan {
    /** فرم معتبر نیست؛ هیچ چیز نوشته نمی‌شود. */
    data class Invalid(val errors: List<ProfileFieldError>) : ProfileSavePlan

    /**
     * فرم معتبر است.
     *
     * @property profile پروفایل ذخیره‌شده با فقط کلیدهای [changedKeys] جایگزین‌شده (بقیهٔ فیلدها و `extraJson` دست‌نخورده؛
     *   هیچ پیش‌فرض `Lj` و هیچ `__invalidFirstName` افزوده نمی‌شود).
     * @property changedKeys کلیدهای JSON که این ذخیره عوض می‌کند، به ترتیب `Lj`. نویسندهٔ فاز C باید همین کلیدها را از
     *   `extraJson` (مثلاً null صریح قدیمی) هم بردارد.
     */
    data class Valid(val profile: UserProfile, val changedKeys: List<String>) : ProfileSavePlan
}
