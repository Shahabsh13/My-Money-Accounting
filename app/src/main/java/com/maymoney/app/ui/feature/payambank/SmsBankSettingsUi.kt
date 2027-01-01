package com.maymoney.app.ui.feature.payambank

/**
 * N29: ردیف «بانک‌های شناخته‌شده» در زبانهٔ «الگوهای پیامک» (بی صفحهٔ تازه، دستور مالک): لوگو، نام، شماره‌های فرستنده، پسوندهای
 * آموخته‌شده با نام حساب (دکمهٔ حذف)، پسوندهای نادیده (برگرداندن) و کلید «نادیده گرفتن همهٔ پیامک‌های این بانک».
 */
data class SmsBankSettingsUi(
    val bankKey: String,
    val name: String,
    val logo: ByteArray?,
    val senders: String,
    val learned: List<SmsLearnedRowUi>,
    val ignoredSuffixes: List<SmsLearnedRowUi>,
    val ignored: Boolean,
    val accountsText: String,
    /** N31: «افزودن شماره» ممکن است (بانک در کتابخانهٔ پیامک). */
    val canAddSender: Boolean = false,
    /** N31: «آخرین پیامک پیدا‌شده»: فرستنده، تاریخ · ساعت و متن؛ [latestBody] null ⇒ «هنوز پیامکی از این بانک پیدا نشده». */
    val latestSender: String? = null,
    val latestLabel: String = "",
    val latestBody: String? = null,
    /** N31 (اصلاح ۲۰۲۷-۰۱-۰۱): الگوهای کنونی آخرین نمونه را می‌خوانند ⇒ «ساخت الگو از این نمونه» پنهان (فقط «افزودن شماره»). */
    val latestRecognized: Boolean = false,
)
