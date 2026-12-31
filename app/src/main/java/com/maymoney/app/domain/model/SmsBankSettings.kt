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
)
