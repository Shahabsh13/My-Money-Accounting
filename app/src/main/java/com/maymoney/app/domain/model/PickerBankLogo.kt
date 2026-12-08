package com.maymoney.app.domain.model

/** لوگوی `Pa` یک حساب بانکی در انتخابگر: رنگ زمینه (`bgColor` یا `#F1F5F9`) و تصویر رسمی (null = آیکون پیش‌فرض). */
class PickerBankLogo(
    val background: Long,
    val image: ByteArray?,
)
