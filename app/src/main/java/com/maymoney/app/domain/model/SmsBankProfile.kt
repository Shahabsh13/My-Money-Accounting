package com.maymoney.app.domain.model

/**
 * یک بانک کتابخانهٔ پیامک آفلاین (`HnBankSmsSamples` در `src/data/bank-sms-samples.js`): شناسه، نام، کلمه‌های کلیدی متن و
 * فرستنده‌ها (`identify` در `005c-bank-sms-library.js`). نمونه‌های متنی فقط در fixture آزمون‌اند.
 */
data class SmsBankProfile(
    val id: String,
    val name: String,
    val keywords: List<String>,
    val senders: List<String>,
)
