package com.maymoney.app.domain.model

/**
 * دادهٔ خام صفحهٔ «مدیریت چک‌ها»: همهٔ اسناد دارای `check` به ترتیب اصلی و اسناد پرداخت جایگزین. ارز ذخیره‌شده خوانده
 * نمی‌شود (تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۱: Native کاملاً ریالی؛ WebView در حالت تومان مبالغ یادداشت 140 را ÷۱۰ می‌کرد).
 *
 * @property bankLogos لوگوی بانک برای هر `bankLogoKey` که در فهرست لوگوهای رسمی هست.
 */
data class ChequePageSource(
    val records: List<ChequeRecord>,
    val replacements: List<ChequeReplacementPayment>,
    val bankLogos: Map<String, ByteArray> = emptyMap(),
)
