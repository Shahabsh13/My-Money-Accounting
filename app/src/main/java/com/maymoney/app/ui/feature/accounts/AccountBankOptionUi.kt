package com.maymoney.app.ui.feature.accounts

/** یک بانک در «انتخاب بانک» فرم حساب بانکی: نام کامل (مقدار ذخیره)، نام کوتاه، رنگ و تصویر لوگوی `Pa`، انتخاب‌شده (✓). */
class AccountBankOptionUi(
    val name: String,
    val shortName: String,
    val background: Long,
    val logo: ByteArray?,
    val selected: Boolean,
)
