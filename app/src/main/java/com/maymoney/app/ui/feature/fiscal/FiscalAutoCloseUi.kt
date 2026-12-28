package com.maymoney.app.ui.feature.fiscal

/**
 * پنجرهٔ تأیید «بستن اتوماتیک سال مالی» (`S` در `Lq`؛ فاز C، C-9) برای سال فعال (`f`، نه کارت انتخاب‌شده): [yearTitle] عنوان سال،
 * [netText] «+۱۵۵،۰۲۳،۰۰۰ ریال» (زیان علامت‌دار، اصلاح «مبلغ منفی» بند ۶)، [netPositive] رنگ زمردی/سرخ، [temporaryText]/[permanentText]
 * «N حساب»، [newYearTitle] «سال مالی 1406» و [confirmed] تیک «صحت مانده‌ها…» (`z`) که دکمهٔ «بستن و ایجاد دوره جدید» را فعال می‌کند.
 */
data class FiscalAutoCloseUi(
    val yearTitle: String,
    val netText: String,
    val netPositive: Boolean,
    val temporaryText: String,
    val permanentText: String,
    val newYearTitle: String,
    val confirmed: Boolean,
)
