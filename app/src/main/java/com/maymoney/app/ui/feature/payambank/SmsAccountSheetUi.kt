package com.maymoney.app.ui.feature.payambank

/**
 * N29: برگهٔ «کدوم حساب؟» (لمس تراشهٔ کارت، «ثبت تراکنش» یا لمس اعلان پیامک بانک چندحسابی). [options] حساب‌های همان بانک با
 * ماندهٔ کوچک؛ [learn] کلید «پیامک‌های بعدی با …پسوند هم همین حساب» (پیش‌فرض روشن؛ بی پسوند پنهان)؛ [forForm] پس از انتخاب فرم
 * «ثبت دریافت/پرداخت» باز می‌شود.
 */
data class SmsAccountSheetUi(
    val title: String,
    val subtitle: String,
    val options: List<SmsAccountOptionUi>,
    val suffixLabel: String?,
    val learn: Boolean = true,
    val forForm: Boolean = false,
    val bankName: String,
)
