package com.maymoney.app.domain.model

/**
 * نتیجهٔ «تأیید و حذف» صفحهٔ «سرفصل حساب‌ها» (`ce` در `I9`) پیش از پرسش دوم: [positions] جای قلم‌هایی که با هم عوض یا حذف
 * می‌شوند (حساب و زیرمجموعه‌هایش)، [message] متن پنجرهٔ دوم (`alert` یا `confirm`).
 */
sealed interface AccountDeletePlan {
    /** حساب سیستمی یا ناموجود: هیچ کاری (`k.system`). */
    data object None : AccountDeletePlan

    /** یکی از قلم‌ها قفل است (`__hesabnoIsLocked`): فقط پیام «باشه». */
    data class Locked(val message: String) : AccountDeletePlan

    /** نامی از قلم‌ها در اسناد آمده است: پرسش «غیرفعال شود؟» و با «بله» `active: false, pinned: false`. */
    data class Deactivate(val positions: List<Int>, val message: String) : AccountDeletePlan

    /** پرسش «آیا از حذف … اطمینان دارید؟» و با «بله» حذف و پیام «حساب یا سرفصل حذف شد» با «برگرداندن». */
    data class Delete(val positions: List<Int>, val message: String) : AccountDeletePlan
}
