package com.maymoney.app.domain.model

/**
 * ردیف ویجت «حساب‌های بانکی»: نام و مانده، رنگ زمینهٔ لوگو (`bgColor` یا `#F1F5F9`) و تصویر لوگو
 * (بایت‌های WebP از `__HESABNO_OFFICIAL_BANK_LOGOS`؛ null یعنی آیکون پیش‌فرض SVG).
 */
class HomeBank(
    val name: String,
    val balance: Long,
    val background: Long,
    val logo: ByteArray?,
    /** شناسهٔ سرفصل بانک (لمس ردیف ⇒ صورتحساب تمام‌صفحهٔ همان بانک، `U(xt)`). */
    val accountId: String? = null,
)
