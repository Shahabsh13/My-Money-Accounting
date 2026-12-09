package com.maymoney.app.domain.model

/**
 * دادهٔ خام صفحهٔ «مدیریت چک‌ها»: همهٔ اسناد دارای `check` به ترتیب اصلی، اسناد پرداخت جایگزین و ارز ذخیره‌شده.
 *
 * @property toman `hesabno:currency === "toman"` (اسکریپت 140 مبالغ یادداشت را بر ۱۰ تقسیم می‌کند).
 * @property bankLogos لوگوی بانک برای هر `bankLogoKey` که در فهرست لوگوهای رسمی هست.
 */
data class ChequePageSource(
    val records: List<ChequeRecord>,
    val replacements: List<ChequeReplacementPayment>,
    val toman: Boolean,
    val bankLogos: Map<String, ByteArray> = emptyMap(),
)
