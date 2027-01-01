package com.maymoney.app.ui.feature.accounts

/**
 * یک حساب در صفحهٔ «سرفصل حساب‌ها»: [key] جای آن در فهرست حساب‌های ViewModel، شکلک `picture`، سطر دوم ([detail]:
 * «تفصیلی N» یا «کد X»)، شرح، سنجاق، کم‌رنگ (`opacity-40`)، سیستمی (به جای ⋮ تراشهٔ «سیستمی») و برای حساب بانکی
 * رنگ زمینه/تصویر لوگوی `Pa` ([bankBackground] null یعنی غیربانکی).
 */
class AccountRowUi(
    val key: Int,
    val name: String,
    val picture: String,
    val detail: String?,
    val description: String?,
    val pinned: Boolean,
    val dimmed: Boolean,
    val system: Boolean,
    val bankBackground: Long? = null,
    val bankLogo: ByteArray? = null,
    /** B235: منطبق با جست‌وجوی صفحه ⇒ کارت/ردیف برجسته (حاشیه و زمینهٔ سبز کم‌رنگ). */
    val matched: Boolean = false,
    /** N33: نام کوتاه تراشهٔ سنجاق‌شده‌ها (حداکثر ۱۲ نویسه و «…»). */
    val chipName: String = name,
)
