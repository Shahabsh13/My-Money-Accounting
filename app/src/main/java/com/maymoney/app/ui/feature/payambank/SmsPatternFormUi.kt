package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.domain.model.SmsPatternDraft

/**
 * فرم «ثبت و آموزش الگوی جدید پیامک به پیامبانک» (`Q`، `_ps`، `bankPickerOpen`، `bankSearch`): [keywordError] حلقهٔ قرمز کلمهٔ
 * کلیدی پس از تلاش ذخیره، [bankLogo] لوگوی بانک انتخاب‌شده، [banks] ردیف‌های برگهٔ انتخاب بانک پس از جست‌وجو.
 */
data class SmsPatternFormUi(
    val open: Boolean = false,
    val draft: SmsPatternDraft = SmsPatternDraft(),
    val keywordError: Boolean = false,
    val bankLogo: ByteArray? = null,
    val pickerOpen: Boolean = false,
    val pickerSearch: String = "",
    val banks: List<SmsBankOptionUi> = emptyList(),
    /**
     * N31: بخش‌های «تشخیص خودکار» متن چسبانده (مقدارهای قابل اصلاح و جای هر کدام در متن)؛ null ⇒ هنوز متنی چسبانده نشده (گام ۱).
     */
    val fields: com.maymoney.app.domain.model.SmsPatternFields? = null,
) {
    override fun equals(other: Any?): Boolean = other is SmsPatternFormUi && open == other.open && draft == other.draft &&
        keywordError == other.keywordError && (bankLogo contentEquals other.bankLogo) && pickerOpen == other.pickerOpen &&
        pickerSearch == other.pickerSearch && banks == other.banks && fields == other.fields

    override fun hashCode(): Int = listOf(open, draft, keywordError, pickerOpen, pickerSearch, banks, fields).hashCode()
}
