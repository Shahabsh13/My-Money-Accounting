package com.maymoney.app.domain.model

/**
 * N29: یک ردیف بخش «بانک‌های شناخته‌شده» در زبانهٔ «الگوهای پیامک»: بانکی که کاربر برایش حساب بانکی دارد، شماره‌های فرستنده
 * ([senders]: کتابخانه + آن‌چه کاربر گذاشته)، پسوندهای آموخته‌شده با نام حساب ([learned]: پسوند ⇒ نام)، پسوندهای نادیده
 * ([ignoredSuffixes]) و کلید «نادیده گرفتن همهٔ پیامک‌های این بانک» ([ignored]).
 */
data class SmsBankSettings(
    val bankKey: String,
    val name: String,
    val logoKey: String?,
    val senders: List<String>,
    val learned: List<Pair<String, String>>,
    val ignoredSuffixes: List<String>,
    val ignored: Boolean,
    val accountCount: Int,
    /** N31: شناسهٔ بانک در کتابخانهٔ پیامک (برای «افزودن شماره»). */
    val catalogId: String? = null,
    /** N31: «آخرین پیامک پیدا‌شده» این بانک (صندوق گوشی، نامفهوم‌ها یا صندوق پیامبانک)؛ null ⇒ «هنوز پیامکی … پیدا نشده». */
    val latest: SmsLatest? = null,
)

/** N31: آخرین پیامک یک بانک: فرستنده (null = نامعلوم)، زمان (null ⇒ [receivedAt] «تاریخ دریافت» صندوق) و متن. */
data class SmsLatest(val sender: String?, val timestamp: Long?, val receivedAt: String?, val body: String)
