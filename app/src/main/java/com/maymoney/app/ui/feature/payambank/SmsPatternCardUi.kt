package com.maymoney.app.ui.feature.payambank

/** کارت «الگوهای تعریف‌شده توسط شما»: نام بانک با نشان لوگو ([logo] null ⇒ بی‌نشان)، کلمهٔ کلیدی، واژه‌های واریز/برداشت («پیش‌فرض» وقتی خالی) و متن نمونه. */
data class SmsPatternCardUi(
    val bankName: String,
    val keyword: String,
    val income: String,
    val expense: String,
    val sample: String?,
    val logo: ByteArray?,
) {
    override fun equals(other: Any?): Boolean = other is SmsPatternCardUi && bankName == other.bankName && keyword == other.keyword &&
        income == other.income && expense == other.expense && sample == other.sample && (logo contentEquals other.logo)

    override fun hashCode(): Int = listOf(bankName, keyword, income, expense, sample).hashCode() * 31 + (logo?.contentHashCode() ?: 0)
}
