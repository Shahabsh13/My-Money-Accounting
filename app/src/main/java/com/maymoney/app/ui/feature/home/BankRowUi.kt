package com.maymoney.app.ui.feature.home

/** ردیف بانک: نام، مبلغ (منفی رز، وگرنه زمردی)، رنگ زمینهٔ لوگو و بایت‌های لوگو (null = آیکون پیش‌فرض). */
class BankRowUi(
    val name: String,
    val amountText: String,
    val negative: Boolean,
    val background: Long,
    val logo: ByteArray?,
    /** شناسهٔ سرفصل (لمس ردیف ⇒ صورتحساب تمام‌صفحه). */
    val accountId: String? = null,
)
