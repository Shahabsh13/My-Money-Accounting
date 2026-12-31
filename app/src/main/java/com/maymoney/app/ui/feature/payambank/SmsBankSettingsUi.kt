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
)
